PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS cities (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    city_name TEXT NOT NULL UNIQUE COLLATE NOCASE
);

CREATE TABLE IF NOT EXISTS patients (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    first_name TEXT NOT NULL CHECK (length(trim(first_name)) BETWEEN 1 AND 80),
    last_name TEXT NOT NULL CHECK (length(trim(last_name)) BETWEEN 1 AND 80),
    birth_date TEXT,
    gender TEXT,
    jmbg TEXT UNIQUE CHECK (jmbg IS NULL OR (length(jmbg) = 13 AND jmbg NOT GLOB '*[^0-9]*')),
    parent_name TEXT CHECK (parent_name IS NULL OR length(parent_name) <= 120),
    address TEXT CHECK (address IS NULL OR length(address) <= 160),
    city TEXT CHECK (city IS NULL OR length(city) <= 80),
    phone TEXT CHECK (phone IS NULL OR length(phone) <= 40),
    mobile TEXT CHECK (mobile IS NULL OR length(mobile) <= 40),
    email TEXT CHECK (email IS NULL OR (length(email) <= 120 AND email LIKE '%_@_%._%')),
    created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (city) REFERENCES cities(city_name)
        ON UPDATE CASCADE
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_patients_last_name ON patients(last_name);
CREATE INDEX IF NOT EXISTS idx_patients_first_name ON patients(first_name);
CREATE INDEX IF NOT EXISTS idx_patients_birth_date ON patients(birth_date);
CREATE INDEX IF NOT EXISTS idx_patients_city ON patients(city);
CREATE INDEX IF NOT EXISTS idx_patients_phone ON patients(phone);

INSERT OR IGNORE INTO cities(city_name) VALUES
    ('Beograd'),
    ('Novi Sad'),
    ('Niš'),
    ('Kragujevac'),
    ('Subotica'),
    ('Zrenjanin'),
    ('Pančevo'),
    ('Čačak'),
    ('Kraljevo'),
    ('Novi Pazar');
