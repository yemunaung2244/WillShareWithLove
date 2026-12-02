-- Blood Donor Management System (Supabase PostgreSQL Schema — Safe to Re-run)

create extension if not exists "uuid-ossp";

-- 1. Safe Enum Types (Idempotent)
do $$ begin
    create type public.admin_role as enum ('SUPER_ADMIN', 'ADMIN', 'STAFF');
exception when duplicate_object then null;
end $$;

do $$ begin
    create type public.donor_status as enum (
        'PENDING',
        'APPROVED',
        'SELECTED',
        'DONATED',
        'UNAVAILABLE',
        'PAUSED'
    );
exception when duplicate_object then null;
end $$;

do $$ begin
    create type public.request_status as enum ('OPEN', 'IN_PROGRESS', 'FULFILLED', 'CANCELLED');
exception when duplicate_object then null;
end $$;

-- 2. Tables
create table if not exists public.org_settings (
    id uuid primary key default uuid_generate_v4(),
    org_name text not null default 'မေတ္တာရိပ် သွေးလှူရှင်အသင်း',
    org_subtitle text not null default 'Blood Donor Management System',
    primary_color_hex text not null default '#C81E3A',
    registration_base_url text not null default '',
    contact_hotline text default '09-420011223',
    updated_at timestamptz not null default now()
);

create table if not exists public.admin_users (
    id uuid primary key default uuid_generate_v4(),
    auth_user_id uuid unique,
    full_name text not null,
    email text not null unique,
    phone text,
    role public.admin_role not null default 'STAFF',
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    last_login_at timestamptz
);

