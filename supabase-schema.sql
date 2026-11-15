-- ============================================================================
-- Complete Supabase Schema for Samyuktha Yoga Studio
-- Project ID: qyrbldzajdniyndcahhp
-- Run this in your Supabase SQL Editor:
-- https://supabase.com/dashboard/project/qyrbldzajdniyndcahhp/sql
-- ============================================================================

-- 1. Leads & Trial Bookings Table
CREATE TABLE IF NOT EXISTS public.leads (
    id BIGINT PRIMARY KEY,
    name TEXT,
    first_name TEXT,
    last_name TEXT,
    full_name TEXT,
    mobile TEXT NOT NULL,
    phone TEXT,
    gender TEXT,
    age TEXT,
    body_weight TEXT,
    health_conditions TEXT,
    health_condition_0 TEXT,
    health_condition_1 TEXT,
    trial_time TEXT,
    preferred_slot TEXT,
    time_slot TEXT,
    yoga_experience TEXT,
    trial_date TEXT,
    has_yoga_mat TEXT,
    booking_id TEXT,
    pass_number TEXT,
    status TEXT DEFAULT 'New',
    priority INTEGER DEFAULT 0,
    notes JSONB DEFAULT '[]',
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.leads ADD COLUMN IF NOT EXISTS priority INTEGER DEFAULT 0;
ALTER TABLE public.leads ADD COLUMN IF NOT EXISTS notes JSONB DEFAULT '[]';
ALTER TABLE public.leads ADD COLUMN IF NOT EXISTS data JSONB;

ALTER TABLE public.leads ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to leads" ON public.leads;
CREATE POLICY "Allow anon access to leads" ON public.leads FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 2. Members Table
CREATE TABLE IF NOT EXISTS public.members (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    first_name TEXT,
    last_name TEXT,
    mobile TEXT,
    phone TEXT,
    gender TEXT,
    age TEXT,
    plan TEXT,
    start_date TEXT,
    expires TEXT,
    status TEXT DEFAULT 'Active',
    body_weight TEXT,
    health_conditions TEXT,
    yoga_experience TEXT,
    preferred_slot TEXT,
    custom_message TEXT,
    photo TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.members ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to members" ON public.members;
CREATE POLICY "Allow anon access to members" ON public.members FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 3. Attendance Table
CREATE TABLE IF NOT EXISTS public.attendance (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    date TEXT,
    time TEXT,
    type TEXT DEFAULT 'Member',
    class_type TEXT,
    method TEXT DEFAULT 'Manual',
    status TEXT DEFAULT 'Present',
    photo TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.attendance ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to attendance" ON public.attendance;
CREATE POLICY "Allow anon access to attendance" ON public.attendance FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 4. Packages Table
CREATE TABLE IF NOT EXISTS public.packages (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    price NUMERIC,
    duration TEXT,
    classes TEXT,
    status TEXT DEFAULT 'Active',
    features TEXT,
    description TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.packages ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to packages" ON public.packages;
CREATE POLICY "Allow anon access to packages" ON public.packages FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 5. Studio Settings Table
CREATE TABLE IF NOT EXISTS public.settings (
    id TEXT PRIMARY KEY DEFAULT 'studio_settings',
    center_name TEXT,
    email TEXT,
    phone TEXT,
    address TEXT,
    timings TEXT,
    website TEXT,
    data JSONB,
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.settings ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to settings" ON public.settings;
CREATE POLICY "Allow anon access to settings" ON public.settings FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 6. Classes Table
CREATE TABLE IF NOT EXISTS public.classes (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    instructor TEXT,
    time TEXT,
    duration TEXT,
    capacity INTEGER,
    days TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.classes ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to classes" ON public.classes;
CREATE POLICY "Allow anon access to classes" ON public.classes FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 7. Class Schedules Table
CREATE TABLE IF NOT EXISTS public.class_schedules (
    id BIGINT PRIMARY KEY,
    class_id BIGINT,
    date TEXT,
    time TEXT,
    instructor TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.class_schedules ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to class_schedules" ON public.class_schedules;
CREATE POLICY "Allow anon access to class_schedules" ON public.class_schedules FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 8. App Store (Unified Key-Value Document Store)
CREATE TABLE IF NOT EXISTS public.app_store (
    key TEXT PRIMARY KEY,
    data JSONB NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.app_store ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to app_store" ON public.app_store;
CREATE POLICY "Allow anon access to app_store" ON public.app_store FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);
