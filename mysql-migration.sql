-- ============================================================================
-- Complete MySQL Schema for Samyuktha Yoga Studio
-- Tailored perfectly for your MilesWeb / phpMyAdmin Database
-- ============================================================================

-- Create database if it doesn't exist (Optional, depending on MilesWeb privileges)
-- CREATE DATABASE IF NOT EXISTS samyuktha_yoga;
-- USE samyuktha_yoga;

-- 1. Leads & Trial Bookings Table
CREATE TABLE IF NOT EXISTS leads (
    id BIGINT PRIMARY KEY,
    name TEXT,
    first_name TEXT,
    last_name TEXT,
    full_name TEXT,
    mobile VARCHAR(50) NOT NULL,
    phone VARCHAR(50),
    gender VARCHAR(50),
    age VARCHAR(50),
    body_weight VARCHAR(50),
    health_conditions TEXT,
    health_condition_0 TEXT,
    health_condition_1 TEXT,
    trial_time VARCHAR(100),
    preferred_slot VARCHAR(100),
    time_slot VARCHAR(100),
    yoga_experience TEXT,
    trial_date VARCHAR(100),
    has_yoga_mat VARCHAR(50),
    booking_id VARCHAR(100),
    pass_number VARCHAR(100),
    status VARCHAR(50) DEFAULT 'New',
    priority INT DEFAULT 0,
    notes JSON,
    data JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Members Table
CREATE TABLE IF NOT EXISTS members (
    id BIGINT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    mobile VARCHAR(50),
    phone VARCHAR(50),
    gender VARCHAR(50),
    age VARCHAR(50),
    plan VARCHAR(255),
    start_date VARCHAR(100),
    expires VARCHAR(100),
    status VARCHAR(50) DEFAULT 'Active',
    body_weight VARCHAR(50),
    health_conditions TEXT,
    yoga_experience TEXT,
    preferred_slot VARCHAR(100),
    custom_message TEXT,
    photo TEXT,
    data JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Attendance Table
CREATE TABLE IF NOT EXISTS attendance (
    id BIGINT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    date VARCHAR(100),
    time VARCHAR(100),
    type VARCHAR(50) DEFAULT 'Member',
    class_type VARCHAR(255),
    method VARCHAR(50) DEFAULT 'Manual',
    status VARCHAR(50) DEFAULT 'Present',
    photo TEXT,
    data JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Packages Table
CREATE TABLE IF NOT EXISTS packages (
    id BIGINT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    price DECIMAL(10, 2),
    duration VARCHAR(100),
    classes VARCHAR(100),
    status VARCHAR(50) DEFAULT 'Active',
    features TEXT,
    description TEXT,
    data JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. Studio Settings Table
CREATE TABLE IF NOT EXISTS settings (
    id VARCHAR(100) PRIMARY KEY DEFAULT 'studio_settings',
    center_name VARCHAR(255),
    email VARCHAR(255),
    phone VARCHAR(50),
    address TEXT,
    timings VARCHAR(255),
    website VARCHAR(255),
    data JSON,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. Classes Table
CREATE TABLE IF NOT EXISTS classes (
    id BIGINT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    instructor VARCHAR(255),
    time VARCHAR(100),
    duration VARCHAR(100),
    capacity INT,
    days VARCHAR(255),
    data JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. Class Schedules Table
CREATE TABLE IF NOT EXISTS class_schedules (
    id BIGINT PRIMARY KEY,
    class_id BIGINT,
    date VARCHAR(100),
    time VARCHAR(100),
    instructor VARCHAR(255),
    data JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. App Store (Unified Key-Value Document Store)
CREATE TABLE IF NOT EXISTS app_store (
    `key` VARCHAR(255) PRIMARY KEY,
    data JSON NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
