const { db, getSetting } = require('../database');

/**
 * Checks for unverified online mobile money bookings that have exceeded
 * the pending timeout and marks them EXPIRED to release the slot.
 */
function expireStaleBookings() {
  const timeoutMinutes = parseInt(getSetting('pending_timeout_minutes', '30'), 10);
  const cutoffTime = new Date(Date.now() - timeoutMinutes * 60 * 1000).toISOString();

  // Find bookings in PENDING_VERIFICATION created before cutoff
  const staleBookings = db.prepare(`
    SELECT id, court_id, date, start_time, customer_name, customer_phone, package_id_used, package_sessions_deducted
    FROM bookings
    WHERE status = 'PENDING_VERIFICATION'
      AND payment_method = 'ONLINE'
      AND created_at < ?
  `).all(cutoffTime);

  if (staleBookings.length > 0) {
    console.log(`[Auto-Expiration] Found ${staleBookings.length} stale unverified bookings to expire.`);

    for (const b of staleBookings) {
      // If package sessions were deducted, restore them
      if (b.package_id_used && b.package_sessions_deducted > 0) {
        db.prepare(`
          UPDATE customer_packages
          SET sessions_used = sessions_used - ?,
              sessions_remaining = sessions_remaining + ?
          WHERE id = ?
        `).run(b.package_sessions_deducted, b.package_sessions_deducted, b.package_id_used);
      }

      // Mark expired
      db.prepare(`
        UPDATE bookings
        SET status = 'EXPIRED',
            rejection_reason = 'Payment proof was not verified within the allowed time limit (' || ? || ' minutes). Slot released.',
            updated_at = CURRENT_TIMESTAMP
        WHERE id = ?
      `).run(timeoutMinutes, b.id);

      console.log(`[Auto-Expiration] Expired booking ${b.id} on Court ${b.court_id} (${b.date} ${b.start_time}).`);
    }
  }

  return staleBookings.length;
}

/**
 * Starts background expiration timer
 */
function startExpirationWorker(intervalMs = 60000) {
  console.log(`[Auto-Expiration Worker] Initialized (interval: ${intervalMs / 1000}s)`);
  // Run once immediately
  try {
    expireStaleBookings();
  } catch (err) {
    console.error('[Auto-Expiration Worker Error]', err);
  }

  return setInterval(() => {
    try {
      expireStaleBookings();
    } catch (err) {
      console.error('[Auto-Expiration Worker Error]', err);
    }
  }, intervalMs);
}

module.exports = {
  expireStaleBookings,
  startExpirationWorker
};
