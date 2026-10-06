const express = require('express');
const router = express.Router();
const bcrypt = require('bcryptjs');
const multer = require('multer');
const path = require('path');
const fs = require('fs');
const { db } = require('../database');
const { calculateBookingPrice, validateDuration } = require('../services/pricing');
const { isSlotAvailable, getCourtDailySlots } = require('../services/availability');
const { generateToken, optionalAuth, authenticateToken } = require('../middleware/auth');

// Multer storage for payment proofs
const UPLOADS_DIR = path.join(__dirname, '..', '..', 'uploads');
if (!fs.existsSync(UPLOADS_DIR)) {
  fs.mkdirSync(UPLOADS_DIR, { recursive: true });
}

const storage = multer.diskStorage({
  destination: (req, file, cb) => cb(null, UPLOADS_DIR),
  filename: (req, file, cb) => {
    const ext = path.extname(file.originalname) || '.jpg';
    cb(null, `proof_${req.params.id}_${Date.now()}${ext}`);
  }
});
const upload = multer({
  storage,
  limits: { fileSize: 10 * 1024 * 1024 } // 10 MB
});

function normalizePhone(p) {
  let clean = String(p || '').trim().replace(/[\s-]/g, '');
  if (!clean.startsWith('+') && clean.startsWith('0')) {
    clean = '+265' + clean.substring(1);
  } else if (!clean.startsWith('+') && !clean.startsWith('265')) {
    clean = '+265' + clean;
  }
  return clean;
}

// -----------------------------------------------------------------------------
// 1. CUSTOMER AUTH
// -----------------------------------------------------------------------------

