/**
 * =============================================================================
 * TIGER SPORTS PADEL CANCELLATION POLICY
 *
 * Rules:
 * 1. If the client cancels 24 hours or more before the scheduled booking date
 *    and time, the cancellation is free (no charge: 0).
 * 2. If the client cancels less than 24 hours before the scheduled booking date
 *    and time, charge the client 30% of the booking fee.
 * 3. The function returns the amount to be charged to the client (either 0 or 30% of bookingFee).
 * =============================================================================
 */

const TWENTY_FOUR_HOURS_MS = 24 * 60 * 60 * 1000; // 86,400,000 ms
const CANCELLATION_FEE_RATE = 0.30; // 30%

/**
 * Calculates cancellation fee charged to client.
 *
 * @param {string|Date|number} bookingDateTime - Scheduled date and time of booking
 * @param {string|Date|number} cancelRequestTime - Time client requested cancellation
 * @param {number} bookingFee - Total booking fee amount
 * @returns {number} Amount charged to client (0 or 30% of bookingFee)
 */
function cancelBooking(bookingDateTime, cancelRequestTime, bookingFee) {
  const bookingTimeMs = parseTimestamp(bookingDateTime);
  const cancelTimeMs = parseTimestamp(cancelRequestTime);

  const diffMs = bookingTimeMs - cancelTimeMs;

  if (diffMs >= TWENTY_FOUR_HOURS_MS) {
    return 0;
  } else {
    return Math.round(bookingFee * CANCELLATION_FEE_RATE);
  }
}

/**
 * Helper to normalize string, Date, or numeric timestamps to milliseconds
 */
function parseTimestamp(val) {
  if (val instanceof Date) return val.getTime();
  if (typeof val === 'number') return val;
  if (typeof val === 'string') {
    // Handle "YYYY-MM-DD HH:mm" without 'T'
    const normalized = val.includes('T') ? val : val.replace(' ', 'T');
    const parsed = new Date(normalized).getTime();
    if (!isNaN(parsed)) return parsed;
  }
  throw new Error(`Invalid date/time value: ${val}`);
}

module.exports = {
  TWENTY_FOUR_HOURS_MS,
  CANCELLATION_FEE_RATE,
  cancelBooking
};
