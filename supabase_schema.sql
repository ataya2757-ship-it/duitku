-- ============================================================================
-- DOMPETKU SUPABASE SCHEMA (Tanpa Google Apps Script)
-- Jalankan seluruh script ini 1x di Supabase -> SQL Editor -> Run
-- ============================================================================

create extension if not exists pgcrypto;

create table if not exists public.dk_users (
  uid text primary key,
  name text not null default 'Pengguna',
  salt text not null,
  password_hash text not null,
  gemini_key text default '',
  cycle_day integer not null default 1,
  notif_prefs jsonb not null default '{}'::jsonb,
  shared_spaces jsonb not null default '{}'::jsonb,
  streak_claims jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.dk_spaces (
  code text primary key,
  workspace text not null,
  name text not null,
  owner_uid text not null,
  space_key text not null,
  members jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists public.dk_wallets (
  id uuid primary key default gen_random_uuid(),
  space_key text not null,
  name text not null,
  initial_balance bigint not null default 0,
  type text not null default 'bank',
  icon text not null default '💳',
  updated_at timestamptz not null default now(),
  unique (space_key, name)
);

create table if not exists public.dk_categories (
  id uuid primary key default gen_random_uuid(),
  space_key text not null,
  name text not null,
  icon text not null default '📌',
  type text not null default 'Pengeluaran',
  tag text not null default 'Kebutuhan',
  unique (space_key, name)
);

create table if not exists public.dk_transactions (
  id text primary key,
  space_key text not null,
  date text not null,
  type text not null,
  category text not null,
  wallet text not null,
  amount bigint not null,
  description text not null default '',
  client_id text,
  created_at timestamptz not null default now()
);
create index if not exists idx_dk_tx_space_date on public.dk_transactions (space_key, date desc);

create table if not exists public.dk_budgets (
  id uuid primary key default gen_random_uuid(),
  space_key text not null,
  category text not null,
  limit_amount bigint not null,
  type text not null default 'Pengeluaran',
  unique (space_key, category)
);

create table if not exists public.dk_goals (
  id text primary key,
  space_key text not null,
  name text not null,
  target_amount bigint not null,
  saved_amount bigint not null default 0,
  updated_at timestamptz not null default now()
);

create table if not exists public.dk_assets (
  id text primary key,
  space_key text not null,
  name text not null,
  value bigint not null,
  asset_type text not null default 'Tetap',
  updated_at timestamptz not null default now()
);

create table if not exists public.dk_debts (
  id text primary key,
  space_key text not null,
  kind text not null default 'debt',
  name text not null,
  amount bigint not null,
  due_date text default '',
  status text not null default 'aktif',
  updated_at timestamptz not null default now()
);

create table if not exists public.dk_recurrings (
  id text primary key,
  space_key text not null,
  name text not null,
  type text not null default 'Pengeluaran',
  day_of_month integer not null default 1,
  category text not null default 'Tagihan',
  wallet text not null default 'Tunai',
  amount bigint not null,
  last_run_ym text default ''
);

create table if not exists public.dk_evaluations (
  id uuid primary key default gen_random_uuid(),
  space_key text not null,
  ym text not null,
  note text not null default '',
  updated_at timestamptz not null default now(),
  unique (space_key, ym)
);

-- Nonaktifkan RLS untuk akses langsung via Anon Key pribadi (atau aktifkan RLS sesuai kebutuhan)
alter table public.dk_users disable row level security;
alter table public.dk_spaces disable row level security;
alter table public.dk_wallets disable row level security;
alter table public.dk_categories disable row level security;
alter table public.dk_transactions disable row level security;
alter table public.dk_budgets disable row level security;
alter table public.dk_goals disable row level security;
alter table public.dk_assets disable row level security;
alter table public.dk_debts disable row level security;
alter table public.dk_recurrings disable row level security;
alter table public.dk_evaluations disable row level security;