router.post('/auth/register', (req, res) => {
  try {
    const { fullName, phone, email, password } = req.body;
    if (!fullName || !phone) {
      return res.status(400).json({ success: false, error: 'Full name and phone number are required.' });
    }
    const cleanPhone = normalizePhone(phone);
    const existing = db.prepare('SELECT id FROM customers WHERE phone = ?').get(cleanPhone);
    if (existing) {
      return res.status(409).json({ success: false, error: 'An account with this phone number already exists.' });
    }

    const id = `cust_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
    const hash = password ? bcrypt.hashSync(password, 10) : null;

    db.prepare(`
      INSERT INTO customers (id, full_name, phone, email, password_hash)
      VALUES (?, ?, ?, ?, ?)
    `).run(id, fullName.trim(), cleanPhone, email ? email.trim() : null, hash);

    const token = generateToken({ id, phone: cleanPhone, fullName, role: 'CUSTOMER' });

    res.status(201).json({
      success: true,
      token,
      customer: { id, fullName: fullName.trim(), phone: cleanPhone, email: email ? email.trim() : null }
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.post('/auth/login', (req, res) => {
  try {
    const { phone, password } = req.body;
    if (!phone) {
      return res.status(400).json({ success: false, error: 'Phone number is required.' });
    }
    const cleanPhone = normalizePhone(phone);
    let customer = db.prepare('SELECT * FROM customers WHERE phone = ?').get(cleanPhone);

    // If customer doesn't exist yet, auto-register as guest customer
    if (!customer) {
      const id = `cust_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
      db.prepare(`
        INSERT INTO customers (id, full_name, phone, email)
        VALUES (?, ?, ?, ?)
      `).run(id, 'Padel Player', cleanPhone, null);
      customer = db.prepare('SELECT * FROM customers WHERE phone = ?').get(cleanPhone);
    }

    if (password && customer.password_hash) {
      const valid = bcrypt.compareSync(password, customer.password_hash);
      if (!valid) {
        return res.status(401).json({ success: false, error: 'Incorrect password.' });
      }
    }

    const token = generateToken({ id: customer.id, phone: customer.phone, fullName: customer.full_name, role: 'CUSTOMER' });

    res.json({
      success: true,
      token,
      customer: {
        id: customer.id,
        fullName: customer.full_name,
        phone: customer.phone,
        email: customer.email
      }
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.get('/customer/me', optionalAuth, (req, res) => {
  try {
    const phone = req.query.phone ? normalizePhone(req.query.phone) : (req.user ? req.user.phone : null);
    if (!phone) {
      return res.status(400).json({ success: false, error: 'Phone number or auth token required.' });
    }

    const customer = db.prepare('SELECT * FROM customers WHERE phone = ?').get(phone);
    if (!customer) {
      return res.status(404).json({ success: false, error: 'Customer not found.' });
    }

    // Active membership
    const membership = db.prepare(`
      SELECT cm.*, mp.name as tier_name, mp.discount_percent, mp.free_rackets, mp.free_balls, mp.included_sessions_per_month
      FROM customer_memberships cm
      JOIN membership_products mp ON cm.product_id = mp.id
      WHERE cm.customer_id = ? AND cm.status = 'ACTIVE' AND cm.expires_at >= CURRENT_TIMESTAMP
      ORDER BY mp.discount_percent DESC LIMIT 1
    `).get(customer.id);

    // Active package
    const pkg = db.prepare(`
      SELECT * FROM customer_packages
      WHERE customer_phone = ? AND status = 'ACTIVE' AND sessions_remaining > 0
      ORDER BY purchased_at DESC LIMIT 1
    `).get(customer.phone);

    res.json({
      success: true,
      customer: {
        id: customer.id,
        fullName: customer.full_name,
        phone: customer.phone,
        email: customer.email
      },
      activeMembership: membership ? {
        tierId: membership.product_id,
        tierName: membership.tier_name,
        status: membership.status,
        discountPercent: membership.discount_percent,
        freeRackets: Boolean(membership.free_rackets),
        freeBalls: Boolean(membership.free_balls),
        freeSessionsRemaining: membership.free_sessions_remaining,
        expiresAt: membership.expires_at
      } : {
        tierId: 'guest',
        tierName: 'Guest Player',
        status: 'NONE',
        discountPercent: 0
      },
      activePackage: pkg ? {
        id: pkg.id,
        tierName: pkg.product_id,
        sessionsTotal: pkg.sessions_total,
        sessionsRemaining: pkg.sessions_remaining,
        expiresAt: pkg.expires_at
      } : null
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 2. CONTACT / HOTLINE CONFIG (Config-driven)
// -----------------------------------------------------------------------------

router.get(['/config/contact', '/contact'], (req, res) => {
  try {
    const { getSetting } = require('../database');
    const hotlinePhone = getSetting('hotline_phone', '+265981150000');
    const whatsappNumber = getSetting('whatsapp_number', '+265981150000');
    const whatsappPrefill = getSetting('whatsapp_prefill_message', 'Hi Tiger Sports, I want to book a court.');

    res.json({
      success: true,
      hotline_phone: hotlinePhone,
      whatsapp_number: whatsappNumber,
      whatsapp_prefill_message: whatsappPrefill
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 3. FACILITIES, COURTS & 24/7 AVAILABILITY
// -----------------------------------------------------------------------------

router.get('/facilities', (req, res) => {
  try {
    const facilities = [
      {
        id: 'PADEL',
        name: 'Padel',
        tagline: '3 Championship Courts (2 Covered, 1 Open Sky)',
        description: 'Mondo Supercourt XN turf, competition floodlighting, and all-weather panoramic glass.',
        courtsCount: 3,
        hasAddOns: true
      },
      {
        id: 'MULTIPURPOSE',
        name: 'Multipurpose',
        tagline: 'Multi-Sport Floodlit Arena',
        description: 'Professional hardcourt suitable for Futsal, Basketball, Tennis, Volleyball and group training.',
        courtsCount: 1,
        hasAddOns: false
      }
    ];
    res.json({ success: true, facilities });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.get('/courts', (req, res) => {
  try {
    const { facility } = req.query;
    let query = 'SELECT * FROM courts WHERE is_active = 1';
    const params = [];
    if (facility) {
      query += ' AND facility = ?';
      params.push(facility.toUpperCase());
    }
    query += ' ORDER BY display_order ASC';
    const courts = db.prepare(query).all(...params);
    res.json({ success: true, courts });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.get('/availability', (req, res) => {
  try {
    const { date, court_id, facility } = req.query;
    if (!date) {
      return res.status(400).json({ success: false, error: 'Query parameter date (YYYY-MM-DD) is required.' });
    }

    if (court_id) {
      const court = db.prepare('SELECT * FROM courts WHERE id = ?').get(court_id);
      if (!court) return res.status(404).json({ success: false, error: 'Court not found.' });
      const slots = getCourtDailySlots(court_id, date);
      return res.json({ success: true, courtId: court_id, courtName: court.name, facility: court.facility, date, slots });
    }

    let query = 'SELECT * FROM courts WHERE is_active = 1';
    const params = [];
    if (facility) {
      query += ' AND facility = ?';
      params.push(facility.toUpperCase());
    }
    query += ' ORDER BY display_order ASC';
    const courts = db.prepare(query).all(...params);

    const result = courts.map(court => ({
      courtId: court.id,
      courtName: court.name,
      facility: court.facility,
      courtType: court.type,
      slots: getCourtDailySlots(court.id, date)
    }));

    res.json({ success: true, date, courts: result });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 3. PRICING CALCULATION
// -----------------------------------------------------------------------------

router.post('/pricing/calculate', (req, res) => {
  try {
    const {
      courtId,
      date,
      startTime,
      durationHours,
      racketRentals = 0,
      wilsonBallCans = 0,
      customerPhone,
      customerId
    } = req.body;

    if (!courtId || !date || !startTime || !durationHours) {
      return res.status(400).json({
        success: false,
        error: 'Missing required fields: courtId, date, startTime, durationHours.'
      });
    }

    const cleanPhone = customerPhone ? normalizePhone(customerPhone) : null;

    const breakdown = calculateBookingPrice({
      courtId,
      date,
      startTime,
      durationHours,
      racketRentals: parseInt(racketRentals, 10) || 0,
      wilsonBallCans: parseInt(wilsonBallCans, 10) || 0,
      customerId,
      customerPhone: cleanPhone
    });

    res.json({ success: true, pricing: breakdown });
  } catch (err) {
    res.status(400).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 4. BOOKINGS
// -----------------------------------------------------------------------------

router.post('/bookings', optionalAuth, (req, res) => {
  try {
    const {
      courtId,
      date,
      startTime,
      durationHours,
      customerName,
      customerPhone,
      customerEmail,
      paymentMethod = 'ONLINE',
      paymentCarrier = 'AIRTEL',
      racketRentals = 0,
      wilsonBallCans = 0
    } = req.body;

    if (!courtId || !date || !startTime || !durationHours || !customerName || !customerPhone) {
      return res.status(400).json({
        success: false,
        error: 'Missing required fields: courtId, date, startTime, durationHours, customerName, customerPhone.'
      });
    }

    // Duration check: min 1h, 1.5h allowed, max 10h, 30m steps
    const validatedDuration = validateDuration(durationHours);
    const cleanPhone = normalizePhone(customerPhone);

    // Double-booking check
    const availabilityCheck = isSlotAvailable(courtId, date, startTime, validatedDuration);
    if (!availabilityCheck.available) {
      return res.status(409).json({
        success: false,
        error: `Selected slot conflicts with an existing reservation on Court ${courtId} (${availabilityCheck.conflictingBooking.startTime}). Please choose another time.`
      });
    }

    // Pricing calculation with membership benefits
    const pricing = calculateBookingPrice({
      courtId,
      date,
      startTime,
      durationHours: validatedDuration,
      racketRentals: parseInt(racketRentals, 10) || 0,
      wilsonBallCans: parseInt(wilsonBallCans, 10) || 0,
      customerId: req.user ? req.user.id : null,
      customerPhone: cleanPhone
    });

    let packageIdUsed = null;
    let packageSessionsDeducted = 0.0;
    let initialStatus = 'PENDING_VERIFICATION';

    if (paymentMethod === 'VENUE') {
      initialStatus = 'PENDING_VENUE_PAYMENT';
    } else if (paymentMethod === 'PACKAGE') {
      // Find active package with enough remaining sessions
      const activePackage = db.prepare(`
        SELECT * FROM customer_packages
        WHERE customer_phone = ? AND status = 'ACTIVE' AND sessions_remaining >= ?
        ORDER BY purchased_at ASC LIMIT 1
      `).get(cleanPhone, validatedDuration);

      if (!activePackage) {
        return res.status(400).json({
          success: false,
          error: `Insufficient package balance. You need ${validatedDuration} hours, but no package with sufficient remaining hours was found.`
        });
      }

      packageIdUsed = activePackage.id;
      packageSessionsDeducted = validatedDuration;

      // Deduct from package
      db.prepare(`
        UPDATE customer_packages
        SET sessions_used = sessions_used + ?,
            sessions_remaining = sessions_remaining - ?,
            status = CASE WHEN (sessions_remaining - ?) <= 0 THEN 'EXHAUSTED' ELSE 'ACTIVE' END
        WHERE id = ?
      `).run(validatedDuration, validatedDuration, validatedDuration, activePackage.id);

      initialStatus = 'PAID';
    }

    // Look up or create customer profile
    let customer = db.prepare('SELECT id FROM customers WHERE phone = ?').get(cleanPhone);
    let customerId = customer ? customer.id : null;
    if (!customer) {
      customerId = `cust_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
      db.prepare(`
        INSERT INTO customers (id, full_name, phone, email)
        VALUES (?, ?, ?, ?)
      `).run(customerId, customerName.trim(), cleanPhone, customerEmail ? customerEmail.trim() : null);
    }

    const bookingId = `TS-${date.replace(/-/g, '').slice(2)}-${Math.floor(1000 + Math.random() * 9000)}`;

    db.prepare(`
      INSERT INTO bookings (
        id, court_id, customer_id, customer_name, customer_phone, customer_email,
        date, start_time, end_time, duration_hours,
        court_gross_amount, membership_discount_amount, add_ons_gross_amount, add_ons_waiver_amount, total_net_amount,
        racket_rentals, wilson_ball_cans, payment_method, payment_carrier, status,
        package_id_used, package_sessions_deducted, membership_tier_applied, created_by
      ) VALUES (
        ?, ?, ?, ?, ?, ?,
        ?, ?, ?, ?,
        ?, ?, ?, ?, ?,
        ?, ?, ?, ?, ?,
        ?, ?, ?, ?
      )
    `).run(
      bookingId, courtId, customerId, customerName.trim(), cleanPhone, customerEmail ? customerEmail.trim() : null,
      date, startTime, pricing.endTime, validatedDuration,
      pricing.courtGrossAmount, pricing.membershipDiscountAmount, pricing.addOnsGrossAmount, pricing.addOnsWaiverAmount,
      (paymentMethod === 'PACKAGE' ? pricing.addOnsNetAmount : pricing.totalNetAmount),
      pricing.racketRentals, pricing.wilsonBallCans, paymentMethod, paymentCarrier, initialStatus,
      packageIdUsed, packageSessionsDeducted, pricing.activeMembership ? pricing.activeMembership.tierName : null, 'CUSTOMER'
    );

    const booking = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);

    res.status(201).json({
      success: true,
      message: 'Court reserved successfully.',
      booking: {
        ...booking,
        courtName: pricing.courtName,
        courtType: pricing.courtType,
        pricing
      }
    });
  } catch (err) {
    res.status(400).json({ success: false, error: err.message });
  }
});

// Upload proof file
router.post('/bookings/:id/proof', upload.single('file'), (req, res) => {
  try {
    const bookingId = req.params.id;
    const booking = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);
    if (!booking) {
      return res.status(404).json({ success: false, error: 'Booking not found.' });
    }

    if (!req.file) {
      return res.status(400).json({ success: false, error: 'No image file uploaded.' });
    }

    const proofUrl = `/uploads/${req.file.filename}`;

    db.prepare(`
      UPDATE bookings
      SET proof_file_url = ?,
          status = 'PENDING_VERIFICATION',
          updated_at = CURRENT_TIMESTAMP
      WHERE id = ?
    `).run(proofUrl, bookingId);

    const updated = db.prepare('SELECT * FROM bookings WHERE id = ?').get(bookingId);

    res.json({
      success: true,
      message: 'Payment proof uploaded successfully.',
      booking: updated
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.get('/bookings/my', optionalAuth, (req, res) => {
  try {
    const phone = req.query.phone ? normalizePhone(req.query.phone) : (req.user ? req.user.phone : null);
    if (!phone) {
      return res.status(400).json({ success: false, error: 'Phone number or auth required.' });
    }

    const bookings = db.prepare(`
      SELECT b.*, c.name as court_name, c.type as court_type
      FROM bookings b
      JOIN courts c ON b.court_id = c.id
      WHERE b.customer_phone = ?
      ORDER BY b.date DESC, b.start_time DESC
    `).all(phone);

    res.json({ success: true, phone, bookings });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 5. PACKAGES
// -----------------------------------------------------------------------------

router.get('/packages', (req, res) => {
  try {
    const packages = db.prepare('SELECT * FROM package_products WHERE is_active = 1 ORDER BY display_order ASC').all();
    res.json({ success: true, packages });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.post('/packages/purchase', (req, res) => {
  try {
    const { packageId, customerName, customerPhone, paymentMethod = 'ONLINE' } = req.body;
    if (!packageId || !customerName || !customerPhone) {
      return res.status(400).json({ success: false, error: 'packageId, customerName, and customerPhone are required.' });
    }

    const pkgProduct = db.prepare('SELECT * FROM package_products WHERE id = ?').get(packageId);
    if (!pkgProduct) {
      return res.status(404).json({ success: false, error: 'Package product not found.' });
    }

    const cleanPhone = normalizePhone(customerPhone);
    let customer = db.prepare('SELECT id FROM customers WHERE phone = ?').get(cleanPhone);
    let customerId = customer ? customer.id : null;
    if (!customer) {
      customerId = `cust_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
      db.prepare('INSERT INTO customers (id, full_name, phone) VALUES (?, ?, ?)').run(customerId, customerName.trim(), cleanPhone);
    }

    const cpId = `CP-${Date.now().toString().slice(-6)}`;
    const expiresAt = new Date(Date.now() + pkgProduct.validity_days * 86400000).toISOString();

    db.prepare(`
      INSERT INTO customer_packages (
        id, customer_id, customer_phone, customer_name, product_id,
        sessions_total, sessions_used, sessions_remaining, expires_at, status
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `).run(cpId, customerId, cleanPhone, customerName.trim(), packageId, pkgProduct.sessions, 0.0, pkgProduct.sessions, expiresAt, 'ACTIVE');

    const customerPackage = db.prepare('SELECT * FROM customer_packages WHERE id = ?').get(cpId);

    res.status(201).json({
      success: true,
      message: `Purchased ${pkgProduct.name} successfully. ${pkgProduct.sessions} hours credited.`,
      customerPackage
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 6. MEMBERSHIPS
// -----------------------------------------------------------------------------

router.get('/memberships', (req, res) => {
  try {
    const memberships = db.prepare('SELECT * FROM membership_products WHERE is_active = 1 ORDER BY display_order ASC').all();
    res.json({ success: true, memberships });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.post('/memberships/subscribe', optionalAuth, (req, res) => {
  try {
    const { tierId, phone, fullName, paymentMethod = 'ONLINE', isAnnual = false } = req.body;
    const targetPhone = phone ? normalizePhone(phone) : (req.user ? req.user.phone : null);
    if (!tierId || !targetPhone) {
      return res.status(400).json({ success: false, error: 'tierId and phone number are required.' });
    }

    const tier = db.prepare('SELECT * FROM membership_products WHERE id = ?').get(tierId);
    if (!tier) {
      return res.status(404).json({ success: false, error: 'Membership tier not found.' });
    }

    let customer = db.prepare('SELECT * FROM customers WHERE phone = ?').get(targetPhone);
    let customerId = customer ? customer.id : null;
    if (!customer) {
      customerId = `cust_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
      db.prepare('INSERT INTO customers (id, full_name, phone) VALUES (?, ?, ?)').run(customerId, (fullName || 'Padel Player').trim(), targetPhone);
      customer = db.prepare('SELECT * FROM customers WHERE id = ?').get(customerId);
    }

    const validityDays = isAnnual ? 365 : 30;
    const startsAt = new Date().toISOString();
    const expiresAt = new Date(Date.now() + validityDays * 86400000).toISOString();
    const cmId = `CM-${Date.now().toString().slice(-6)}`;

    // Cancel old active memberships
    db.prepare("UPDATE customer_memberships SET status = 'EXPIRED' WHERE customer_id = ? AND status = 'ACTIVE'").run(customerId);

    db.prepare(`
      INSERT INTO customer_memberships (
        id, customer_id, product_id, status, starts_at, expires_at, free_sessions_remaining
      ) VALUES (?, ?, ?, 'ACTIVE', ?, ?, ?)
    `).run(cmId, customerId, tierId, startsAt, expiresAt, tier.included_sessions_per_month);

    res.json({
      success: true,
      message: `Welcome to ${tier.name}! Your membership is now ACTIVE.`,
      membership: {
        id: cmId,
        tierId: tier.id,
        tierName: tier.name,
        status: 'ACTIVE',
        startsAt,
        expiresAt,
        freeSessionsRemaining: tier.included_sessions_per_month
      }
    });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

// -----------------------------------------------------------------------------
// 7. CLUB EVENTS
// -----------------------------------------------------------------------------

router.get('/events', (req, res) => {
  try {
    const { facility } = req.query;
    let query = `
      SELECT e.*, c.name as court_name, COALESCE(e.facility, 'PADEL') as facility
      FROM club_events e
      LEFT JOIN courts c ON e.court_id = c.id
    `;
    const params = [];
    if (facility && facility.toUpperCase() !== 'ALL') {
      query += ` WHERE UPPER(COALESCE(e.facility, 'PADEL')) = ?`;
      params.push(facility.toUpperCase());
    }
    query += ` ORDER BY e.date ASC, e.time ASC`;
    const events = db.prepare(query).all(...params);
    res.json({ success: true, events });
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

router.post('/events/:id/register', optionalAuth, (req, res) => {
  try {
    const eventId = req.params.id;
    const { customerName, customerPhone } = req.body;
    const phone = customerPhone ? normalizePhone(customerPhone) : (req.user ? req.user.phone : null);
    const name = customerName || (req.user ? req.user.fullName : 'Player');

    if (!phone) {
      return res.status(400).json({ success: false, error: 'Phone number required to register.' });
    }

    const event = db.prepare('SELECT * FROM club_events WHERE id = ?').get(eventId);
    if (!event) return res.status(404).json({ success: false, error: 'Event not found.' });

    // Check member-only restriction
    if (event.is_members_only) {
      const activeMember = db.prepare(`
        SELECT cm.id FROM customer_memberships cm
        JOIN customers c ON cm.customer_id = c.id
        WHERE c.phone = ? AND cm.status = 'ACTIVE' AND cm.expires_at >= CURRENT_TIMESTAMP
      `).get(phone);

      if (!activeMember) {
        return res.status(403).json({
          success: false,
          error: 'This event is exclusive to active Club and Elite Pro members. Please join or upgrade your membership.'
        });
      }
    }

    const regId = `ER-${Date.now()}`;
    db.prepare(`
      INSERT INTO event_registrations (id, event_id, customer_name, customer_phone)
      VALUES (?, ?, ?, ?)
    `).run(regId, eventId, name.trim(), phone);

    db.prepare('UPDATE club_events SET current_participants = current_participants + 1 WHERE id = ?').run(eventId);

    res.json({ success: true, message: `Registered for ${event.title} successfully!` });
  } catch (err) {
    if (err.message && err.message.includes('UNIQUE')) {
      return res.status(409).json({ success: false, error: 'You are already registered for this event.' });
    }
    res.status(500).json({ success: false, error: err.message });
  }
});

module.exports = router;
