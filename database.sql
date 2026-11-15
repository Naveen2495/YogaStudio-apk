-- ============================================================
--  Samyuktha Yoga Studio — Supabase Database Schema
--  Run this entire file in: Supabase Dashboard → SQL Editor
-- ============================================================

-- ── Extensions ─────────────────────────────────────────────
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";


-- ════════════════════════════════════════════════════════════
--  1. APP USERS  (login credentials + roles)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.app_users (
  id           TEXT PRIMARY KEY DEFAULT gen_random_uuid()::TEXT,
  email        TEXT NOT NULL UNIQUE,
  password     TEXT NOT NULL,             -- store hashed in production
  role         TEXT NOT NULL DEFAULT 'staff' CHECK (role IN ('admin','manager','staff')),
  name         TEXT NOT NULL,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.app_users IS 'Studio staff login accounts and roles';


-- ════════════════════════════════════════════════════════════
--  2. SETTINGS  (studio-wide configuration)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.settings (
  id              TEXT PRIMARY KEY DEFAULT 'default',
  center_name     TEXT NOT NULL DEFAULT 'Samyuktha Yoga',
  email           TEXT,
  phone           TEXT,
  website         TEXT,
  address         TEXT,
  logo            TEXT,                   -- base64 or URL
  currency        TEXT NOT NULL DEFAULT 'INR',
  instagram_url   TEXT,
  facebook_url    TEXT,
  trial_fee       TEXT,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.settings IS 'Single-row studio configuration';

-- Seed default settings row
INSERT INTO public.settings (id, center_name, email, phone, currency)
VALUES ('default', 'Samyuktha Yoga', 'contact@samyukthayoga.com', '+91 98765 43210', 'INR')
ON CONFLICT (id) DO NOTHING;


-- ════════════════════════════════════════════════════════════
--  3. PACKAGES  (membership plans)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.packages (
  id               BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
  name             TEXT    NOT NULL,
  type             TEXT    NOT NULL,       -- 'Monthly Package', 'Annual Package', etc.
  duration         TEXT    NOT NULL,       -- '1 Month', '1 Year', '10 Sessions'
  price            TEXT    NOT NULL,       -- stored as text to preserve formatting (e.g. "3500")
  discounted_price TEXT,
  description      TEXT,
  is_active        BOOLEAN NOT NULL DEFAULT TRUE,
  created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.packages IS 'Studio membership plan offerings';


-- ════════════════════════════════════════════════════════════
--  4. MEMBERS  (enrolled students)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.members (
  id                BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
  name              TEXT    NOT NULL,
  mobile            TEXT    NOT NULL,
  gender            TEXT    CHECK (gender IN ('Male','Female','Other','Prefer not to say')),
  age               TEXT,
  plan              TEXT,                   -- name of the package
  status            TEXT    NOT NULL DEFAULT 'Active'
                            CHECK (status IN ('Active','Inactive','Paused','Expired')),
  start_date        DATE,
  expires           DATE,
  join_date         DATE    NOT NULL DEFAULT CURRENT_DATE,
  body_weight       TEXT,
  health_conditions TEXT,
  yoga_experience   TEXT,
  preferred_slot    TEXT,
  custom_message    TEXT,
  photo             TEXT,                   -- base64 or URL
  health_issues     TEXT,
  created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.members IS 'All studio member profiles';

CREATE INDEX IF NOT EXISTS idx_members_status  ON public.members(status);
CREATE INDEX IF NOT EXISTS idx_members_mobile  ON public.members(mobile);
CREATE INDEX IF NOT EXISTS idx_members_expires ON public.members(expires);


-- ════════════════════════════════════════════════════════════
--  5. ATTENDANCE  (daily check-in logs)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.attendance (
  id           BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
  member_id    BIGINT REFERENCES public.members(id) ON DELETE SET NULL,
  name         TEXT    NOT NULL,           -- denormalised for quick display
  class_type   TEXT,                       -- yoga class name
  type         TEXT    NOT NULL DEFAULT 'Member'
                       CHECK (type IN ('Member','Guest','Trial')),
  method       TEXT    NOT NULL DEFAULT 'Manual'
                       CHECK (method IN ('Manual','QR','App')),
  status       TEXT    NOT NULL DEFAULT 'Present'
                       CHECK (status IN ('Present','Absent','Late')),
  date         DATE    NOT NULL DEFAULT CURRENT_DATE,
  time         TEXT,                       -- "HH:MM" string
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.attendance IS 'Daily attendance / check-in records';

CREATE INDEX IF NOT EXISTS idx_attendance_date      ON public.attendance(date);
CREATE INDEX IF NOT EXISTS idx_attendance_member_id ON public.attendance(member_id);


-- ════════════════════════════════════════════════════════════
--  6. CLASSES  (yoga class definitions)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.classes (
  id          BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
  name        TEXT    NOT NULL,
  instructor  TEXT    NOT NULL,
  start_time  TEXT    NOT NULL,            -- "HH:MM" (24h)
  days        TEXT[]  NOT NULL DEFAULT '{}',  -- ['Mon','Wed','Fri']
  capacity    INTEGER NOT NULL DEFAULT 20,
  enrolled    INTEGER NOT NULL DEFAULT 0,
  status      TEXT    NOT NULL DEFAULT 'Active'
                      CHECK (status IN ('Active','Inactive','Cancelled')),
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.classes IS 'Yoga class definitions (instructor, schedule template)';


-- ════════════════════════════════════════════════════════════
--  7. CLASS SCHEDULES  (individual day-time slots)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.class_schedules (
  id          TEXT    PRIMARY KEY,         -- e.g. "101-Monday"
  class_id    BIGINT  REFERENCES public.classes(id) ON DELETE CASCADE,
  class_type  TEXT    NOT NULL,
  coach       TEXT    NOT NULL,
  day         TEXT    NOT NULL
                      CHECK (day IN ('Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday')),
  start_time  TEXT    NOT NULL,            -- "HH:MM"
  end_time    TEXT,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.class_schedules IS 'Individual day-time slots for each class';

CREATE INDEX IF NOT EXISTS idx_class_schedules_day ON public.class_schedules(day);


-- ════════════════════════════════════════════════════════════
--  8. LEADS  (trial & prospect management)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.leads (
  id                BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
  first_name        TEXT    NOT NULL,
  last_name         TEXT,
  mobile            TEXT    NOT NULL,
  gender            TEXT,
  age               TEXT,
  body_weight       TEXT,
  health_condition0 TEXT,
  health_condition1 TEXT,
  trial_time        TEXT,
  trial_date        DATE,
  yoga_experience   TEXT    DEFAULT 'Beginner',
  status            TEXT    NOT NULL DEFAULT 'Pending'
                            CHECK (status IN (
                              'Pending',
                              'Trial Completed',
                              'Trial Postponed',
                              'Membership Purchased'
                            )),
  priority          INTEGER NOT NULL DEFAULT 0 CHECK (priority BETWEEN 0 AND 5),
  created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.leads IS 'Trial students and membership prospects';

CREATE INDEX IF NOT EXISTS idx_leads_status     ON public.leads(status);
CREATE INDEX IF NOT EXISTS idx_leads_trial_date ON public.leads(trial_date);


-- ════════════════════════════════════════════════════════════
--  9. LEAD NOTES  (follow-up timeline per lead)
-- ════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS public.lead_notes (
  id              TEXT    PRIMARY KEY DEFAULT gen_random_uuid()::TEXT,
  lead_id         BIGINT  NOT NULL REFERENCES public.leads(id) ON DELETE CASCADE,
  category        TEXT    NOT NULL DEFAULT 'General'
                          CHECK (category IN (
                            'General','Progress','Concern','Payment','Trial','Schedule'
                          )),
  text            TEXT    NOT NULL,
  follow_up_date  DATE,
  completed       BOOLEAN NOT NULL DEFAULT FALSE,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.lead_notes IS 'Follow-up notes and timeline entries for each lead';

CREATE INDEX IF NOT EXISTS idx_lead_notes_lead_id ON public.lead_notes(lead_id);


-- ════════════════════════════════════════════════════════════
--  UPDATED_AT auto-refresh trigger
-- ════════════════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Apply trigger to all tables that have updated_at
DO $$
DECLARE
  tbl TEXT;
BEGIN
  FOREACH tbl IN ARRAY ARRAY[
    'app_users','settings','packages','members',
    'classes','class_schedules','leads'
  ] LOOP
    EXECUTE format(
      'DROP TRIGGER IF EXISTS trg_%1$s_updated_at ON public.%1$s;
       CREATE TRIGGER trg_%1$s_updated_at
         BEFORE UPDATE ON public.%1$s
         FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();',
      tbl
    );
  END LOOP;
END;
$$;


-- ════════════════════════════════════════════════════════════
--  ROW LEVEL SECURITY (RLS)
--  Open policies — tighten these when you add Supabase Auth
-- ════════════════════════════════════════════════════════════

ALTER TABLE public.app_users      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.settings       ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.packages       ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.members        ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attendance     ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.classes        ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.class_schedules ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.leads          ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.lead_notes     ENABLE ROW LEVEL SECURITY;

-- Helper to create full CRUD open policies on a table
DO $$
DECLARE
  tbl TEXT;
BEGIN
  FOREACH tbl IN ARRAY ARRAY[
    'app_users','settings','packages','members','attendance',
    'classes','class_schedules','leads','lead_notes'
  ] LOOP
    EXECUTE format(
      'DROP POLICY IF EXISTS "open_select_%1$s" ON public.%1$s;
       DROP POLICY IF EXISTS "open_insert_%1$s" ON public.%1$s;
       DROP POLICY IF EXISTS "open_update_%1$s" ON public.%1$s;
       DROP POLICY IF EXISTS "open_delete_%1$s" ON public.%1$s;
       CREATE POLICY "open_select_%1$s" ON public.%1$s FOR SELECT USING (true);
       CREATE POLICY "open_insert_%1$s" ON public.%1$s FOR INSERT WITH CHECK (true);
       CREATE POLICY "open_update_%1$s" ON public.%1$s FOR UPDATE USING (true);
       CREATE POLICY "open_delete_%1$s" ON public.%1$s FOR DELETE USING (true);',
      tbl
    );
  END LOOP;
END;
$$;


-- ════════════════════════════════════════════════════════════
--  SEED DATA  (initial demo data — safe to skip in production)
-- ════════════════════════════════════════════════════════════

-- Packages
INSERT INTO public.packages (name, type, duration, price, discounted_price, description) VALUES
  ('Monthly Standard',    'Monthly Package',   '1 Month',    '3500', '3000', 'Unlimited standard morning & evening yoga classes for 1 month.'),
  ('Quarterly Wellness',  'Quarterly Package', '3 Months',   '9500', '8500', 'Full access to all classes + monthly posture assessment.'),
  ('Annual Premium',      'Annual Package',    '1 Year',     '30000','27000','VIP all-inclusive year-round access with personal consultations.'),
  ('10-Class Pass',       'Class Pack',        '10 Sessions','4000', '3600', 'Flexible 10 sessions pass valid for 60 days.'),
  ('Drop in session',     'Drop in session',   '1 Session',  '500',  '',     'Single class pass for visitors and trial follow-ups.')
ON CONFLICT DO NOTHING;

-- Classes
INSERT INTO public.classes (name, instructor, start_time, days, capacity, enrolled, status) VALUES
  ('Morning Hatha Yoga',        'Priya Sharma',  '07:00', ARRAY['Mon','Wed','Fri'],      20, 8,  'Active'),
  ('Vinyasa Flow',              'Rahul Verma',   '08:30', ARRAY['Tue','Thu','Sat'],      18, 12, 'Active'),
  ('Evening Power Yoga',        'Ananya Patel',  '18:00', ARRAY['Mon','Wed','Fri'],      22, 15, 'Active'),
  ('Pranayama & Meditation',    'Swami Shanti',  '19:15', ARRAY['Tue','Thu'],            25, 10, 'Active'),
  ('Weekend Gentle Restorative','Priya Sharma',  '08:00', ARRAY['Sat','Sun'],            20, 6,  'Active')
ON CONFLICT DO NOTHING;

-- App users (passwords should be hashed in production)
INSERT INTO public.app_users (id, email, password, role, name) VALUES
  ('admin',   'admin@samyuktha.com',   'admin123',   'admin',   'Administrator'),
  ('manager', 'manager@samyuktha.com', 'manager123', 'manager', 'Manager')
ON CONFLICT (id) DO NOTHING;


-- ════════════════════════════════════════════════════════════
--  DONE — verify with:
--    SELECT table_name FROM information_schema.tables
--    WHERE table_schema = 'public' ORDER BY table_name;
-- ════════════════════════════════════════════════════════════
