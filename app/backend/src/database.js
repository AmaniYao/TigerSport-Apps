const fs = require('fs');
const path = require('path');
const { DatabaseSync } = require('node:sqlite');
const bcrypt = require('bcryptjs');

const DATA_DIR = path.join(__dirname, '..', 'data');
if (!fs.existsSync(DATA_DIR)) {
  fs.mkdirSync(DATA_DIR, { recursive: true });
}

const DB_PATH = process.env.SQLITE_DB_PATH || path.join(DATA_DIR, 'tiger_sport.db');
const db = new DatabaseSync(DB_PATH);

// Enable foreign keys and WAL mode for high concurrency
db.exec('PRAGMA foreign_keys = ON;');
db.exec('PRAGMA journal_mode = WAL;');

function initSchema() {
  // Check if courts table exists and needs facility column or type expansion
  try {
    const tableInfo = db.prepare("PRAGMA table_info(courts)").all();
    const hasFacility = tableInfo.some(col => col.name === 'facility');
    if (!hasFacility && tableInfo.length > 0) {
      db.exec(`
        PRAGMA foreign_keys = OFF;
        CREATE TABLE courts_new (
          id TEXT PRIMARY KEY,
          name TEXT NOT NULL,
          facility TEXT NOT NULL DEFAULT 'PADEL' CHECK (facility IN ('PADEL', 'MULTIPURPOSE')),
          type TEXT NOT NULL CHECK (type IN ('COVERED', 'OPEN', 'MULTIPURPOSE')),
          subtitle TEXT,
          description TEXT,
          is_active INTEGER NOT NULL DEFAULT 1,
          display_order INTEGER NOT NULL DEFAULT 1,
          created_at TEXT DEFAULT CURRENT_TIMESTAMP
        );
        INSERT INTO courts_new (id, name, facility, type, subtitle, description, is_active, display_order, created_at)
        SELECT id, name, 'PADEL', type, subtitle, description, is_active, display_order, created_at FROM courts;
        DROP TABLE courts;
        ALTER TABLE courts_new RENAME TO courts;
        PRAGMA foreign_keys = ON;
      `);
    }
  } catch (err) {
    console.error('Courts migration check error:', err);
  }

  // Check if rate_rules allows MULTIPURPOSE
  try {
    const rateCheck = db.prepare("SELECT sql FROM sqlite_master WHERE type='table' AND name='rate_rules'").get();
    if (rateCheck && !rateCheck.sql.includes('MULTIPURPOSE')) {
      db.exec(`
        PRAGMA foreign_keys = OFF;
        CREATE TABLE rate_rules_new (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          court_type TEXT NOT NULL CHECK (court_type IN ('COVERED', 'OPEN', 'MULTIPURPOSE')),
          day_type TEXT NOT NULL CHECK (day_type IN ('WEEKDAY', 'WEEKEND', 'SUNDAY_FAMILY')),
          time_slot TEXT NOT NULL CHECK (time_slot IN ('DAY', 'EVENING')),
          rate_per_hour_mwk INTEGER NOT NULL,
          updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
          UNIQUE(court_type, day_type, time_slot)
        );
        INSERT OR IGNORE INTO rate_rules_new (court_type, day_type, time_slot, rate_per_hour_mwk, updated_at)
        SELECT court_type, day_type, time_slot, rate_per_hour_mwk, updated_at FROM rate_rules;
        DROP TABLE rate_rules;
        ALTER TABLE rate_rules_new RENAME TO rate_rules;
        PRAGMA foreign_keys = ON;
      `);
    }
  } catch (err) {
    console.error('Rate rules migration check error:', err);
  }

  db.exec(`
    CREATE TABLE IF NOT EXISTS courts (
      id TEXT PRIMARY KEY,
      name TEXT NOT NULL,
      facility TEXT NOT NULL DEFAULT 'PADEL' CHECK (facility IN ('PADEL', 'MULTIPURPOSE')),
      type TEXT NOT NULL CHECK (type IN ('COVERED', 'OPEN', 'MULTIPURPOSE')),
      subtitle TEXT,
      description TEXT,
      is_active INTEGER NOT NULL DEFAULT 1,
      display_order INTEGER NOT NULL DEFAULT 1,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS customers (
      id TEXT PRIMARY KEY,
      full_name TEXT NOT NULL,
      phone TEXT NOT NULL UNIQUE,
      email TEXT,
      password_hash TEXT,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP,
      updated_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE INDEX IF NOT EXISTS idx_customers_phone ON customers(phone);

    CREATE TABLE IF NOT EXISTS membership_products (
      id TEXT PRIMARY KEY,
      name TEXT NOT NULL,
      discount_percent INTEGER NOT NULL DEFAULT 0,
      free_rackets INTEGER NOT NULL DEFAULT 0,
      free_balls INTEGER NOT NULL DEFAULT 0,
      included_sessions_per_month INTEGER NOT NULL DEFAULT 0,
      early_booking_days INTEGER NOT NULL DEFAULT 3,
      member_only_events INTEGER NOT NULL DEFAULT 0,
      monthly_price_mwk INTEGER NOT NULL DEFAULT 0,
      annual_price_mwk INTEGER NOT NULL DEFAULT 0,
      is_active INTEGER NOT NULL DEFAULT 1,
      display_order INTEGER NOT NULL DEFAULT 1,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS customer_memberships (
      id TEXT PRIMARY KEY,
      customer_id TEXT NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
      product_id TEXT NOT NULL REFERENCES membership_products(id),
      status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED')),
      starts_at TEXT NOT NULL,
      expires_at TEXT NOT NULL,
      free_sessions_remaining INTEGER NOT NULL DEFAULT 0,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE INDEX IF NOT EXISTS idx_customer_memberships_cust_status ON customer_memberships(customer_id, status);

    CREATE TABLE IF NOT EXISTS rate_rules (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      court_type TEXT NOT NULL CHECK (court_type IN ('COVERED', 'OPEN', 'MULTIPURPOSE')),
      day_type TEXT NOT NULL CHECK (day_type IN ('WEEKDAY', 'WEEKEND', 'SUNDAY_FAMILY')),
      time_slot TEXT NOT NULL CHECK (time_slot IN ('DAY', 'EVENING')),
      rate_per_hour_mwk INTEGER NOT NULL,
      updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
      UNIQUE(court_type, day_type, time_slot)
    );

    CREATE TABLE IF NOT EXISTS package_products (
      id TEXT PRIMARY KEY,
      name TEXT NOT NULL,
      description TEXT,
      sessions INTEGER NOT NULL,
      price_mwk INTEGER NOT NULL,
      discount_badge TEXT,
      validity_days INTEGER NOT NULL DEFAULT 90,
      is_active INTEGER NOT NULL DEFAULT 1,
      display_order INTEGER NOT NULL DEFAULT 1,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS customer_packages (
      id TEXT PRIMARY KEY,
      customer_id TEXT REFERENCES customers(id) ON DELETE SET NULL,
      customer_phone TEXT NOT NULL,
      customer_name TEXT NOT NULL,
      product_id TEXT NOT NULL REFERENCES package_products(id),
      sessions_total REAL NOT NULL,
      sessions_used REAL NOT NULL DEFAULT 0.0,
      sessions_remaining REAL NOT NULL,
      purchased_at TEXT DEFAULT CURRENT_TIMESTAMP,
      expires_at TEXT NOT NULL,
      status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXHAUSTED', 'EXPIRED'))
    );

    CREATE INDEX IF NOT EXISTS idx_customer_packages_phone ON customer_packages(customer_phone);
    CREATE INDEX IF NOT EXISTS idx_customer_packages_cust_status ON customer_packages(customer_id, status);

    CREATE TABLE IF NOT EXISTS bookings (
      id TEXT PRIMARY KEY,
      court_id TEXT NOT NULL REFERENCES courts(id),
      customer_id TEXT REFERENCES customers(id) ON DELETE SET NULL,
      customer_name TEXT NOT NULL,
      customer_phone TEXT NOT NULL,
      customer_email TEXT,
      date TEXT NOT NULL,
      start_time TEXT NOT NULL,
      end_time TEXT NOT NULL,
      duration_hours REAL NOT NULL,
      court_gross_amount INTEGER NOT NULL DEFAULT 0,
      membership_discount_amount INTEGER NOT NULL DEFAULT 0,
      add_ons_gross_amount INTEGER NOT NULL DEFAULT 0,
      add_ons_waiver_amount INTEGER NOT NULL DEFAULT 0,
      total_net_amount INTEGER NOT NULL DEFAULT 0,
      racket_rentals INTEGER NOT NULL DEFAULT 0,
      wilson_ball_cans INTEGER NOT NULL DEFAULT 0,
      payment_method TEXT NOT NULL CHECK (payment_method IN ('ONLINE', 'VENUE', 'PACKAGE')),
      payment_carrier TEXT,
      status TEXT NOT NULL DEFAULT 'PENDING_VERIFICATION' CHECK (status IN ('PENDING_VERIFICATION', 'PENDING_VENUE_PAYMENT', 'PAID', 'REJECTED', 'CANCELLED', 'EXPIRED')),
      proof_file_url TEXT,
      package_id_used TEXT REFERENCES customer_packages(id),
      package_sessions_deducted REAL NOT NULL DEFAULT 0.0,
      membership_tier_applied TEXT,
      created_by TEXT NOT NULL DEFAULT 'CUSTOMER' CHECK (created_by IN ('CUSTOMER', 'STAFF')),
      rejection_reason TEXT,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP,
      updated_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE INDEX IF NOT EXISTS idx_bookings_court_date_time ON bookings(court_id, date, start_time);
    CREATE INDEX IF NOT EXISTS idx_bookings_date ON bookings(date);
    CREATE INDEX IF NOT EXISTS idx_bookings_phone ON bookings(customer_phone);
    CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status);

    -- Recurring weekly holds (Admin / Hotline recurring reservations)
    CREATE TABLE IF NOT EXISTS recurring_holds (
      id TEXT PRIMARY KEY,
      court_id TEXT NOT NULL REFERENCES courts(id),
      day_of_week INTEGER NOT NULL, -- 0=Sunday, 1=Monday, ..., 6=Saturday
      start_time TEXT NOT NULL,
      end_time TEXT NOT NULL,
      duration_hours REAL NOT NULL DEFAULT 1.0,
      title TEXT NOT NULL,
      notes TEXT,
      is_active INTEGER NOT NULL DEFAULT 1,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS staff_users (
      id TEXT PRIMARY KEY,
      username TEXT NOT NULL UNIQUE,
      full_name TEXT NOT NULL,
      email TEXT,
      password_hash TEXT NOT NULL,
      role TEXT NOT NULL DEFAULT 'STAFF' CHECK (role IN ('OWNER', 'STAFF')),
      is_active INTEGER NOT NULL DEFAULT 1,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS club_events (
      id TEXT PRIMARY KEY,
      title TEXT NOT NULL,
      date TEXT NOT NULL,
      time TEXT NOT NULL,
      court_id TEXT REFERENCES courts(id),
      facility TEXT NOT NULL DEFAULT 'PADEL',
      description TEXT,
      is_members_only INTEGER NOT NULL DEFAULT 0,
      price_mwk INTEGER NOT NULL DEFAULT 0,
      max_participants INTEGER NOT NULL DEFAULT 16,
      current_participants INTEGER NOT NULL DEFAULT 0,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS event_registrations (
      id TEXT PRIMARY KEY,
      event_id TEXT NOT NULL REFERENCES club_events(id) ON DELETE CASCADE,
      customer_id TEXT REFERENCES customers(id) ON DELETE SET NULL,
      customer_name TEXT NOT NULL,
      customer_phone TEXT NOT NULL,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP,
      UNIQUE(event_id, customer_phone)
    );

    CREATE TABLE IF NOT EXISTS payment_verification_logs (
      id TEXT PRIMARY KEY,
      booking_id TEXT NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
      staff_user_id TEXT REFERENCES staff_users(id),
      staff_username TEXT NOT NULL,
      action TEXT NOT NULL CHECK (action IN ('APPROVED', 'REJECTED', 'MARKED_PAID', 'CANCELLED')),
      notes TEXT,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS system_settings (
      key TEXT PRIMARY KEY,
      value TEXT NOT NULL,
      description TEXT,
      updated_at TEXT DEFAULT CURRENT_TIMESTAMP
    );
  `);

  seedData();
}

