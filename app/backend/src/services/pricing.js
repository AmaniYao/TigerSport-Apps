const { db, getSetting } = require('../database');

/**
 * Validates requested booking duration
 * Min 1 hour, max 10 hours, 30-minute steps for lengths >= 1.0 hour.
 */
function validateDuration(durationHours) {
  const dur = parseFloat(durationHours);
  if (isNaN(dur) || dur < 1.0) {
    throw new Error('Minimum booking duration is 1 hour (no 30-minute-only bookings).');
  }
  if (dur > 10.0) {
    throw new Error('Maximum booking duration is 10 hours.');
  }
  // Check that duration is a multiple of 0.5 (e.g. 1.0, 1.5, 2.0, 2.5...)
  const remainder = (dur * 10) % 5;
  if (remainder !== 0) {
    throw new Error('Booking duration must be in 30-minute increments (e.g., 1.0h, 1.5h, 2.0h, 2.5h).');
  }
  return dur;
}

/**
 * Determines DayType: Mon-Fri = WEEKDAY; Sat = WEEKEND; Sun = SUNDAY_FAMILY
 */
function getDayType(dateStr) {
  // Optional check for known public holidays
  const publicHolidays = ['2026-01-01', '2026-01-15', '2026-03-03', '2026-05-01', '2026-07-06', '2026-10-15', '2026-12-25', '2026-12-26'];
  if (publicHolidays.includes(dateStr)) {
    return 'WEEKEND';
  }
  const date = new Date(dateStr + 'T00:00:00');
  const day = date.getDay(); // 0 is Sunday, 6 is Saturday
  if (day === 0) return 'SUNDAY_FAMILY';
  if (day === 6) return 'WEEKEND';
  return 'WEEKDAY';
}

/**
 * Converts "HH:mm" to minutes since midnight
 */
function timeToMinutes(timeStr) {
  const [h, m] = timeStr.split(':').map(Number);
  return h * 60 + m;
}

/**
 * Converts minutes since midnight to "HH:mm"
 */
