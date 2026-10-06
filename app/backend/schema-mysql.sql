-- ==============================================================================
-- TIGER SPORTS PADEL BOOKING SYSTEM — PRODUCTION MYSQL SCHEMA
-- Compatible with MySQL 8.0+ / MariaDB 10.5+
-- ==============================================================================

CREATE TABLE IF NOT EXISTS courts (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type ENUM('COVERED', 'OPEN') NOT NULL,
    subtitle VARCHAR(150),
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customers (
    id VARCHAR(64) PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NOT NULL UNIQUE,
    email VARCHAR(150),
    password_hash VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_customers_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer_memberships (
    id VARCHAR(64) PRIMARY KEY,
    customer_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(32) NOT NULL,
    status ENUM('ACTIVE', 'EXPIRED', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    starts_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    free_sessions_remaining INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_cust_status (customer_id, status),
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES membership_products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS rate_rules (
    id INT AUTO_INCREMENT PRIMARY KEY,
    court_type ENUM('COVERED', 'OPEN') NOT NULL,
    day_type ENUM('WEEKDAY', 'WEEKEND', 'SUNDAY_FAMILY') NOT NULL,
    time_slot ENUM('DAY', 'EVENING') NOT NULL,
    rate_per_hour_mwk BIGINT NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_rate (court_type, day_type, time_slot)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer_packages (
    id VARCHAR(64) PRIMARY KEY,
    customer_id VARCHAR(64),
    customer_phone VARCHAR(30) NOT NULL,
    customer_name VARCHAR(150) NOT NULL,
    product_id VARCHAR(32) NOT NULL,
    sessions_total DECIMAL(5,2) NOT NULL,
    sessions_used DECIMAL(5,2) NOT NULL DEFAULT 0,
    sessions_remaining DECIMAL(5,2) NOT NULL,
    purchased_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    status ENUM('ACTIVE', 'EXHAUSTED', 'EXPIRED') NOT NULL DEFAULT 'ACTIVE',
    INDEX idx_pkg_phone (customer_phone),
    INDEX idx_pkg_cust_status (customer_id, status),
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL,
    FOREIGN KEY (product_id) REFERENCES package_products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bookings (
    id VARCHAR(64) PRIMARY KEY,
    court_id VARCHAR(32) NOT NULL,
    customer_id VARCHAR(64),
    customer_name VARCHAR(150) NOT NULL,
    customer_phone VARCHAR(30) NOT NULL,
    customer_email VARCHAR(150),
    date DATE NOT NULL,
    start_time VARCHAR(10) NOT NULL,
    end_time VARCHAR(10) NOT NULL,
    duration_hours DECIMAL(4,2) NOT NULL,
    court_gross_amount BIGINT NOT NULL DEFAULT 0,
    membership_discount_amount BIGINT NOT NULL DEFAULT 0,
    add_ons_gross_amount BIGINT NOT NULL DEFAULT 0,
    add_ons_waiver_amount BIGINT NOT NULL DEFAULT 0,
    total_net_amount BIGINT NOT NULL DEFAULT 0,
    racket_rentals INT NOT NULL DEFAULT 0,
    wilson_ball_cans INT NOT NULL DEFAULT 0,
    payment_method ENUM('ONLINE', 'VENUE', 'PACKAGE') NOT NULL,
    payment_carrier VARCHAR(30),
    status ENUM('PENDING_VERIFICATION', 'PENDING_VENUE_PAYMENT', 'PAID', 'REJECTED', 'CANCELLED', 'EXPIRED') NOT NULL DEFAULT 'PENDING_VERIFICATION',
    proof_file_url TEXT,
    package_id_used VARCHAR(64),
    package_sessions_deducted DECIMAL(4,2) NOT NULL DEFAULT 0,
    membership_tier_applied VARCHAR(50),
    created_by ENUM('CUSTOMER', 'STAFF') NOT NULL DEFAULT 'CUSTOMER',
    rejection_reason TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_booking_slot (court_id, date, start_time),
    INDEX idx_booking_phone (customer_phone),
    INDEX idx_booking_status (status),
    FOREIGN KEY (court_id) REFERENCES courts(id),
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL,
    FOREIGN KEY (package_id_used) REFERENCES customer_packages(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS staff_users (
    id VARCHAR(64) PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('OWNER', 'STAFF') NOT NULL DEFAULT 'STAFF',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS club_events (
    id VARCHAR(32) PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    date DATE NOT NULL,
    time VARCHAR(50) NOT NULL,
    court_id VARCHAR(32),
    description TEXT,
    is_members_only BOOLEAN NOT NULL DEFAULT FALSE,
    price_mwk BIGINT NOT NULL DEFAULT 0,
    max_participants INT NOT NULL DEFAULT 16,
    current_participants INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (court_id) REFERENCES courts(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS system_settings (
    `key` VARCHAR(80) PRIMARY KEY,
    `value` VARCHAR(255) NOT NULL,
    description TEXT,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