function seedData() {
  // Seed Courts (3 Padel, 1 Multipurpose)
  const upsertCourt = db.prepare(`
    INSERT INTO courts (id, name, facility, type, subtitle, description, is_active, display_order)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    ON CONFLICT(id) DO UPDATE SET
      name = excluded.name,
      facility = excluded.facility,
      type = excluded.type,
      subtitle = excluded.subtitle,
      description = excluded.description,
      is_active = excluded.is_active,
      display_order = excluded.display_order
  `);
  upsertCourt.run('court-1', 'Court 1 - Covered Pro', 'PADEL', 'COVERED', 'Championship Panoramic • Architectural Canopy', 'Mondo Supercourt XN turf with competition floodlights.', 1, 1);
  upsertCourt.run('court-2', 'Court 2 - Covered Standard', 'PADEL', 'COVERED', 'All-Weather Glass • Covered Canopy', 'Full weather protection and crisp tournament ball bounce.', 1, 2);
  upsertCourt.run('court-3', 'Court 3 - Open Sky', 'PADEL', 'OPEN', 'Open-Air Panorama • Outdoor Court', 'Competition outdoor glass padel under sunlight and evening floodlighting.', 1, 3);
  upsertCourt.run('court-mp-1', 'Multipurpose Court 1', 'MULTIPURPOSE', 'MULTIPURPOSE', 'Multi-Sport Arena • Professional Floodlights', 'Multi-sport hardcourt for Futsal, Basketball, Tennis, Volleyball, and Group Fitness.', 1, 4);

  // Seed Rate Rules (MWK per hour)
  const upsertRate = db.prepare(`
    INSERT INTO rate_rules (court_type, day_type, time_slot, rate_per_hour_mwk)
    VALUES (?, ?, ?, ?)
    ON CONFLICT(court_type, day_type, time_slot) DO UPDATE SET
      rate_per_hour_mwk = excluded.rate_per_hour_mwk,
      updated_at = CURRENT_TIMESTAMP
  `);
  // PADEL COVERED: Weekday 50k/80k · Weekend 70k/80k · Sunday Family 40k/50k
  upsertRate.run('COVERED', 'WEEKDAY', 'DAY', 50000);
  upsertRate.run('COVERED', 'WEEKDAY', 'EVENING', 80000);
  upsertRate.run('COVERED', 'WEEKEND', 'DAY', 70000);
  upsertRate.run('COVERED', 'WEEKEND', 'EVENING', 80000);
  upsertRate.run('COVERED', 'SUNDAY_FAMILY', 'DAY', 40000);
  upsertRate.run('COVERED', 'SUNDAY_FAMILY', 'EVENING', 50000);

  // PADEL OPEN: Weekday 40k/80k · Weekend 60k/80k · Sunday Family 30k/40k
  upsertRate.run('OPEN', 'WEEKDAY', 'DAY', 40000);
  upsertRate.run('OPEN', 'WEEKDAY', 'EVENING', 80000);
  upsertRate.run('OPEN', 'WEEKEND', 'DAY', 60000);
  upsertRate.run('OPEN', 'WEEKEND', 'EVENING', 80000);
  upsertRate.run('OPEN', 'SUNDAY_FAMILY', 'DAY', 30000);
  upsertRate.run('OPEN', 'SUNDAY_FAMILY', 'EVENING', 40000);

  // MULTIPURPOSE: Weekday 35k/60k · Weekend 50k/60k · Sunday Family 25k/35k
  upsertRate.run('MULTIPURPOSE', 'WEEKDAY', 'DAY', 35000);
  upsertRate.run('MULTIPURPOSE', 'WEEKDAY', 'EVENING', 60000);
  upsertRate.run('MULTIPURPOSE', 'WEEKEND', 'DAY', 50000);
  upsertRate.run('MULTIPURPOSE', 'WEEKEND', 'EVENING', 60000);
  upsertRate.run('MULTIPURPOSE', 'SUNDAY_FAMILY', 'DAY', 25000);
  upsertRate.run('MULTIPURPOSE', 'SUNDAY_FAMILY', 'EVENING', 35000);

  // Seed Membership Products (≥3 tiers)
  const upsertMem = db.prepare(`
    INSERT INTO membership_products (id, name, discount_percent, free_rackets, free_balls, included_sessions_per_month, early_booking_days, member_only_events, monthly_price_mwk, annual_price_mwk, display_order)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    ON CONFLICT(id) DO UPDATE SET
      name = excluded.name,
      discount_percent = excluded.discount_percent,
      free_rackets = excluded.free_rackets,
      free_balls = excluded.free_balls,
      included_sessions_per_month = excluded.included_sessions_per_month,
      early_booking_days = excluded.early_booking_days,
      member_only_events = excluded.member_only_events,
      monthly_price_mwk = excluded.monthly_price_mwk,
      annual_price_mwk = excluded.annual_price_mwk,
      display_order = excluded.display_order
  `);
  upsertMem.run('guest', 'Guest Player', 0, 0, 0, 0, 3, 0, 0, 0, 1);
  upsertMem.run('play', 'Play Member', 10, 0, 0, 0, 7, 0, 35000, 350000, 2);
  upsertMem.run('club', 'Club Member', 15, 1, 0, 1, 10, 1, 75000, 750000, 3);
  upsertMem.run('elite_pro', 'Elite Pro Member', 20, 1, 1, 2, 14, 1, 140000, 1400000, 4);

  // Seed Package Products (≥4 products)
  const upsertPkg = db.prepare(`
    INSERT INTO package_products (id, name, description, sessions, price_mwk, discount_badge, validity_days, display_order)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    ON CONFLICT(id) DO UPDATE SET
      name = excluded.name,
      description = excluded.description,
      sessions = excluded.sessions,
      price_mwk = excluded.price_mwk,
      discount_badge = excluded.discount_badge,
      validity_days = excluded.validity_days,
      display_order = excluded.display_order
  `);
  upsertPkg.run('starter-5', 'Starter 5-Pack', '5 hours valid for 90 days across all courts. 1 session = 1 hour.', 5, 190000, 'Save 10%', 90, 1);
  upsertPkg.run('club-10', 'Club 10-Pack', '10 hours for regular teams and weekly matches.', 10, 360000, 'Save 15%', 90, 2);
  upsertPkg.run('pro-20', 'Pro 20-Pack', '20 hours for avid players and frequent match play.', 20, 680000, 'Save 20%', 90, 3);
  upsertPkg.run('vip-30', 'VIP 30-Pack', '30 hours with priority booking and event perks.', 30, 950000, 'Save 25%', 90, 4);

  // Seed Default Staff User
  const staffCount = db.prepare('SELECT COUNT(*) as cnt FROM staff_users').get().cnt;
  if (staffCount === 0) {
    const hash = bcrypt.hashSync('tigeradmin2026!', 10);
    db.prepare(`
      INSERT INTO staff_users (id, username, full_name, email, password_hash, role)
      VALUES (?, ?, ?, ?, ?, ?)
    `).run('staff-01', 'admin', 'Tiger Sports Manager', 'admin@tigersports.mw', hash, 'OWNER');
  }

  // Seed Default Customer
  const custCount = db.prepare('SELECT COUNT(*) as cnt FROM customers').get().cnt;
  if (custCount === 0) {
    const custHash = bcrypt.hashSync('player123', 10);
    db.prepare(`
      INSERT INTO customers (id, full_name, phone, email, password_hash)
      VALUES (?, ?, ?, ?, ?)
    `).run('cust-01', 'Chimwemwe Phiri', '+265998765432', 'chimwemwe@gmail.com', custHash);

    db.prepare(`
      INSERT INTO customer_memberships (id, customer_id, product_id, status, starts_at, expires_at, free_sessions_remaining)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run('cm-01', 'cust-01', 'club', 'ACTIVE', '2026-09-01T00:00:00Z', '2026-12-31T23:59:59Z', 1);

    db.prepare(`
      INSERT INTO customer_packages (id, customer_id, customer_phone, customer_name, product_id, sessions_total, sessions_used, sessions_remaining, expires_at, status)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `).run('cp-01', 'cust-01', '+265998765432', 'Chimwemwe Phiri', 'club-10', 10.0, 2.5, 7.5, '2026-12-31T23:59:59Z', 'ACTIVE');
  }

  // Seed Recurring Weekly Holds (e.g. Tuesday Evening Academy on Court 1)
  const holdCount = db.prepare('SELECT COUNT(*) as cnt FROM recurring_holds').get().cnt;
  if (holdCount === 0) {
    db.prepare(`
      INSERT INTO recurring_holds (id, court_id, day_of_week, start_time, end_time, duration_hours, title, notes, is_active)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    `).run('hold-01', 'court-1', 2, '18:00', '20:00', 2.0, 'Tiger Sports Academy Training', 'Weekly recurring hold for junior and elite training', 1);
  }

  // Seed Club Events
  const eventCount = db.prepare('SELECT COUNT(*) as cnt FROM club_events').get().cnt;
  if (eventCount === 0) {
    const insertEvent = db.prepare(`
      INSERT INTO club_events (id, title, date, time, court_id, facility, description, is_members_only, price_mwk, max_participants, current_participants)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    insertEvent.run('event-1', 'Friday Night Americano Social', '2026-10-09', '18:00 – 21:00', 'court-1', 'PADEL', 'Fast-paced round-robin social tournament. Meet partners, mini-matches, music on terrace.', 0, 15000, 16, 12);
    insertEvent.run('event-2', 'Sunday Family Padel & Brunch', '2026-10-11', '09:00 – 12:00', 'court-3', 'PADEL', 'Family clinic and casual games with coach supervision.', 0, 10000, 12, 8);
    insertEvent.run('event-3', 'Tiger Sports Club Members Cup', '2026-10-17', '14:00 – 20:00', 'court-1', 'PADEL', 'Exclusive tournament for Club & Elite Pro members. Trophies & prizes.', 1, 0, 24, 18);
    insertEvent.run('event-4', 'Futsal 5v5 Community Cup', '2026-10-18', '15:00 – 19:00', 'court-mp-1', 'MULTIPURPOSE', 'Open community futsal tournament on the floodlit multipurpose arena.', 0, 20000, 10, 6);
  }

  // Seed System Settings (Hotline, WhatsApp, Rules)
  const settings = [
    ['hotline_phone', '+265981150000', 'Tiger Sports hotline phone for direct phone calls'],
    ['whatsapp_number', '+265981150000', 'Tiger Sports WhatsApp contact number'],
    ['whatsapp_prefill_message', 'Hi Tiger Sports, I want to book a court.', 'Default prefill text when customer opens WhatsApp'],
    ['pending_timeout_minutes', '30', 'Timeout in minutes before an unverified mobile money booking expires and releases slot'],
    ['racket_rental_price_mwk', '5000', 'Price per racket rental per booking (Padel only)'],
    ['wilson_ball_can_price_mwk', '50000', 'Price per can of Wilson Pro Padel balls per booking (Padel only)'],
    ['evening_split_hour', '17', 'Hour at which evening floodlit rates begin (17:00)']
  ];
  const insertSetting = db.prepare(`
    INSERT INTO system_settings (key, value, description)
    VALUES (?, ?, ?)
    ON CONFLICT(key) DO UPDATE SET
      value = excluded.value,
      description = excluded.description
  `);
  for (const [k, v, d] of settings) {
    insertSetting.run(k, v, d);
  }
}

initSchema();

module.exports = {
  db,
  getSetting(key, defaultValue = null) {
    const row = db.prepare('SELECT value FROM system_settings WHERE key = ?').get(key);
    return row ? row.value : defaultValue;
  },
  setSetting(key, value) {
    db.prepare('INSERT INTO system_settings (key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = ?, updated_at = CURRENT_TIMESTAMP')
      .run(key, value, value);
  }
};
