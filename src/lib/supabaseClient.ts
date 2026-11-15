// src/lib/supabaseClient.ts
import { createClient } from '@supabase/supabase-js';

// Connected Supabase project details
export const SUPABASE_PROJECT_ID = 'qyrbldzajdniyndcahhp';

export const SUPABASE_URL = 
  (import.meta.env.VITE_SUPABASE_URL as string | undefined) || 
  (import.meta.env.NEXT_PUBLIC_SUPABASE_URL as string | undefined) || 
  `https://${SUPABASE_PROJECT_ID}.supabase.co`;

export const SUPABASE_ANON_KEY = 
  (import.meta.env.VITE_SUPABASE_ANON_KEY as string | undefined) || 
  (import.meta.env.SUPABASE_ANON_KEY as string | undefined) || 
  (import.meta.env.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY as string | undefined) || 
  'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InF5cmJsZHphamRuaXluZGNhaGhwIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTA2NjQ1MzcsImV4cCI6MjEwNjI0MDUzN30.JDpoiiHXE-R4eBnohy4RqDnycOjUgr58J7SkF9RRm5A';

export const supabase = createClient(SUPABASE_URL, SUPABASE_ANON_KEY, {
  auth: {
    persistSession: true,
    autoRefreshToken: true,
  },
});

export const isSupabaseConfigured = Boolean(SUPABASE_URL && SUPABASE_ANON_KEY);


