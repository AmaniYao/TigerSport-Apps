const assert = require('assert');
const { db } = require('../src/database');
const { calculateBookingPrice, validateDuration, getDayType } = require('../src/services/pricing');
const { isSlotAvailable } = require('../src/services/availability');
const { expireStaleBookings } = require('../src/services/expiration');
const { cancelBooking } = require('../src/services/cancellation');

async function runTests() {
  console.log('🧪 Starting Tiger Sports Backend Production Test Suite...\n');
  let passed = 0;
  let failed = 0;

  function test(name, fn) {
    try {
      fn();
      console.log(`  ✅ ${name}`);
      passed++;
    } catch (err) {
      console.error(`  ❌ ${name}:`, err.message);
      failed++;
    }
  }

  // 1. DURATION VALIDATION TESTS
  test('Duration: Rejects bookings shorter than 1 hour', () => {
    assert.throws(() => validateDuration(0.5), /Minimum booking duration is 1 hour/);
  });

  test('Duration: Allows 1.0 hour booking', () => {
    const dur = validateDuration(1.0);
    assert.strictEqual(dur, 1.0);
  });

  test('Duration: Allows 1 hour 30 minutes (1.5h) booking', () => {
    const dur = validateDuration(1.5);
    assert.strictEqual(dur, 1.5);
  });

  test('Duration: Rejects invalid step intervals like 1.25h', () => {
    assert.throws(() => validateDuration(1.25), /in 30-minute increments/);
  });

  test('Duration: Rejects duration exceeding 10 hours', () => {
    assert.throws(() => validateDuration(10.5), /Maximum booking duration is 10 hours/);
  });

  // 2. DAY TYPE TESTS
  test('DayType: Mon-Fri = WEEKDAY, Sat = WEEKEND, Sun = SUNDAY_FAMILY', () => {
    assert.strictEqual(getDayType('2026-10-02'), 'WEEKDAY'); // Friday
    assert.strictEqual(getDayType('2026-10-03'), 'WEEKEND'); // Saturday
    assert.strictEqual(getDayType('2026-10-04'), 'SUNDAY_FAMILY'); // Sunday
  });

  // 3. PRICING & 17:00 SPLIT PRICING TESTS
  test('Pricing: Covered Weekday spanning 16:00 - 18:00 (1h Day @ 50k + 1h Evening @ 80k = 130k MWK)', () => {
    const pricing = calculateBookingPrice({
      courtId: 'court-1',
      date: '2026-10-02', // Weekday
      startTime: '16:00',
      durationHours: 2.0
    });

    assert.strictEqual(pricing.dayHours, 1.0);
    assert.strictEqual(pricing.dayRateHourly, 50000);
    assert.strictEqual(pricing.eveningHours, 1.0);
    assert.strictEqual(pricing.eveningRateHourly, 80000);
    assert.strictEqual(pricing.courtGrossAmount, 130000);
    assert.strictEqual(pricing.totalNetAmount, 130000);
  });

  test('Pricing: Open Sky Sunday Family 15:30 - 17:30 (1.5h Day @ 30k + 0.5h Evening @ 40k = 45k + 20k = 65k MWK)', () => {
    const pricing = calculateBookingPrice({
      courtId: 'court-3',
      date: '2026-10-04', // Sunday
      startTime: '15:30',
      durationHours: 2.0
    });

    assert.strictEqual(pricing.dayHours, 1.5);
    assert.strictEqual(pricing.eveningHours, 0.5);
    assert.strictEqual(pricing.courtGrossAmount, 65000);
  });

  test('Pricing: Club Member discount (15% off court + free rackets)', () => {
    const pricing = calculateBookingPrice({
      courtId: 'court-1',
      date: '2026-10-02',
      startTime: '17:00',
      durationHours: 2.0, // 2h * 80,000 = 160,000 gross
      racketRentals: 2,   // 2 * 5,000 = 10,000 gross
      customerPhone: '+265998765432' // Demo Club Member
    });

    assert.strictEqual(pricing.courtGrossAmount, 160000);
    assert.strictEqual(pricing.membershipDiscountPercent, 15);
    assert.strictEqual(pricing.membershipDiscountAmount, 24000); // 15% of 160,000
    assert.strictEqual(pricing.courtNetAmount, 136000);
    // Free rackets waiver
    assert.strictEqual(pricing.addOnsGrossAmount, 10000);
    assert.strictEqual(pricing.addOnsWaiverAmount, 10000);
    assert.strictEqual(pricing.addOnsNetAmount, 0);
    assert.strictEqual(pricing.totalNetAmount, 136000);
  });

  // 4. OVERLAP & DOUBLE-BOOKING PREVENTION
  test('Availability: Detects overlapping bookings on same court', () => {
    // Insert a test booking
    const testId = `test_${Date.now()}`;
    db.prepare(`
      INSERT INTO bookings (id, court_id, customer_name, customer_phone, date, start_time, end_time, duration_hours, payment_method, status)
      VALUES (?, 'court-1', 'Test Player', '+265991112222', '2026-11-10', '14:00', '15:30', 1.5, 'VENUE', 'PAID')
    `).run(testId);

    // Overlapping query: 14:30 - 16:00
    const check1 = isSlotAvailable('court-1', '2026-11-10', '14:30', 1.5);
    assert.strictEqual(check1.available, false);

    // Non-overlapping query on different court: 14:00 - 15:30 on Court 2
    const check2 = isSlotAvailable('court-2', '2026-11-10', '14:00', 1.5);
    assert.strictEqual(check2.available, true);

    // Clean up test booking
    db.prepare('DELETE FROM bookings WHERE id = ?').run(testId);
  });

  // 5. PACKAGE CONSUMPTION & RESTORATION
  test('Packages: 1.5h booking consumes 1.5 sessions', () => {
    const pkgId = `pkg_test_${Date.now()}`;
    db.prepare(`
      INSERT INTO customer_packages (id, customer_phone, customer_name, product_id, sessions_total, sessions_used, sessions_remaining, expires_at, status)
      VALUES (?, '+265990001111', 'Package User', 'club-10', 10.0, 0.0, 10.0, '2026-12-31', 'ACTIVE')
    `).run(pkgId);

    // Simulate 1.5h consumption
    db.prepare(`
      UPDATE customer_packages
      SET sessions_used = sessions_used + 1.5,
          sessions_remaining = sessions_remaining - 1.5
      WHERE id = ?
    `).run(pkgId);

    let pkg = db.prepare('SELECT * FROM customer_packages WHERE id = ?').get(pkgId);
    assert.strictEqual(pkg.sessions_remaining, 8.5);

    // Simulate cancellation / restoration
    db.prepare(`
      UPDATE customer_packages
      SET sessions_used = sessions_used - 1.5,
          sessions_remaining = sessions_remaining + 1.5
      WHERE id = ?
    `).run(pkgId);

    pkg = db.prepare('SELECT * FROM customer_packages WHERE id = ?').get(pkgId);
    assert.strictEqual(pkg.sessions_remaining, 10.0);

    // Cleanup
    db.prepare('DELETE FROM customer_packages WHERE id = ?').run(pkgId);
  });

  // 6. AUTO-EXPIRATION OF STALE BOOKINGS
  test('Auto-Expiration: Expires unverified bookings and releases slots', () => {
    const staleId = `stale_${Date.now()}`;
    const oldTime = new Date(Date.now() - 40 * 60 * 1000).toISOString(); // 40 mins ago
    db.prepare(`
      INSERT INTO bookings (id, court_id, customer_name, customer_phone, date, start_time, end_time, duration_hours, payment_method, status, created_at)
      VALUES (?, 'court-2', 'Stale Player', '+265882223333', '2026-11-12', '18:00', '19:30', 1.5, 'ONLINE', 'PENDING_VERIFICATION', ?)
    `).run(staleId, oldTime);

    const expiredCount = expireStaleBookings();
    assert.ok(expiredCount >= 1);

    const booking = db.prepare('SELECT status FROM bookings WHERE id = ?').get(staleId);
    assert.strictEqual(booking.status, 'EXPIRED');

    // Slot is now available again
    const check = isSlotAvailable('court-2', '2026-11-12', '18:00', 1.5);
    assert.strictEqual(check.available, true);

    // Cleanup
    db.prepare('DELETE FROM bookings WHERE id = ?').run(staleId);
  });

  // 7. CANCELLATION POLICY TESTS
  test('Cancellation Policy: Free cancellation (0 MWK) 24 hours or more before booking', () => {
    const bookingFee = 100000; // 100,000 MWK
    const bookingTime = '2026-10-05 18:00';

    // Cancelled 26 hours before
    const cancelTime1 = '2026-10-04 16:00';
    assert.strictEqual(cancelBooking(bookingTime, cancelTime1, bookingFee), 0);

    // Cancelled exactly 24 hours before
    const cancelTime2 = '2026-10-04 18:00';
    assert.strictEqual(cancelBooking(bookingTime, cancelTime2, bookingFee), 0);
  });

  test('Cancellation Policy: 30% fee when cancelling less than 24 hours before booking', () => {
    const bookingFee = 100000; // 100,000 MWK
    const bookingTime = '2026-10-05 18:00';

    // Cancelled 23h59m before (18:01 previous day) -> 30% of 100,000 = 30,000 MWK
    const cancelTime1 = '2026-10-04 18:01';
    assert.strictEqual(cancelBooking(bookingTime, cancelTime1, bookingFee), 30000);

    // Cancelled 2 hours before (16:00 same day) -> 30% of 80,000 = 24,000 MWK
    assert.strictEqual(cancelBooking('2026-10-05 18:00', '2026-10-05 16:00', 80000), 24000);

    // Cancelled 30 mins before -> 30% of 50,000 = 15,000 MWK
    assert.strictEqual(cancelBooking('2026-10-05 18:00', '2026-10-05 17:30', 50000), 15000);
  });

  // 8. MULTIPURPOSE PRICING & ADD-ONS RESTRICTION
  test('Multipurpose: Correct rate card and Padel add-ons strictly ignored', () => {
    // 2026-10-07 is Wednesday (Weekday). 16:30 to 18:00 (1.5h):
    // 0.5h Day @ 35,000 MWK/h (17,500 MWK) + 1.0h Evening @ 60,000 MWK/h (60,000 MWK) = 77,500 MWK
    const price = calculateBookingPrice({
      courtId: 'court-mp-1',
      date: '2026-10-07',
      startTime: '16:30',
      durationHours: 1.5,
      racketRentals: 4, // Must be ignored on multipurpose
      wilsonBallCans: 2 // Must be ignored on multipurpose
    });

    assert.strictEqual(price.courtGrossAmount, 77500);
    assert.strictEqual(price.addOnsGrossAmount, 0); // No padel add-ons
    assert.strictEqual(price.totalNetAmount, 77500);
    assert.strictEqual(price.courtType, 'MULTIPURPOSE');
  });

  // 9. RECURRING HOLD CONFLICT DETECTION
  test('Availability: Recurring weekly holds block availability', () => {
    // 2026-10-06 is Tuesday. hold-01 is Tuesday 18:00 - 20:00 on court-1
    const checkConflict = isSlotAvailable('court-1', '2026-10-06', '18:30', 1.0);
    assert.strictEqual(checkConflict.available, false);
    assert.strictEqual(checkConflict.conflictingBooking.status, 'RECURRING_HOLD');

    // Tuesday outside hold hours is free
    const checkFree = isSlotAvailable('court-1', '2026-10-06', '14:00', 1.0);
    assert.strictEqual(checkFree.available, true);
  });

  // 10. CONTACT / HOTLINE CONFIG
  test('Contact Config: Hotline phone and WhatsApp match seed defaults', () => {
    const { getSetting } = require('../src/database');
    assert.strictEqual(getSetting('hotline_phone'), '+265981150000');
    assert.strictEqual(getSetting('whatsapp_number'), '+265981150000');
    assert.strictEqual(getSetting('whatsapp_prefill_message'), 'Hi Tiger Sports, I want to book a court.');
  });

  console.log(`\nResults: ${passed} passed, ${failed} failed.`);
  if (failed > 0) {
    process.exit(1);
  }
}

runTests();
