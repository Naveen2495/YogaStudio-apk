PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS packages (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  type TEXT NOT NULL,
  duration TEXT NOT NULL,
  price REAL NOT NULL,
  discounted_price REAL,
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS members (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  gender TEXT NOT NULL,
  age INTEGER NOT NULL,
  mobile TEXT NOT NULL,
  plan TEXT NOT NULL,
  start_date TEXT NOT NULL,
  expires TEXT,
  status TEXT NOT NULL DEFAULT 'Active',
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS attendance_logs (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  class TEXT NOT NULL DEFAULT 'General',
  type TEXT NOT NULL DEFAULT 'Entry',
  time TEXT NOT NULL,
  date TEXT NOT NULL DEFAULT (date('now')),
  method TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'Present',
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS settings (
  key TEXT PRIMARY KEY,
  value TEXT NOT NULL,
  updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_logs_date ON attendance_logs(date);
