const { db } = require('../database');
const { timeToMinutes, minutesToTime } = require('./pricing');

/**
 * Checks if a specific court has overlapping active bookings or recurring holds for the specified time range.
 * Returns true if available, false if there is a conflict.
 */
function isSlotAvailable(courtId, date, startTime, durationHours, excludeBookingId = null) {
  const reqStart = timeToMinutes(startTime);
  const reqEnd = reqStart + Math.round(durationHours * 60);

  // 1. Check existing customer and staff bookings
  let query = `
    SELECT id, start_time, duration_hours, customer_name, status
    FROM bookings
    WHERE court_id = ?
      AND date = ?
      AND status NOT IN ('CANCELLED', 'REJECTED', 'EXPIRED')
  `;
  const params = [courtId, date];

  if (excludeBookingId) {
    query += ` AND id != ?`;
    params.push(excludeBookingId);
  }

  const existingBookings = db.prepare(query).all(...params);

  for (const b of existingBookings) {
    const bStart = timeToMinutes(b.start_time);
    const bEnd = bStart + Math.round(b.duration_hours * 60);

    // Overlap condition: (reqStart < bEnd && reqEnd > bStart)
    if (reqStart < bEnd && reqEnd > bStart) {
      return {
        available: false,
        conflictingBooking: {
          id: b.id,
          startTime: b.start_time,
          customerName: b.customer_name,
          status: b.status
        }
      };
    }
  }

  // 2. Check weekly recurring holds (Admin / Hotline recurring holds)
  const dayOfWeek = new Date(date + 'T00:00:00').getDay();
  const recurringHolds = db.prepare(`
    SELECT id, start_time, end_time, duration_hours, title
    FROM recurring_holds
    WHERE court_id = ?
      AND day_of_week = ?
      AND is_active = 1
  `).all(courtId, dayOfWeek);

  for (const h of recurringHolds) {
    const hStart = timeToMinutes(h.start_time);
    const hEnd = timeToMinutes(h.end_time);

    if (reqStart < hEnd && reqEnd > hStart) {
      return {
        available: false,
        conflictingBooking: {
          id: h.id,
          startTime: h.start_time,
          customerName: h.title,
          status: 'RECURRING_HOLD'
        }
      };
    }
  }

  return { available: true };
}

/**
 * Generates 24/7 availability matrix for a court on a date (00:00 to 23:30 in 30-min steps).
 * Evaluates both one-off bookings and weekly recurring holds.
 */
function getCourtDailySlots(courtId, date) {
  const existingBookings = db.prepare(`
    SELECT id, start_time, duration_hours, customer_name, status
    FROM bookings
    WHERE court_id = ?
      AND date = ?
      AND status NOT IN ('CANCELLED', 'REJECTED', 'EXPIRED')
  `).all(courtId, date);

  const dayOfWeek = new Date(date + 'T00:00:00').getDay();
  const recurringHolds = db.prepare(`
    SELECT id, start_time, end_time, duration_hours, title
    FROM recurring_holds
    WHERE court_id = ?
      AND day_of_week = ?
      AND is_active = 1
  `).all(courtId, dayOfWeek);

  const slots = [];
  // 24 hours * 2 = 48 half-hour slots (00:00 to 23:30)
  for (let m = 0; m < 24 * 60; m += 30) {
    const slotStartStr = minutesToTime(m);
    const slotEndStr = minutesToTime(m + 30);
    const slotEndM = m + 30;

    // Check one-off booking conflict
    const bookingConflict = existingBookings.find(b => {
      const bStart = timeToMinutes(b.start_time);
      const bEnd = bStart + Math.round(b.duration_hours * 60);
      return m < bEnd && slotEndM > bStart;
    });

    // Check recurring hold conflict
    const holdConflict = recurringHolds.find(h => {
      const hStart = timeToMinutes(h.start_time);
      const hEnd = timeToMinutes(h.end_time);
      return m < hEnd && slotEndM > hStart;
    });

    const isConflict = Boolean(bookingConflict || holdConflict);
    const conflictName = bookingConflict ? bookingConflict.customer_name : (holdConflict ? holdConflict.title : null);
    const conflictId = bookingConflict ? bookingConflict.id : (holdConflict ? holdConflict.id : null);
    const conflictStatus = bookingConflict ? bookingConflict.status : (holdConflict ? 'RECURRING_HOLD' : 'AVAILABLE');

    slots.push({
      startTime: slotStartStr,
      endTime: slotEndStr,
      isAvailable: !isConflict,
      isPeak: (m >= 17 * 60 || m < 6 * 60), // 17:00 onwards & overnight
      bookedBy: conflictName,
      bookingId: conflictId,
      status: conflictStatus
    });
  }

  return slots;
}

module.exports = {
  isSlotAvailable,
  getCourtDailySlots
};
