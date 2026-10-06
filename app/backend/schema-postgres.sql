-- ==============================================================================
-- TIGER SPORTS PADEL BOOKING SYSTEM — PRODUCTION POSTGRESQL SCHEMA
-- Compatible with PostgreSQL 13+ (Supabase, AWS RDS, GCP Cloud SQL, Neon, etc.)
-- ==============================================================================

-- Enable UUID extension if needed
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ------------------------------------------------------------------------------
-- 1. COURTS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS courts (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('COVERED', 'OPEN')),
    subtitle VARCHAR(150),
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------------------------
-- 2. CUSTOMERS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customers (
    id VARCHAR(64) PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NOT NULL UNIQUE,
    email VARCHAR(150),
    password_hash VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_customers_phone ON customers(phone);

-- ------------------------------------------------------------------------------
-- 3. MEMBERSHIP PRODUCTS (TIERS)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS membership_products (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    discount_percent INT NOT NULL DEFAULT 0,
    free_rackets BOOLEAN NOT NULL DEFAULT FALSE,
    free_balls BOOLEAN NOT NULL DEFAULT FALSE,
    included_sessions_per_month INT NOT NULL DEFAULT 0,
    early_booking_days INT NOT NULL DEFAULT 3,
    member_only_events BOOLEAN NOT NULL DEFAULT FALSE,
    monthly_price_mwk BIGINT NOT NULL DEFAULT 0,
    annual_price_mwk BIGINT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------------------------
-- 4. CUSTOMER MEMBERSHIPS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customer_memberships (
    id VARCHAR(64) PRIMARY KEY,
    customer_id VARCHAR(64) NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    product_id VARCHAR(32) NOT NULL REFERENCES membership_products(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED')),
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    free_sessions_remaining INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_customer_memberships_cust_status ON customer_memberships(customer_id, status);

-- ------------------------------------------------------------------------------
-- 5. RATE RULES
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS rate_rules (
    id SERIAL PRIMARY KEY,
    court_type VARCHAR(20) NOT NULL CHECK (court_type IN ('COVERED', 'OPEN')),
    day_type VARCHAR(20) NOT NULL CHECK (day_type IN ('WEEKDAY', 'WEEKEND', 'SUNDAY_FAMILY')),
    time_slot VARCHAR(20) NOT NULL CHECK (time_slot IN ('DAY', 'EVENING')),
    rate_per_hour_mwk BIGINT NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(court_type, day_type, time_slot)
);

-- ------------------------------------------------------------------------------
-- 6. PACKAGE PRODUCTS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS package_products (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    sessions INT NOT NULL,
    price_mwk BIGINT NOT NULL,
    discount_badge VARCHAR(50),
    validity_days INT NOT NULL DEFAULT 90,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------------------------
-- 7. CUSTOMER PACKAGES
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customer_packages (
    id VARCHAR(64) PRIMARY KEY,
    customer_id VARCHAR(64) REFERENCES customers(id) ON DELETE SET NULL,
    customer_phone VARCHAR(30) NOT NULL,
    customer_name VARCHAR(150) NOT NULL,
    product_id VARCHAR(32) NOT NULL REFERENCES package_products(id),
    sessions_total NUMERIC(5,2) NOT NULL,
    sessions_used NUMERIC(5,2) NOT NULL DEFAULT 0,
    sessions_remaining NUMERIC(5,2) NOT NULL,
    purchased_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXHAUSTED', 'EXPIRED'))
);

CREATE INDEX IF NOT EXISTS idx_customer_packages_cust_status ON customer_packages(customer_id, status);
CREATE INDEX IF NOT EXISTS idx_customer_packages_phone ON customer_packages(customer_phone);

-- ------------------------------------------------------------------------------
-- 8. BOOKINGS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bookings (
    id VARCHAR(64) PRIMARY KEY,
    court_id VARCHAR(32) NOT NULL REFERENCES courts(id),
    customer_id VARCHAR(64) REFERENCES customers(id) ON DELETE SET NULL,
    customer_name VARCHAR(150) NOT NULL,
    customer_phone VARCHAR(30) NOT NULL,
    customer_email VARCHAR(150),
    date DATE NOT NULL,
    start_time VARCHAR(10) NOT NULL, -- HH:mm (00:00 to 23:30)
    end_time VARCHAR(10) NOT NULL,   -- HH:mm
    duration_hours NUMERIC(4,2) NOT NULL CHECK (duration_hours >= 1.0 AND duration_hours <= 10.0),
    court_gross_amount BIGINT NOT NULL DEFAULT 0,
    membership_discount_amount BIGINT NOT NULL DEFAULT 0,
    add_ons_gross_amount BIGINT NOT NULL DEFAULT 0,
    add_ons_waiver_amount BIGINT NOT NULL DEFAULT 0,
    total_net_amount BIGINT NOT NULL DEFAULT 0,
    racket_rentals INT NOT NULL DEFAULT 0,
    wilson_ball_cans INT NOT NULL DEFAULT 0,
    payment_method VARCHAR(30) NOT NULL CHECK (payment_method IN ('ONLINE', 'VENUE', 'PACKAGE')),
    payment_carrier VARCHAR(30), -- 'AIRTEL', 'MPAMBA'
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_VERIFICATION' CHECK (status IN ('PENDING_VERIFICATION', 'PENDING_VENUE_PAYMENT', 'PAID', 'REJECTED', 'CANCELLED', 'EXPIRED')),
    proof_file_url TEXT,
    package_id_used VARCHAR(64) REFERENCES customer_packages(id),
    package_sessions_deducted NUMERIC(4,2) NOT NULL DEFAULT 0,
    membership_tier_applied VARCHAR(50),
    created_by VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER' CHECK (created_by IN ('CUSTOMER', 'STAFF')),
    rejection_reason TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_bookings_lookup ON bookings(court_id, date, start_time);
CREATE INDEX IF NOT EXISTS idx_bookings_date ON bookings(date);
CREATE INDEX IF NOT EXISTS idx_bookings_customer_phone ON bookings(customer_phone);
CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status);

-- ------------------------------------------------------------------------------
-- 9. STAFF USERS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS staff_users (
    id VARCHAR(64) PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'STAFF' CHECK (role IN ('OWNER', 'STAFF')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------------------------
-- 10. CLUB EVENTS & REGISTRATIONS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS club_events (
    id VARCHAR(32) PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    date DATE NOT NULL,
    time VARCHAR(50) NOT NULL,
    court_id VARCHAR(32) REFERENCES courts(id),
    description TEXT,
    is_members_only BOOLEAN NOT NULL DEFAULT FALSE,
    price_mwk BIGINT NOT NULL DEFAULT 0,
    max_participants INT NOT NULL DEFAULT 16,
    current_participants INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS event_registrations (
    id VARCHAR(64) PRIMARY KEY,
    event_id VARCHAR(32) NOT NULL REFERENCES club_events(id) ON DELETE CASCADE,
    customer_id VARCHAR(64) REFERENCES customers(id) ON DELETE SET NULL,
    customer_name VARCHAR(150) NOT NULL,
    customer_phone VARCHAR(30) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(event_id, customer_phone)
);

-- ------------------------------------------------------------------------------
-- 11. PAYMENT VERIFICATION LOGS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payment_verification_logs (
    id VARCHAR(64) PRIMARY KEY,
    booking_id VARCHAR(64) NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    staff_user_id VARCHAR(64) REFERENCES staff_users(id),
    staff_username VARCHAR(80) NOT NULL,
    action VARCHAR(20) NOT NULL CHECK (action IN ('APPROVED', 'REJECTED', 'MARKED_PAID', 'CANCELLED')),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------------------------
-- 12. SYSTEM SETTINGS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS system_settings (
    key VARCHAR(80) PRIMARY KEY,
    value VARCHAR(255) NOT NULL,
    description TEXT,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- SEED DATA
-- ==============================================================================

-- Courts (2 Covered, 1 Open)
INSERT INTO courts (id, name, type, subtitle, description, is_active, display_order)
VALUES 
('court-1', 'Court 1 - Covered Pro', 'COVERED', 'Championship Panoramic • Membrane Canopy', 'Tournament-grade covered court with Mondo Supercourt XN turf and LED competition floodlights.', TRUE, 1),
('court-2', 'Court 2 - Covered Standard', 'COVERED', 'All-Weather Glass • Covered Canopy', 'Full weather protection, crystal glass rebounds, and glare-free illumination.', TRUE, 2),
('court-3', 'Court 3 - Open Sky', 'OPEN', 'Open-Air Panorama • Outdoor Court', 'Authentic open-air padel under natural daylight and evening floodlighting.', TRUE, 3)
ON CONFLICT (id) DO NOTHING;

-- Official Rate Rules (MWK per hour)
INSERT INTO rate_rules (court_type, day_type, time_slot, rate_per_hour_mwk)
VALUES 
-- COVERED COURTS (1 & 2)
('COVERED', 'WEEKDAY', 'DAY', 50000),
('COVERED', 'WEEKDAY', 'EVENING', 80000),
('COVERED', 'WEEKEND', 'DAY', 70000),
('COVERED', 'WEEKEND', 'EVENING', 80000),
('COVERED', 'SUNDAY_FAMILY', 'DAY', 40000),
('COVERED', 'SUNDAY_FAMILY', 'EVENING', 50000),
-- OPEN COURT (3)
('OPEN', 'WEEKDAY', 'DAY', 40000),
('OPEN', 'WEEKDAY', 'EVENING', 80000),
('OPEN', 'WEEKEND', 'DAY', 60000),
('OPEN', 'WEEKEND', 'EVENING', 80000),
('OPEN', 'SUNDAY_FAMILY', 'DAY', 30000),
('OPEN', 'SUNDAY_FAMILY', 'EVENING', 40000)
ON CONFLICT (court_type, day_type, time_slot) DO UPDATE SET rate_per_hour_mwk = EXCLUDED.rate_per_hour_mwk;

-- Membership Tiers (4 Levels)
INSERT INTO membership_products (id, name, discount_percent, free_rackets, free_balls, included_sessions_per_month, early_booking_days, member_only_events, monthly_price_mwk, annual_price_mwk, display_order)
VALUES
('guest', 'Guest Player', 0, FALSE, FALSE, 0, 3, FALSE, 0, 0, 1),
('play', 'Play Member', 10, FALSE, FALSE, 0, 7, FALSE, 35000, 350000, 2),
('club', 'Club Member', 15, TRUE, FALSE, 1, 10, TRUE, 75000, 750000, 3),
('elite_pro', 'Elite Pro Member', 20, TRUE, TRUE, 2, 14, TRUE, 140000, 1400000, 4)
ON CONFLICT (id) DO NOTHING;

-- Packages (4 Products with 90-day validity)
INSERT INTO package_products (id, name, description, sessions, price_mwk, discount_badge, validity_days, display_order)
VALUES
('starter-5', 'Starter 5-Pack', '5 hours valid for 90 days across Covered & Open courts.', 5, 190000, 'Save 10%', 90, 1),
('club-10', 'Club 10-Pack', '10 hours for regular doubles players and teams.', 10, 360000, 'Save 15%', 90, 2),
('pro-20', 'Pro 20-Pack', '20 hours for avid players and frequent weekly matches.', 20, 680000, 'Save 20%', 90, 3),
('vip-30', 'VIP 30-Pack', '30 hours with priority perks and event waiver.', 30, 950000, 'Save 25%', 90, 4)
ON CONFLICT (id) DO NOTHING;

-- System Settings
INSERT INTO system_settings (key, value, description)
VALUES
('pending_timeout_minutes', '30', 'Timeout in minutes before an unverified mobile money booking expires and frees the slot'),
('racket_rental_price_mwk', '5000', 'Price per racket rental per booking'),
('wilson_ball_can_price_mwk', '50000', 'Price per can of Wilson Pro Padel balls per booking'),
('evening_split_hour', '17', 'Hour at which evening rates commence (17:00)')
ON CONFLICT (key) DO NOTHING;

-- Default Staff User (username: admin, password: tigeradmin2026!)
INSERT INTO staff_users (id, username, full_name, email, password_hash, role)
VALUES
('staff-01', 'admin', 'Tiger Sports Manager', 'admin@tigersports.mw', '$2a$10$w3qE.XG8bC/kI5y5fXg3ceE3g7yT6j0e2.XfJ8JkC5mNqOqW/kZGe', 'OWNER')
ON CONFLICT (id) DO NOTHING;