create table if not exists public.donors (
    id uuid primary key default uuid_generate_v4(),
    full_name text not null,
    age int not null check (age >= 18 and age <= 65),
    gender text not null check (gender in ('ကျား', 'မ', 'အခြား')),
    blood_group text not null check (blood_group in ('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-')),
    phone text not null,
    township text not null,
    address text not null,
    weight_lbs int,
    last_donation_date date,
    donation_count int not null default 0 check (donation_count >= 0),
    status public.donor_status not null default 'PENDING',
    health_notes text default '',
    consent_accepted boolean not null default false,
    consent_accepted_at timestamptz,
    registered_via text not null default 'WEB_LINK',
    approved_by uuid references public.admin_users(id),
    approved_at timestamptz,
    rejection_reason text,
    is_deleted boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_donors_blood_group on public.donors(blood_group);
create index if not exists idx_donors_status on public.donors(status);
create index if not exists idx_donors_phone on public.donors(phone);
create index if not exists idx_donors_township on public.donors(township);

-- Auto-incrementing Donor ID (BDV-0001, BDV-0002, ...)
alter table public.donors add column if not exists donor_code text unique;
create sequence if not exists public.donor_code_seq start with 1 increment by 1;

create or replace function public.fn_assign_donor_code()
returns trigger as $$
begin
    if new.donor_code is null or btrim(new.donor_code) = '' then
        new.donor_code := 'BDV-' || lpad(nextval('public.donor_code_seq')::text, 4, '0');
    end if;
    return new;
end;
$$ language plpgsql;

drop trigger if exists trg_assign_donor_code on public.donors;
create trigger trg_assign_donor_code
before insert on public.donors
for each row execute function public.fn_assign_donor_code();

-- Backfill BDV-0001, BDV-0002... for any existing donors without a code
do $$
declare
    rec record;
begin
    for rec in
        select id from public.donors
        where donor_code is null or btrim(donor_code) = ''
        order by created_at asc
    loop
        update public.donors
        set donor_code = 'BDV-' || lpad(nextval('public.donor_code_seq')::text, 4, '0')
        where id = rec.id;
    end loop;
end $$;

create table if not exists public.donation_history (
    id uuid primary key default uuid_generate_v4(),
    donor_id uuid not null references public.donors(id) on delete cascade,
    donation_date date not null default current_date,
    hospital_name text not null,
    location text not null default '',
    units int not null default 1 check (units >= 1),
    notes text default '',
    recorded_by_name text not null,
    created_at timestamptz not null default now()
);

create index if not exists idx_donation_history_donor on public.donation_history(donor_id);
create index if not exists idx_donation_history_date on public.donation_history(donation_date desc);

create or replace function public.fn_after_donation_insert()
returns trigger as $$
begin
    update public.donors
    set
        donation_count = donation_count + 1,
        last_donation_date = greatest(coalesce(last_donation_date, new.donation_date), new.donation_date),
        status = 'DONATED',
        updated_at = now()
    where id = new.donor_id;
    return new;
end;
$$ language plpgsql;

drop trigger if exists trg_after_donation_insert on public.donation_history;
create trigger trg_after_donation_insert
after insert on public.donation_history
for each row execute function public.fn_after_donation_insert();

create table if not exists public.emergency_requests (
    id uuid primary key default uuid_generate_v4(),
    blood_group text not null check (blood_group in ('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-')),
    units_needed int not null default 1 check (units_needed >= 1),
    units_fulfilled int not null default 0 check (units_fulfilled >= 0),
    hospital_name text not null,
    needed_by text not null,
    patient_name text default '',
    contact_phone text not null,
    urgency text not null default 'HIGH' check (urgency in ('CRITICAL', 'HIGH', 'NORMAL')),
    status public.request_status not null default 'OPEN',
    notes text default '',
    assigned_donor_ids uuid[] not null default '{}',
    created_by_name text not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
    id uuid primary key default uuid_generate_v4(),
    admin_name text not null,
    admin_role text not null,
    action text not null,
    target_type text not null,
    target_name text not null,
    details text default '',
    created_at timestamptz not null default now()
);

create index if not exists idx_audit_logs_created on public.audit_logs(created_at desc);

-- 3. Table Permissions (GRANT) & Row Level Security
grant usage on schema public to anon, authenticated;
grant select, insert, update, delete on all tables in schema public to anon, authenticated;
grant usage, select on all sequences in schema public to anon, authenticated;

alter table public.org_settings enable row level security;
alter table public.admin_users enable row level security;
alter table public.donors enable row level security;
alter table public.donation_history enable row level security;
alter table public.emergency_requests enable row level security;
alter table public.audit_logs enable row level security;

drop policy if exists "Public can register as pending donor with consent" on public.donors;
drop policy if exists "Authenticated admins manage donors" on public.donors;
drop policy if exists "App and Web can manage donors" on public.donors;
create policy "App and Web can manage donors"
on public.donors for all
to anon, authenticated
using (true)
with check (true);

drop policy if exists "Public can read org branding" on public.org_settings;
drop policy if exists "Authenticated admins update org settings" on public.org_settings;
drop policy if exists "App can read and update org branding" on public.org_settings;
create policy "App can read and update org branding"
on public.org_settings for all
to anon, authenticated
using (true)
with check (true);

drop policy if exists "Authenticated admins manage donations" on public.donation_history;
drop policy if exists "App can manage donations" on public.donation_history;
create policy "App can manage donations"
on public.donation_history for all
to anon, authenticated
using (true)
with check (true);

drop policy if exists "Authenticated admins manage emergency requests" on public.emergency_requests;
drop policy if exists "App can manage emergency requests" on public.emergency_requests;
create policy "App can manage emergency requests"
on public.emergency_requests for all
to anon, authenticated
using (true)
with check (true);

drop policy if exists "Authenticated admins manage audit logs" on public.audit_logs;
drop policy if exists "App can manage audit logs" on public.audit_logs;
create policy "App can manage audit logs"
on public.audit_logs for all
to anon, authenticated
using (true)
with check (true);

drop policy if exists "Authenticated admins manage admin_users" on public.admin_users;
drop policy if exists "App can manage admin_users" on public.admin_users;
create policy "App can manage admin_users"
on public.admin_users for all
to anon, authenticated
using (true)
with check (true);

-- 4. Realtime Sync (Idempotent)
do $$ begin
    alter publication supabase_realtime add table public.donors;
exception when duplicate_object then null;
end $$;

do $$ begin
    alter publication supabase_realtime add table public.donation_history;
exception when duplicate_object then null;
end $$;

do $$ begin
    alter publication supabase_realtime add table public.emergency_requests;
exception when duplicate_object then null;
end $$;

do $$ begin
    alter publication supabase_realtime add table public.audit_logs;
exception when duplicate_object then null;
end $$;

-- 5. Initial Seed Data (Safe to Re-run)
insert into public.org_settings (org_name, org_subtitle, primary_color_hex, registration_base_url, contact_hotline)
select 'မေတ္တာရိပ် သွေးလှူရှင်အသင်း', 'Blood Donor Management System', '#C81E3A', '', '09-420011223'
where not exists (select 1 from public.org_settings);

insert into public.admin_users (full_name, email, phone, role)
values
    ('ဦးကျော်ဇေယျ', 'superadmin@blooddonor.mm', '09-420011223', 'SUPER_ADMIN'),
    ('ဒေါ်သီတာအေး', 'admin@blooddonor.mm', '09-420044556', 'ADMIN'),
    ('ကိုမင်းခန့်', 'staff@blooddonor.mm', '09-420077889', 'STAFF')
on conflict (email) do nothing;
