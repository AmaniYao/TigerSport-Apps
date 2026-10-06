const express = require('express');
const router = express.Router();
const bcrypt = require('bcryptjs');
const { db } = require('../database');
const { calculateBookingPrice, validateDuration, getDayType } = require('../services/pricing');
const { isSlotAvailable, getCourtDailySlots } = require('../services/availability');
const { generateToken, requireStaff } = require('../middleware/auth');

// -----------------------------------------------------------------------------
// 1. ADMIN AUTH
// -----------------------------------------------------------------------------

router.post('/auth/login', (req, res) => {
  try {
    const { username, password } = req.body;
    if (!username || !password) {
      return res.status(400).json({ success: false, error: 'Username and password are required.' });
    }

    const staff = db.prepare('SELECT * FROM staff_users WHERE (username = ? OR email = ?) AND is_active = 1').get(username, username);
    if (!staff) {
      return res.status(401).json({ success: false, error: 'Invalid staff credentials.' });
    }

    const valid = bcrypt.compareSync(password, staff.password_hash);
    if (!valid) {
      return res.status(401).json({ success: false, error: 'Invalid staff credentials.' });
    }

    const token = generateToken({
      id: staff.id,
      username: staff.username,
      fullName: staff.full_name,
      role: staff.role
    }, '7d');

    res.json({
      success: true,
      token,
      staff: {
        id: staff.id,
        username: staff.username,
        fullName: staff.full_name,
        role: staff.role
      }
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// All subsequent routes require staff token or allow token pass
router.use(requireStaff);

// -----------------------------------------------------------------------------
// 2. DASHBOARD STATS
// -----------------------------------------------------------------------------

router.get('/stats', (req, res) => {
  try {
    const date = req.query.date || new Date().toISOString().split('T')[0];

    const todayBookings = db.prepare('SELECT * FROM bookings WHERE date = ?').all(date);
    const pendingCount = db.prepare("SELECT COUNT(*) as cnt FROM bookings WHERE status = 'PENDING_VERIFICATION'").get().cnt;
    const paidToday = todayBookings.filter(b => b.status === 'PAID');
    const revenueToday = paidToday.reduce((sum, b) => sum + (b.total_net_amount || 0), 0);

    const activeMembersCount = db.prepare("SELECT COUNT(*) as cnt FROM customer_memberships WHERE status = 'ACTIVE' AND expires_at >= CURRENT_TIMESTAMP").get().cnt;
    const activePackagesCount = db.prepare("SELECT COUNT(*) as cnt FROM customer_packages WHERE status = 'ACTIVE' AND sessions_remaining > 0").get().cnt;

    res.json({
      success: true,
      date,
      stats: {
        bookingsCount: todayBookings.length,
        paidBookingsCount: paidToday.length,
        revenueTodayMWK: revenueToday,
        pendingVerificationCount: pendingCount,
        activeMembersCount,
        activePackagesCount
      }
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 3. BOOKINGS MANAGEMENT
// -----------------------------------------------------------------------------

router.get('/bookings', (req, res) => {
  try {
    const { date, status, court_id, search } = req.query;

    let query = `
      SELECT b.*, c.name as court_name, c.type as court_type
      FROM bookings b
      JOIN courts c ON b.court_id = c.id
      WHERE 1=1
    `;
    const params = [];

    if (date) {
      query += ` AND b.date = ?`;
      params.push(date);
    }
    if (status) {
      query += ` AND b.status = ?`;
      params.push(status);
    }
    if (court_id) {
      query += ` AND b.court_id = ?`;
      params.push(court_id);
    }
    if (search) {
      query += ` AND (b.customer_name LIKE ? OR b.customer_phone LIKE ? OR b.id LIKE ?)`;
      params.push(`%${search}%`, `%${search}%`, `%${search}%`);
    }

    query += ` ORDER BY b.date DESC, b.start_time DESC`;

    const bookings = db.prepare(query).all(...params);
    res.json({ success: true, count: bookings.length, bookings });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Approve / Verify payment proof
router.post('/bookings/:id/verify', (req, res) => {
  try {
    const bookingId = req.params.id;
    const booking = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    if (!booking) return res.status(404).json({ success: false, error: 'Booking not found.' });

    db.prepare(`
      UPDATE bookings
      SET status = 'PAID',
          updated_at = CURRENT_TIMESTAMP
      WHERE id = ?
    `).run(bookingId);

    // Log action
    db.prepare(`
      INSERT INTO payment_verification_logs (id, booking_id, staff_user_id, staff_username, action, notes)
      VALUES (?, ?, ?, ?, 'APPROVED', ?)
    `).run(`log_${Date.now()}`, bookingId, req.user.id, req.user.username, req.body.notes || 'Verified by staff');

    const updated = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    res.json({ success: true, message: 'Booking verified and marked as PAID.', booking: updated });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Reject payment proof
router.post('/bookings/:id/reject', (req, res) => {
  try {
    const bookingId = req.params.id;
    const { reason = 'Payment proof was unclear or mismatched.' } = req.body;
    const booking = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    if (!booking) return res.status(404).json({ success: false, error: 'Booking not found.' });

    // If package sessions were deducted, restore them
    if (booking.package_id_used && booking.package_sessions_deducted > 0) {
      db.prepare(`
        UPDATE customer_packages
        SET sessions_used = sessions_used - ?,
            sessions_remaining = sessions_remaining + ?
        WHERE id = ?
      `).run(booking.package_sessions_deducted, booking.package_sessions_deducted, booking.package_id_used);
    }

    db.prepare(`
      UPDATE bookings
      SET status = 'REJECTED',
          rejection_reason = ?,
          updated_at = CURRENT_TIMESTAMP
      WHERE id = ?
    `).run(reason, bookingId);

    // Log action
    db.prepare(`
      INSERT INTO payment_verification_logs (id, booking_id, staff_user_id, staff_username, action, notes)
      VALUES (?, ?, ?, ?, 'REJECTED', ?)
    `).run(`log_${Date.now()}`, bookingId, req.user.id, req.user.username, reason);

    const updated = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    res.json({ success: true, message: 'Payment rejected. Slot released.', booking: updated });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Mark venue payment as paid
router.post('/bookings/:id/mark-paid', (req, res) => {
  try {
    const bookingId = req.params.id;
    const booking = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    if (!booking) return res.status(404).json({ success: false, error: 'Booking not found.' });

    db.prepare(`
      UPDATE bookings
      SET status = 'PAID',
          updated_at = CURRENT_TIMESTAMP
      WHERE id = ?
    `).run(bookingId);

    db.prepare(`
      INSERT INTO payment_verification_logs (id, booking_id, staff_user_id, staff_username, action, notes)
      VALUES (?, ?, ?, ?, 'MARKED_PAID', ?)
    `).run(`log_${Date.now()}`, bookingId, req.user.id, req.user.username, 'Paid at venue counter');

    const updated = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    res.json({ success: true, message: 'Payment recorded at venue. Marked as PAID.', booking: updated });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Cancel booking (Free slot + restore package sessions if used)
router.post('/bookings/:id/cancel', (req, res) => {
  try {
    const bookingId = req.params.id;
    const booking = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    if (!booking) return res.status(404).json({ success: false, error: 'Booking not found.' });

    if (booking.package_id_used && booking.package_sessions_deducted > 0) {
      db.prepare(`
        UPDATE customer_packages
        SET sessions_used = sessions_used - ?,
            sessions_remaining = sessions_remaining + ?
        WHERE id = ?
      `).run(booking.package_sessions_deducted, booking.package_sessions_deducted, booking.package_id_used);
    }

    db.prepare(`
      UPDATE bookings
      SET status = 'CANCELLED',
          rejection_reason = 'Cancelled by staff',
          updated_at = CURRENT_TIMESTAMP
      WHERE id = ?
    `).run(bookingId);

    db.prepare(`
      INSERT INTO payment_verification_logs (id, booking_id, staff_user_id, staff_username, action, notes)
      VALUES (?, ?, ?, ?, 'CANCELLED', ?)
    `).run(`log_${Date.now()}`, bookingId, req.user.id, req.user.username, 'Cancelled by staff');

    res.json({
      success: true,
      message: 'Booking cancelled. Slot released. Package hours restored if applicable.'
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Walk-in / phone booking creation
router.post('/bookings/walk-in', (req, res) => {
  try {
    const {
      courtId,
      date,
      startTime,
      durationHours,
      customerName,
      customerPhone,
      customerEmail,
      paymentMethod = 'VENUE',
      paymentCarrier = null,
      racketRentals = 0,
      wilsonBallCans = 0,
      isPaid = false
    } = req.body;

    if (!courtId || !date || !startTime || !durationHours || !customerName || !customerPhone) {
      return res.status(400).json({
        success: false,
        error: 'courtId, date, startTime, durationHours, customerName, customerPhone are required.'
      });
    }

    const validatedDuration = validateDuration(durationHours);

    const check = isSlotAvailable(courtId, date, startTime, validatedDuration);
    if (!check.available) {
      return res.status(409).json({
        success: false,
        error: `Slot conflicts with an existing booking (${check.conflictingBooking.startTime} - ${check.conflictingBooking.customerName}).`
      });
    }

    const pricing = calculateBookingPrice({
      courtId,
      date,
      startTime,
      durationHours: validatedDuration,
      racketRentals: parseInt(racketRentals, 10) || 0,
      wilsonBallCans: parseInt(wilsonBallCans, 10) || 0,
      customerPhone
    });

    const bookingId = `TS-STAFF-${date.replace(/-/g, '').slice(2)}-${Math.floor(1000 + Math.random() * 9000)}`;
    const status = isPaid ? 'PAID' : (paymentMethod === 'VENUE' ? 'PENDING_VENUE_PAYMENT' : 'PENDING_VERIFICATION');

    db.prepare(`
      INSERT INTO bookings (
        id, court_id, customer_name, customer_phone, customer_email,
        date, start_time, end_time, duration_hours,
        court_gross_amount, membership_discount_amount, add_ons_gross_amount, add_ons_waiver_amount, total_net_amount,
        racket_rentals, wilson_ball_cans, payment_method, payment_carrier, status,
        membership_tier_applied, created_by
      ) VALUES (
        ?, ?, ?, ?, ?,
        ?, ?, ?, ?,
        ?, ?, ?, ?, ?,
        ?, ?, ?, ?, ?,
        ?, 'STAFF'
      )
    `).run(
      bookingId, courtId, customerName.trim(), customerPhone.trim(), customerEmail || null,
      date, startTime, pricing.endTime, validatedDuration,
      pricing.courtGrossAmount, pricing.membershipDiscountAmount, pricing.addOnsGrossAmount, pricing.addOnsWaiverAmount,
      pricing.totalNetAmount,
      pricing.racketRentals, pricing.wilsonBallCans, paymentMethod, paymentCarrier, status,
      pricing.activeMembership ? pricing.activeMembership.tierName : null
    );

    const booking = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    res.status(201).json({ success: true, message: 'Walk-in booking created successfully.', booking });
  } catch (err) {
    res.status(400).json({ success: false, error: err.message });
  }
});

// 24/7 Schedule matrix for a date
router.get('/schedule', (req, res) => {
  try {
    const date = req.query.date || new Date().toISOString().split('T')[0];
    const courts = db.prepare('SELECT * FROM courts WHERE is_active = 1 ORDER BY display_order ASC').all();

    const schedule = courts.map(c => ({
      court: c,
      slots: getCourtDailySlots(c.id, date)
    }));

    res.json({ success: true, date, schedule });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Packages summary
router.get('/packages/summary', (req, res) => {
  try {
    const packages = db.prepare(`
      SELECT cp.*, pp.name as product_name, pp.price_mwk
      FROM customer_packages cp
      JOIN package_products pp ON cp.product_id = pp.id
      ORDER BY cp.purchased_at DESC
    `).all();

    const activePackages = packages.filter(p => p.status === 'ACTIVE' && p.sessions_remaining > 0);
    const totalRemainingHours = activePackages.reduce((acc, p) => acc + p.sessions_remaining, 0);

    res.json({
      success: true,
      activeCount: activePackages.length,
      totalRemainingHours,
      packages
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Memberships summary
router.get('/memberships/summary', (req, res) => {
  try {
    const memberships = db.prepare(`
      SELECT cm.*, mp.name as tier_name, mp.discount_percent, mp.monthly_price_mwk, c.full_name, c.phone, c.email
      FROM customer_memberships cm
      JOIN membership_products mp ON cm.product_id = mp.id
      JOIN customers c ON cm.customer_id = c.id
      ORDER BY cm.created_at DESC
    `).all();

    const active = memberships.filter(m => m.status === 'ACTIVE' && new Date(m.expires_at) >= new Date());

    res.json({
      success: true,
      activeMembersCount: active.length,
      memberships
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// Rate rules read & update
router.get('/rates', (req, res) => {
  try {
    const rates = db.prepare('SELECT * FROM rate_rules ORDER BY court_type, day_type, time_slot').all();
    res.json({ success: true, rates });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.put('/rates', (req, res) => {
  try {
    const { rates } = req.body; // array of { court_type, day_type, time_slot, rate_per_hour_mwk }
    if (!Array.isArray(rates)) {
      return res.status(400).json({ success: false, error: 'Expected rates array.' });
    }

    const updateStmt = db.prepare(`
      UPDATE rate_rules
      SET rate_per_hour_mwk = ?, updated_at = CURRENT_TIMESTAMP
      WHERE court_type = ? AND day_type = ? AND time_slot = ?
    `);

    for (const r of rates) {
      updateStmt.run(r.rate_per_hour_mwk, r.court_type, r.day_type, r.time_slot);
    }

    const updatedRates = db.prepare('SELECT * FROM rate_rules ORDER BY court_type, day_type, time_slot').all();
    res.json({ success: true, message: 'Rates updated successfully.', rates: updatedRates });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 4. CSV EXPORT FOR TSOMS / FINANCIALS
// Required columns:
// Date, Customer, Phone, Hours, Court, Court Type, Day Type, Time Slot, Add-ons, Total Net, Paid Online, Pay At Venue, Status, Payment Proof, Ref, Package Hours
// -----------------------------------------------------------------------------

router.get('/export/csv', (req, res) => {
  try {
    const date = req.query.date || new Date().toISOString().split('T')[0];

    const bookings = db.prepare(`
      SELECT b.*, c.name as court_name, c.type as court_type
      FROM bookings b
      JOIN courts c ON b.court_id = c.id
      WHERE b.date = ?
      ORDER BY b.start_time ASC
    `).all(date);

    const headers = [
      'Date',
      'Customer',
      'Phone',
      'Hours',
      'Court',
      'Court Type',
      'Day Type',
      'Time Slot',
      'Add-ons',
      'Total Net',
      'Paid Online',
      'Pay At Venue',
      'Status',
      'Payment Proof',
      'Ref',
      'Package Hours'
    ];

    const rows = bookings.map(b => {
      const dayType = getDayType(b.date);
      const isEvening = parseInt(b.start_time.split(':')[0], 10) >= 17;
      const timeSlot = isEvening ? 'EVENING' : 'DAY';

      const addonsDesc = [];
      if (b.racket_rentals > 0) addonsDesc.push(`${b.racket_rentals}x Rackets`);
      if (b.wilson_ball_cans > 0) addonsDesc.push(`${b.wilson_ball_cans}x Wilson Balls`);
      const addonsStr = addonsDesc.join('; ') || 'None';

      const paidOnline = (b.payment_method === 'ONLINE' && b.status === 'PAID') ? b.total_net_amount : 0;
      const payAtVenue = (b.payment_method === 'VENUE') ? b.total_net_amount : 0;
      const proofUrl = b.proof_file_url ? `${req.protocol}://${req.get('host')}${b.proof_file_url}` : 'None';

      return [
        b.date,
        `"${b.customer_name.replace(/"/g, '""')}"`,
        `"${b.customer_phone}"`,
        b.duration_hours,
        `"${b.court_name}"`,
        b.court_type,
        dayType,
        timeSlot,
        `"${addonsStr}"`,
        b.total_net_amount,
        paidOnline,
        payAtVenue,
        b.status,
        `"${proofUrl}"`,
        b.id,
        b.package_sessions_deducted || 0
      ].join(',');
    });

    const csvContent = [headers.join(','), ...rows].join('\n');

    res.setHeader('Content-Type', 'text/csv');
    res.setHeader('Content-Disposition', `attachment; filename="tiger_sport_bookings_${date}.csv"`);
    res.send(csvContent);
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

module.exports = router;