function minutesToTime(totalMinutes) {
  const normalized = totalMinutes % (24 * 60);
  const h = Math.floor(normalized / 60);
  const m = normalized % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

/**
 * Calculates end time given start time and duration hours
 */
function calculateEndTime(startTime, durationHours) {
  const startMin = timeToMinutes(startTime);
  const endMin = startMin + Math.round(durationHours * 60);
  return minutesToTime(endMin);
}

/**
 * Returns hourly rate for specific court type, day type, and time slot from database
 */
function getHourlyRate(courtType, dayType, timeSlot) {
  const row = db.prepare(`
    SELECT rate_per_hour_mwk FROM rate_rules
    WHERE court_type = ? AND day_type = ? AND time_slot = ?
  `).get(courtType, dayType, timeSlot);

  if (row) return row.rate_per_hour_mwk;

  // Fallback defaults
  if (courtType === 'COVERED') {
    if (dayType === 'WEEKDAY') return timeSlot === 'DAY' ? 50000 : 80000;
    if (dayType === 'WEEKEND') return timeSlot === 'DAY' ? 70000 : 80000;
    return timeSlot === 'DAY' ? 40000 : 50000; // SUNDAY_FAMILY
  } else if (courtType === 'MULTIPURPOSE') {
    if (dayType === 'WEEKDAY') return timeSlot === 'DAY' ? 35000 : 60000;
    if (dayType === 'WEEKEND') return timeSlot === 'DAY' ? 50000 : 60000;
    return timeSlot === 'DAY' ? 25000 : 35000; // SUNDAY_FAMILY
  } else {
    if (dayType === 'WEEKDAY') return timeSlot === 'DAY' ? 40000 : 80000;
    if (dayType === 'WEEKEND') return timeSlot === 'DAY' ? 60000 : 80000;
    return timeSlot === 'DAY' ? 30000 : 40000; // SUNDAY_FAMILY
  }
}

/**
 * Calculates pricing for a booking:
 * - 24/7 hours allowed
 * - Per half-hour segment evaluation across 17:00 split
 * - Active membership discount & free equipment waivers
 * - Add-ons strictly Padel only
 */
function calculateBookingPrice({
  courtId,
  date,
  startTime,
  durationHours,
  racketRentals = 0,
  wilsonBallCans = 0,
  customerId = null,
  customerPhone = null
}) {
  const duration = validateDuration(durationHours);

  // Fetch court
  const court = db.prepare('SELECT * FROM courts WHERE id = ?').get(courtId);
  if (!court) {
    throw new Error(`Court ${courtId} not found.`);
  }

  const dayType = getDayType(date);
  const eveningSplitHour = parseInt(getSetting('evening_split_hour', '17'), 10);
  const splitMinutes = eveningSplitHour * 60; // 17:00 = 1020 mins

  const dayRateHourly = getHourlyRate(court.type, dayType, 'DAY');
  const eveningRateHourly = getHourlyRate(court.type, dayType, 'EVENING');

  const startMin = timeToMinutes(startTime);
  const totalHalfHours = Math.round(duration * 2);

  let dayHours = 0.0;
  let eveningHours = 0.0;
  let courtGrossAmount = 0;

  for (let i = 0; i < totalHalfHours; i++) {
    const segmentStartMin = (startMin + i * 30) % (24 * 60);
    // Before 17:00 = Day; 17:00 and after (including overnight >= 17:00 or < 06:00 if night)
    const isEveningSegment = segmentStartMin >= splitMinutes || segmentStartMin < (6 * 60);

    if (isEveningSegment) {
      eveningHours += 0.5;
      courtGrossAmount += Math.round(eveningRateHourly * 0.5);
    } else {
      dayHours += 0.5;
      courtGrossAmount += Math.round(dayRateHourly * 0.5);
    }
  }

  // Check active customer membership
  let activeMembership = null;
  if (customerId || customerPhone) {
    let query = `
      SELECT cm.*, mp.name as tier_name, mp.discount_percent, mp.free_rackets, mp.free_balls, mp.included_sessions_per_month
      FROM customer_memberships cm
      JOIN membership_products mp ON cm.product_id = mp.id
      JOIN customers c ON cm.customer_id = c.id
      WHERE cm.status = 'ACTIVE' AND cm.expires_at >= CURRENT_TIMESTAMP
    `;
    if (customerId) {
      query += ` AND cm.customer_id = '${customerId}'`;
    } else if (customerPhone) {
      query += ` AND c.phone = '${customerPhone}'`;
    }
    query += ` ORDER BY mp.discount_percent DESC LIMIT 1`;
    activeMembership = db.prepare(query).get();
  }

  // Calculate membership discount on court gross
  const discountPercent = activeMembership ? activeMembership.discount_percent : 0;
  const membershipDiscountAmount = Math.round((courtGrossAmount * discountPercent) / 100);
  const courtNetAmount = courtGrossAmount - membershipDiscountAmount;

  // Add-ons are Padel only!
  const isPadel = (court.facility === 'PADEL' || court.type === 'COVERED' || court.type === 'OPEN');
  const actualRackets = isPadel ? Math.max(0, parseInt(racketRentals || 0, 10)) : 0;
  const actualBalls = isPadel ? Math.max(0, parseInt(wilsonBallCans || 0, 10)) : 0;

  const racketPrice = parseInt(getSetting('racket_rental_price_mwk', '5000'), 10);
  const ballPrice = parseInt(getSetting('wilson_ball_can_price_mwk', '50000'), 10);

  const racketsGross = actualRackets * racketPrice;
  const ballsGross = actualBalls * ballPrice;
  const addOnsGrossAmount = racketsGross + ballsGross;

  let addOnsWaiverAmount = 0;
  if (activeMembership && isPadel) {
    if (activeMembership.free_rackets && racketsGross > 0) {
      addOnsWaiverAmount += racketsGross;
    }
    if (activeMembership.free_balls && ballsGross > 0) {
      addOnsWaiverAmount += ballsGross;
    }
  }
  const addOnsNetAmount = Math.max(0, addOnsGrossAmount - addOnsWaiverAmount);

  const totalNetAmount = courtNetAmount + addOnsNetAmount;
  const endTime = calculateEndTime(startTime, duration);

  return {
    courtId,
    courtName: court.name,
    courtType: court.type,
    date,
    dayType,
    startTime,
    endTime,
    durationHours: duration,
    dayHours,
    dayRateHourly,
    daySubtotal: Math.round(dayHours * dayRateHourly),
    eveningHours,
    eveningRateHourly,
    eveningSubtotal: Math.round(eveningHours * eveningRateHourly),
    courtGrossAmount,
    membershipDiscountPercent: discountPercent,
    membershipDiscountAmount,
    courtNetAmount,
    racketRentals,
    wilsonBallCans,
    addOnsGrossAmount,
    addOnsWaiverAmount,
    addOnsNetAmount,
    totalNetAmount,
    activeMembership: activeMembership ? {
      tierId: activeMembership.product_id,
      tierName: activeMembership.tier_name,
      discountPercent: activeMembership.discount_percent,
      freeRackets: Boolean(activeMembership.free_rackets),
      freeBalls: Boolean(activeMembership.free_balls)
    } : null
  };
}

module.exports = {
  validateDuration,
  getDayType,
  timeToMinutes,
  minutesToTime,
  calculateEndTime,
  getHourlyRate,
  calculateBookingPrice
};
