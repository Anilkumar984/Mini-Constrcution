-- ============================================================================
-- Mini Construction Zone — Complete Supabase PostgreSQL Schema & RLS Migration
-- File: supabase/migrations/001_initial_schema.sql
--
-- Features:
--  * 14 normalized tables with UUID primary keys & foreign keys
--  * Complete group-level isolation via Row Level Security (RLS)
--  * Unique partial index preventing simultaneous rental of the same toy
--  * Server-timestamp atomic RPC functions for financial operations
--  * Pricing snapshot on sessions (historical bills never change)
--  * Idempotency keys preventing duplicate payments/refunds/sessions
--  * Asia/Kolkata timezone default in business_settings
--  * Supabase Realtime publication enabled on live operational tables
-- ============================================================================

create extension if not exists pgcrypto;

-- ----------------------------------------------------------------------------
-- 1. CORE TABLES
-- ----------------------------------------------------------------------------

create table if not exists public.groups (
    id uuid primary key default gen_random_uuid(),
    name text not null check (char_length(trim(name)) between 2 and 120),
    created_by uuid not null references auth.users(id),
    created_at timestamptz not null default now()
);

create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text not null unique,
    full_name text not null default '',
    phone text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.group_members (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null check (role in ('OWNER', 'ADMIN', 'OPERATOR', 'VIEWER')),
    display_name text not null default '',
    email text not null default '',
    is_active boolean not null default true,
    joined_at timestamptz not null default now(),
    unique (group_id, user_id)
);

create table if not exists public.invitations (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    email text,
    role text not null check (role in ('ADMIN', 'OPERATOR', 'VIEWER')),
    invite_code text not null unique,
    invited_by uuid not null references auth.users(id),
    expires_at timestamptz not null default (now() + interval '7 days'),
    accepted_at timestamptz,
    accepted_by uuid references auth.users(id),
    created_at timestamptz not null default now()
);

create table if not exists public.business_settings (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null unique references public.groups(id) on delete cascade,
    business_name text not null default 'Mini Construction Zone',
    timezone text not null default 'Asia/Kolkata',
    currency_symbol text not null default '₹',
    default_pricing_method text not null default 'PER_10_MIN'
        check (default_pricing_method in ('PER_MIN', 'PER_5_MIN', 'PER_10_MIN', 'PER_15_MIN', 'PER_HOUR', 'FIXED_PACKAGE')),
    default_rounding_mode text not null default 'ROUND_UP'
        check (default_rounding_mode in ('EXACT', 'ROUND_UP')),
    default_increment_minutes integer not null default 10 check (default_increment_minutes > 0),
    default_grace_minutes integer not null default 0 check (default_grace_minutes >= 0),
    default_minimum_charge numeric(12, 2) not null default 0 check (default_minimum_charge >= 0),
    auto_backup_schedule text not null default 'DAILY'
        check (auto_backup_schedule in ('MANUAL', 'DAILY', 'WEEKLY', 'MONTHLY')),
    updated_at timestamptz not null default now()
);

create table if not exists public.toys (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    toy_code text not null check (char_length(trim(toy_code)) between 1 and 40),
    name text not null check (char_length(trim(name)) between 1 and 120),
    category text not null default 'Other',
    description text not null default '',
    image_url text,
    pricing_method text not null default 'PER_10_MIN'
        check (pricing_method in ('PER_MIN', 'PER_5_MIN', 'PER_10_MIN', 'PER_15_MIN', 'PER_HOUR', 'FIXED_PACKAGE')),
    rental_rate numeric(12, 2) not null check (rental_rate >= 0),
    minimum_charge numeric(12, 2) not null default 0 check (minimum_charge >= 0),
    billing_increment_minutes integer not null default 10 check (billing_increment_minutes > 0),
    grace_period_minutes integer not null default 0 check (grace_period_minutes >= 0),
    rounding_mode text not null default 'ROUND_UP'
        check (rounding_mode in ('EXACT', 'ROUND_UP')),
    fixed_package_minutes integer check (fixed_package_minutes is null or fixed_package_minutes > 0),
    status text not null default 'AVAILABLE'
        check (status in ('AVAILABLE', 'IN_USE', 'MAINTENANCE')),
    maintenance_notes text not null default '',
    is_archived boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    unique (group_id, toy_code)
);

create table if not exists public.customers (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    name text not null default 'Walk-in Customer',
    phone text,
    created_at timestamptz not null default now()
);

create table if not exists public.sessions (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    toy_id uuid not null references public.toys(id),
    customer_id uuid references public.customers(id),
    customer_name text not null default 'Walk-in Customer',
    customer_phone text,
    operator_id uuid not null references auth.users(id),
    operator_name text not null default '',
    status text not null default 'ACTIVE'
        check (status in ('ACTIVE', 'PAUSED', 'COMPLETED', 'CANCELLED')),
    -- Server timestamps (financial source of truth)
    started_at timestamptz not null default now(),
    paused_at timestamptz,
    ended_at timestamptz,
    total_paused_seconds integer not null default 0 check (total_paused_seconds >= 0),
    planned_minutes integer,
    -- Immutable pricing snapshot taken at session start
    snap_toy_name text not null,
    snap_pricing_method text not null
        check (snap_pricing_method in ('PER_MIN', 'PER_5_MIN', 'PER_10_MIN', 'PER_15_MIN', 'PER_HOUR', 'FIXED_PACKAGE')),
    snap_rental_rate numeric(12, 2) not null check (snap_rental_rate >= 0),
    snap_minimum_charge numeric(12, 2) not null default 0 check (snap_minimum_charge >= 0),
    snap_increment_minutes integer not null default 10 check (snap_increment_minutes > 0),
    snap_grace_minutes integer not null default 0 check (snap_grace_minutes >= 0),
    snap_rounding_mode text not null default 'ROUND_UP'
        check (snap_rounding_mode in ('EXACT', 'ROUND_UP')),
    snap_fixed_package_minutes integer,
    -- Financial totals computed on server stop / payment RPC
    billable_minutes integer not null default 0,
    subtotal_amount numeric(12, 2) not null default 0,
    discount_amount numeric(12, 2) not null default 0 check (discount_amount >= 0),
    adjustment_amount numeric(12, 2) not null default 0,
    adjustment_reason text not null default '',
    total_amount numeric(12, 2) not null default 0 check (total_amount >= 0),
    paid_amount numeric(12, 2) not null default 0 check (paid_amount >= 0),
    refunded_amount numeric(12, 2) not null default 0 check (refunded_amount >= 0),
    balance_amount numeric(12, 2) not null default 0,
    idempotency_key text not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    unique (group_id, idempotency_key)
);

-- Physically guarantees two operators can NEVER rent the same toy at the same time
create unique index if not exists uq_sessions_one_active_per_toy
    on public.sessions(toy_id)
    where status in ('ACTIVE', 'PAUSED');

create table if not exists public.session_events (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    session_id uuid not null references public.sessions(id) on delete cascade,
    event_type text not null check (event_type in (
        'STARTED', 'PAUSED', 'RESUMED', 'EXTENDED', 'STOPPED',
        'CANCELLED', 'DISCOUNT_APPLIED', 'ADJUSTMENT_APPLIED'
    )),
    actor_id uuid not null references auth.users(id),
    note text not null default '',
    event_at timestamptz not null default now()
);

create table if not exists public.payments (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    session_id uuid not null references public.sessions(id) on delete restrict,
    amount numeric(12, 2) not null check (amount > 0),
    payment_method text not null check (payment_method in ('CASH', 'UPI', 'OTHER')),
    payment_type text not null default 'PARTIAL' check (payment_type in ('ADVANCE', 'PARTIAL', 'FULL')),
    reference_note text not null default '',
    operator_id uuid not null references auth.users(id),
    operator_name text not null default '',
    paid_at timestamptz not null default now(),
    idempotency_key text not null,
    unique (group_id, idempotency_key)
);

create table if not exists public.refunds (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    session_id uuid not null references public.sessions(id) on delete restrict,
    payment_id uuid references public.payments(id) on delete set null,
    amount numeric(12, 2) not null check (amount > 0),
    payment_method text not null check (payment_method in ('CASH', 'UPI', 'OTHER')),
    reason text not null default '',
    operator_id uuid not null references auth.users(id),
    operator_name text not null default '',
    refunded_at timestamptz not null default now(),
    idempotency_key text not null,
    unique (group_id, idempotency_key)
);

create table if not exists public.expenses (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    category text not null check (char_length(trim(category)) between 1 and 60),
    description text not null default '',
    amount numeric(12, 2) not null check (amount > 0),
    expense_date date not null default (now() at time zone 'Asia/Kolkata')::date,
    payment_method text not null default 'CASH' check (payment_method in ('CASH', 'UPI', 'OTHER')),
    recorded_by uuid not null references auth.users(id),
    recorded_by_name text not null default '',
    receipt_image_url text,
    created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    actor_id uuid references auth.users(id),
    actor_name text not null default '',
    action text not null,
    entity_type text not null,
    entity_id uuid,
    details jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create table if not exists public.backup_logs (
    id uuid primary key default gen_random_uuid(),
    group_id uuid not null references public.groups(id) on delete cascade,
    backup_type text not null check (backup_type in ('MANUAL_CSV', 'MANUAL_XLSX', 'AUTO_DAILY', 'AUTO_WEEKLY', 'AUTO_MONTHLY', 'DRIVE', 'GMAIL')),
    status text not null check (status in ('SUCCESS', 'FAILED')),
    file_name text not null default '',
    destination text not null default 'DEVICE',
    error_message text,
    created_by uuid references auth.users(id),
    created_at timestamptz not null default now()
);

-- ----------------------------------------------------------------------------
-- 2. INDEXES FOR FAST QUERIES & REPORTS
-- ----------------------------------------------------------------------------
create index if not exists idx_group_members_user on public.group_members(user_id);
create index if not exists idx_group_members_group on public.group_members(group_id);
create index if not exists idx_toys_group_status on public.toys(group_id, status) where is_archived = false;
create index if not exists idx_sessions_group_started on public.sessions(group_id, started_at desc);
create index if not exists idx_sessions_group_status on public.sessions(group_id, status);
create index if not exists idx_session_events_session on public.session_events(session_id, event_at);
create index if not exists idx_payments_group_paid_at on public.payments(group_id, paid_at desc);
create index if not exists idx_payments_session on public.payments(session_id);
create index if not exists idx_refunds_group_refunded_at on public.refunds(group_id, refunded_at desc);
create index if not exists idx_expenses_group_date on public.expenses(group_id, expense_date desc);
create index if not exists idx_audit_logs_group_created on public.audit_logs(group_id, created_at desc);
create index if not exists idx_backup_logs_group_created on public.backup_logs(group_id, created_at desc);

-- ----------------------------------------------------------------------------
-- 3. AUTH PROFILE TRIGGER
-- ----------------------------------------------------------------------------
create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.profiles (id, email, full_name)
    values (
        new.id,
        coalesce(new.email, ''),
        coalesce(new.raw_user_meta_data ->> 'full_name', split_part(coalesce(new.email, ''), '@', 1))
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute procedure public.handle_new_auth_user();

-- ----------------------------------------------------------------------------
-- 4. SECURITY DEFINER ROLE HELPERS (NON-RECURSIVE RLS)
-- ----------------------------------------------------------------------------
create or replace function public.is_group_member(p_group_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.group_members gm
        where gm.group_id = p_group_id
          and gm.user_id = auth.uid()
          and gm.is_active = true
    );
$$;

create or replace function public.has_group_role(p_group_id uuid, p_roles text[])
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.group_members gm
        where gm.group_id = p_group_id
          and gm.user_id = auth.uid()
          and gm.is_active = true
          and gm.role = any(p_roles)
    );
$$;

-- ----------------------------------------------------------------------------
-- 5. ENABLE ROW LEVEL SECURITY & POLICIES
-- ----------------------------------------------------------------------------
alter table public.groups enable row level security;
alter table public.profiles enable row level security;
alter table public.group_members enable row level security;
alter table public.invitations enable row level security;
alter table public.business_settings enable row level security;
alter table public.toys enable row level security;
alter table public.customers enable row level security;
alter table public.sessions enable row level security;
alter table public.session_events enable row level security;
alter table public.payments enable row level security;
alter table public.refunds enable row level security;
alter table public.expenses enable row level security;
alter table public.audit_logs enable row level security;
alter table public.backup_logs enable row level security;

-- Profiles: users can view/update own profile, or view profiles in same group
create policy "profiles_select_self_or_teammate" on public.profiles
    for select using (
        id = auth.uid() or exists (
            select 1 from public.group_members me
            join public.group_members mate on mate.group_id = me.group_id
            where me.user_id = auth.uid() and mate.user_id = profiles.id and me.is_active = true
        )
    );
create policy "profiles_update_self" on public.profiles
    for update using (id = auth.uid()) with check (id = auth.uid());

-- Groups: members can view, owners can update
create policy "groups_select_member" on public.groups
    for select using (public.is_group_member(id));
create policy "groups_update_owner" on public.groups
    for update using (public.has_group_role(id, array['OWNER']))
    with check (public.has_group_role(id, array['OWNER']));

-- Group Members: members read, OWNER/ADMIN manage non-owner roles
create policy "group_members_select" on public.group_members
    for select using (public.is_group_member(group_id));
create policy "group_members_update_owner" on public.group_members
    for update using (public.has_group_role(group_id, array['OWNER']))
    with check (public.has_group_role(group_id, array['OWNER']));
create policy "group_members_delete_owner" on public.group_members
    for delete using (public.has_group_role(group_id, array['OWNER']) and role <> 'OWNER');

-- Invitations
create policy "invitations_select_manager" on public.invitations
    for select using (public.has_group_role(group_id, array['OWNER', 'ADMIN']));
create policy "invitations_insert_manager" on public.invitations
    for insert with check (public.has_group_role(group_id, array['OWNER', 'ADMIN']));
create policy "invitations_delete_manager" on public.invitations
    for delete using (public.has_group_role(group_id, array['OWNER', 'ADMIN']));

-- Business Settings
create policy "settings_select_member" on public.business_settings
    for select using (public.is_group_member(group_id));
create policy "settings_update_owner" on public.business_settings
    for update using (public.has_group_role(group_id, array['OWNER']))
    with check (public.has_group_role(group_id, array['OWNER']));

-- Toys
create policy "toys_select_member" on public.toys
    for select using (public.is_group_member(group_id));
create policy "toys_insert_manager" on public.toys
    for insert with check (public.has_group_role(group_id, array['OWNER', 'ADMIN']));
create policy "toys_update_manager" on public.toys
    for update using (public.has_group_role(group_id, array['OWNER', 'ADMIN']))
    with check (public.has_group_role(group_id, array['OWNER', 'ADMIN']));
create policy "toys_delete_owner" on public.toys
    for delete using (public.has_group_role(group_id, array['OWNER']));

-- Customers
create policy "customers_select_member" on public.customers
    for select using (public.is_group_member(group_id));
create policy "customers_insert_operator" on public.customers
    for insert with check (public.has_group_role(group_id, array['OWNER', 'ADMIN', 'OPERATOR']));

-- Sessions (mutations go through atomic RPCs below; select allowed for group)
create policy "sessions_select_member" on public.sessions
    for select using (public.is_group_member(group_id));

-- Session Events
create policy "session_events_select_member" on public.session_events
    for select using (public.is_group_member(group_id));

-- Payments (IMMUTABLE: no update/delete policy — never silently overwrite!)
create policy "payments_select_member" on public.payments
    for select using (public.is_group_member(group_id));

-- Refunds (IMMUTABLE)
create policy "refunds_select_member" on public.refunds
    for select using (public.is_group_member(group_id));

-- Expenses
create policy "expenses_select_member" on public.expenses
    for select using (public.is_group_member(group_id));
create policy "expenses_insert_staff" on public.expenses
    for insert with check (public.has_group_role(group_id, array['OWNER', 'ADMIN', 'OPERATOR']));
create policy "expenses_update_manager" on public.expenses
    for update using (public.has_group_role(group_id, array['OWNER', 'ADMIN']))
    with check (public.has_group_role(group_id, array['OWNER', 'ADMIN']));
create policy "expenses_delete_owner" on public.expenses
    for delete using (public.has_group_role(group_id, array['OWNER']));

-- Audit Logs (read-only for group members)
create policy "audit_logs_select_member" on public.audit_logs
    for select using (public.is_group_member(group_id));

-- Backup Logs
create policy "backup_logs_select_member" on public.backup_logs
    for select using (public.is_group_member(group_id));
create policy "backup_logs_insert_staff" on public.backup_logs
    for insert with check (public.has_group_role(group_id, array['OWNER', 'ADMIN', 'OPERATOR']));

-- ----------------------------------------------------------------------------
-- 6. ATOMIC SERVER-SIDE FINANCIAL & OPERATIONAL RPC FUNCTIONS
-- ----------------------------------------------------------------------------

create or replace function public.compute_rental_amount(
    p_elapsed_seconds integer,
    p_pricing_method text,
    p_rental_rate numeric,
    p_minimum_charge numeric,
    p_increment_minutes integer,
    p_grace_minutes integer,
    p_rounding_mode text,
    p_fixed_package_minutes integer
)
returns table (billable_minutes integer, subtotal numeric)
language plpgsql
immutable
as $$
declare
    v_effective_seconds integer;
    v_increment integer;
    v_units numeric;
    v_minutes integer;
    v_raw numeric;
begin
    v_effective_seconds := greatest(0, p_elapsed_seconds - (greatest(0, p_grace_minutes) * 60));
    if v_effective_seconds = 0 and p_elapsed_seconds <= greatest(0, p_grace_minutes) * 60 then
        return query select 0, round(greatest(0, p_minimum_charge), 2);
        return;
    end if;

    if p_pricing_method = 'FIXED_PACKAGE' then
        v_minutes := coalesce(p_fixed_package_minutes, p_increment_minutes, 10);
        return query select v_minutes, round(greatest(p_minimum_charge, p_rental_rate), 2);
        return;
    end if;

    v_increment := case p_pricing_method
        when 'PER_MIN' then 1
        when 'PER_5_MIN' then 5
        when 'PER_10_MIN' then 10
        when 'PER_15_MIN' then 15
        when 'PER_HOUR' then 60
        else greatest(1, p_increment_minutes)
    end;

    if p_rounding_mode = 'ROUND_UP' then
        v_units := ceil(v_effective_seconds::numeric / (v_increment * 60.0));
        v_minutes := (v_units * v_increment)::integer;
        v_raw := v_units * p_rental_rate;
    else
        v_minutes := ceil(v_effective_seconds::numeric / 60.0)::integer;
        v_raw := (v_effective_seconds::numeric / (v_increment * 60.0)) * p_rental_rate;
    end if;

    return query select v_minutes, round(greatest(p_minimum_charge, v_raw), 2);
end;
$$;

-- Create a new isolated business group & assign caller as OWNER
create or replace function public.create_business_group(
    p_name text,
    p_timezone text default 'Asia/Kolkata'
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_profile public.profiles;
    v_group public.groups;
begin
    if v_user_id is null then
        raise exception 'Authentication required';
    end if;
    if char_length(trim(coalesce(p_name, ''))) < 2 then
        raise exception 'Group name must be at least 2 characters';
    end if;

    select * into v_profile from public.profiles where id = v_user_id;

    insert into public.groups (name, created_by)
    values (trim(p_name), v_user_id)
    returning * into v_group;

    insert into public.group_members (group_id, user_id, role, display_name, email)
    values (
        v_group.id,
        v_user_id,
        'OWNER',
        coalesce(nullif(v_profile.full_name, ''), split_part(coalesce(v_profile.email, ''), '@', 1)),
        coalesce(v_profile.email, '')
    );

    insert into public.business_settings (group_id, business_name, timezone)
    values (v_group.id, trim(p_name), coalesce(nullif(p_timezone, ''), 'Asia/Kolkata'));

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_group.id, v_user_id, coalesce(v_profile.full_name, ''), 'GROUP_CREATED', 'groups', v_group.id, jsonb_build_object('name', v_group.name));

    return to_jsonb(v_group);
end;
$$;

-- Join a business group using an invite code
create or replace function public.accept_invitation(p_invite_code text)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_inv public.invitations;
    v_profile public.profiles;
    v_member public.group_members;
begin
    if v_user_id is null then
        raise exception 'Authentication required';
    end if;

    select * into v_inv
    from public.invitations
    where upper(invite_code) = upper(trim(p_invite_code))
      and accepted_at is null
      and expires_at > now()
    for update;

    if v_inv.id is null then
        raise exception 'Invitation code is invalid or expired';
    end if;

    select * into v_profile from public.profiles where id = v_user_id;

    insert into public.group_members (group_id, user_id, role, display_name, email)
    values (
        v_inv.group_id,
        v_user_id,
        v_inv.role,
        coalesce(nullif(v_profile.full_name, ''), split_part(coalesce(v_profile.email, ''), '@', 1)),
        coalesce(v_profile.email, '')
    )
    on conflict (group_id, user_id) do update
        set is_active = true, role = excluded.role
    returning * into v_member;

    update public.invitations
    set accepted_at = now(), accepted_by = v_user_id
    where id = v_inv.id;

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_inv.group_id, v_user_id, coalesce(v_profile.full_name, ''), 'MEMBER_JOINED', 'group_members', v_member.id, jsonb_build_object('role', v_inv.role));

    return to_jsonb(v_member);
end;
$$;

-- Start session atomically with server timestamp, pricing snapshot & optional advance payment
create or replace function public.start_rental_session(
    p_group_id uuid,
    p_toy_id uuid,
    p_customer_name text default null,
    p_customer_phone text default null,
    p_planned_minutes integer default null,
    p_advance_amount numeric default 0,
    p_advance_method text default 'CASH',
    p_idempotency_key text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_key text := coalesce(nullif(trim(p_idempotency_key), ''), gen_random_uuid()::text);
    v_existing public.sessions;
    v_toy public.toys;
    v_operator_name text;
    v_customer_id uuid;
    v_session public.sessions;
    v_adv numeric := greatest(0, coalesce(p_advance_amount, 0));
begin
    if not public.has_group_role(p_group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied: only OWNER, ADMIN, or OPERATOR can start sessions';
    end if;

    select * into v_existing
    from public.sessions
    where group_id = p_group_id and idempotency_key = v_key;
    if v_existing.id is not null then
        return to_jsonb(v_existing);
    end if;

    select * into v_toy
    from public.toys
    where id = p_toy_id and group_id = p_group_id and is_archived = false
    for update;

    if v_toy.id is null then
        raise exception 'Toy not found in this business group';
    end if;
    if v_toy.status = 'MAINTENANCE' then
        raise exception 'Toy is currently under maintenance';
    end if;
    if v_toy.status = 'IN_USE' then
        raise exception 'Toy is already rented by another operator';
    end if;

    select display_name into v_operator_name
    from public.group_members
    where group_id = p_group_id and user_id = v_user_id;

    if nullif(trim(coalesce(p_customer_name, '')), '') is not null
       or nullif(trim(coalesce(p_customer_phone, '')), '') is not null then
        insert into public.customers (group_id, name, phone)
        values (
            p_group_id,
            coalesce(nullif(trim(p_customer_name), ''), 'Walk-in Customer'),
            nullif(trim(p_customer_phone), '')
        )
        returning id into v_customer_id;
    end if;

    insert into public.sessions (
        group_id, toy_id, customer_id, customer_name, customer_phone,
        operator_id, operator_name, status, started_at, planned_minutes,
        snap_toy_name, snap_pricing_method, snap_rental_rate,
        snap_minimum_charge, snap_increment_minutes, snap_grace_minutes,
        snap_rounding_mode, snap_fixed_package_minutes,
        paid_amount, idempotency_key
    ) values (
        p_group_id, v_toy.id, v_customer_id,
        coalesce(nullif(trim(p_customer_name), ''), 'Walk-in Customer'),
        nullif(trim(p_customer_phone), ''),
        v_user_id, coalesce(v_operator_name, 'Operator'), 'ACTIVE', now(), p_planned_minutes,
        v_toy.name, v_toy.pricing_method, v_toy.rental_rate,
        v_toy.minimum_charge, v_toy.billing_increment_minutes, v_toy.grace_period_minutes,
        v_toy.rounding_mode, v_toy.fixed_package_minutes,
        v_adv, v_key
    ) returning * into v_session;

    update public.toys set status = 'IN_USE', updated_at = now() where id = v_toy.id;

    if v_adv > 0 then
        insert into public.payments (
            group_id, session_id, amount, payment_method, payment_type,
            reference_note, operator_id, operator_name, paid_at, idempotency_key
        ) values (
            p_group_id, v_session.id, v_adv,
            coalesce(nullif(p_advance_method, ''), 'CASH'), 'ADVANCE',
            'Advance collected at session start',
            v_user_id, coalesce(v_operator_name, 'Operator'), now(), v_key || ':adv'
        );
    end if;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (p_group_id, v_session.id, 'STARTED', v_user_id, 'Session started by ' || coalesce(v_operator_name, 'Operator'));

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (p_group_id, v_user_id, coalesce(v_operator_name, ''), 'SESSION_STARTED', 'sessions', v_session.id,
            jsonb_build_object('toy', v_toy.name, 'advance', v_adv));

    return to_jsonb(v_session);
end;
$$;

-- Pause active session
create or replace function public.pause_rental_session(p_session_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;
    if v_s.status <> 'ACTIVE' then
        return to_jsonb(v_s);
    end if;

    update public.sessions
    set status = 'PAUSED', paused_at = now(), updated_at = now()
    where id = p_session_id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (v_s.group_id, v_s.id, 'PAUSED', v_user_id, 'Session paused');

    return to_jsonb(v_s);
end;
$$;

-- Resume paused session
create or replace function public.resume_rental_session(p_session_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_paused_delta integer;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;
    if v_s.status <> 'PAUSED' then
        return to_jsonb(v_s);
    end if;

    v_paused_delta := greatest(0, extract(epoch from (now() - coalesce(v_s.paused_at, now())))::integer);

    update public.sessions
    set status = 'ACTIVE',
        paused_at = null,
        total_paused_seconds = v_s.total_paused_seconds + v_paused_delta,
        updated_at = now()
    where id = p_session_id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (v_s.group_id, v_s.id, 'RESUMED', v_user_id, 'Session resumed (+' || v_paused_delta || 's paused)');

    return to_jsonb(v_s);
end;
$$;

-- Extend session planned duration
create or replace function public.extend_rental_session(p_session_id uuid, p_extra_minutes integer)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
begin
    if coalesce(p_extra_minutes, 0) <= 0 then
        raise exception 'Extension minutes must be positive';
    end if;
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;

    update public.sessions
    set planned_minutes = coalesce(planned_minutes, 0) + p_extra_minutes, updated_at = now()
    where id = p_session_id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (v_s.group_id, v_s.id, 'EXTENDED', v_user_id, 'Extended by ' || p_extra_minutes || ' minutes');

    return to_jsonb(v_s);
end;
$$;

-- Stop session atomically, calculate authoritative final bill on server & free toy
create or replace function public.stop_rental_session(
    p_session_id uuid,
    p_discount_amount numeric default 0,
    p_adjustment_amount numeric default 0,
    p_adjustment_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_now timestamptz := now();
    v_paused integer;
    v_elapsed integer;
    v_calc record;
    v_discount numeric := greatest(0, coalesce(p_discount_amount, 0));
    v_adjust numeric := coalesce(p_adjustment_amount, 0);
    v_total numeric;
    v_paid numeric;
    v_refunded numeric;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;
    if v_s.status in ('COMPLETED', 'CANCELLED') then
        return to_jsonb(v_s);
    end if;

    v_paused := v_s.total_paused_seconds;
    if v_s.status = 'PAUSED' and v_s.paused_at is not null then
        v_paused := v_paused + greatest(0, extract(epoch from (v_now - v_s.paused_at))::integer);
    end if;

    v_elapsed := greatest(0, extract(epoch from (v_now - v_s.started_at))::integer - v_paused);

    select * into v_calc from public.compute_rental_amount(
        v_elapsed,
        v_s.snap_pricing_method,
        v_s.snap_rental_rate,
        v_s.snap_minimum_charge,
        v_s.snap_increment_minutes,
        v_s.snap_grace_minutes,
        v_s.snap_rounding_mode,
        v_s.snap_fixed_package_minutes
    );

    v_total := round(greatest(0, v_calc.subtotal - v_discount + v_adjust), 2);
    select coalesce(sum(amount), 0) into v_paid from public.payments where session_id = v_s.id;
    select coalesce(sum(amount), 0) into v_refunded from public.refunds where session_id = v_s.id;

    update public.sessions
    set status = 'COMPLETED',
        ended_at = v_now,
        paused_at = null,
        total_paused_seconds = v_paused,
        billable_minutes = v_calc.billable_minutes,
        subtotal_amount = v_calc.subtotal,
        discount_amount = v_discount,
        adjustment_amount = v_adjust,
        adjustment_reason = coalesce(p_adjustment_reason, ''),
        total_amount = v_total,
        paid_amount = v_paid,
        refunded_amount = v_refunded,
        balance_amount = round(v_total - (v_paid - v_refunded), 2),
        updated_at = v_now
    where id = v_s.id
    returning * into v_s;

    update public.toys
    set status = case when status = 'MAINTENANCE' then 'MAINTENANCE' else 'AVAILABLE' end,
        updated_at = v_now
    where id = v_s.toy_id;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (v_s.group_id, v_s.id, 'STOPPED', v_user_id, 'Stopped. Total: ₹' || v_total);

    insert into public.audit_logs (group_id, actor_id, action, entity_type, entity_id, details)
    values (v_s.group_id, v_user_id, 'SESSION_STOPPED', 'sessions', v_s.id,
            jsonb_build_object('billable_minutes', v_calc.billable_minutes, 'total', v_total, 'discount', v_discount, 'adjustment', v_adjust));

    return to_jsonb(v_s);
end;
$$;

-- Record payment atomically & idempotently (never overwrites existing payments)
create or replace function public.record_session_payment(
    p_session_id uuid,
    p_amount numeric,
    p_payment_method text,
    p_reference_note text default '',
    p_idempotency_key text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_key text := coalesce(nullif(trim(p_idempotency_key), ''), gen_random_uuid()::text);
    v_existing public.payments;
    v_operator_name text;
    v_payment public.payments;
    v_paid numeric;
    v_refunded numeric;
    v_type text;
begin
    if coalesce(p_amount, 0) <= 0 then
        raise exception 'Payment amount must be greater than zero';
    end if;

    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;

    select * into v_existing from public.payments
    where group_id = v_s.group_id and idempotency_key = v_key;
    if v_existing.id is not null then
        return to_jsonb(v_existing);
    end if;

    select display_name into v_operator_name
    from public.group_members where group_id = v_s.group_id and user_id = v_user_id;

    v_type := case
        when v_s.status in ('ACTIVE', 'PAUSED') then 'ADVANCE'
        when (v_s.paid_amount + p_amount) >= v_s.total_amount then 'FULL'
        else 'PARTIAL'
    end;

    insert into public.payments (
        group_id, session_id, amount, payment_method, payment_type,
        reference_note, operator_id, operator_name, paid_at, idempotency_key
    ) values (
        v_s.group_id, v_s.id, round(p_amount, 2),
        coalesce(nullif(p_payment_method, ''), 'CASH'), v_type,
        coalesce(p_reference_note, ''), v_user_id, coalesce(v_operator_name, 'Operator'),
        now(), v_key
    ) returning * into v_payment;

    select coalesce(sum(amount), 0) into v_paid from public.payments where session_id = v_s.id;
    select coalesce(sum(amount), 0) into v_refunded from public.refunds where session_id = v_s.id;

    update public.sessions
    set paid_amount = v_paid,
        balance_amount = case
            when status = 'COMPLETED' then round(total_amount - (v_paid - v_refunded), 2)
            else 0
        end,
        updated_at = now()
    where id = v_s.id;

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_s.group_id, v_user_id, coalesce(v_operator_name, ''), 'PAYMENT_RECORDED', 'payments', v_payment.id,
            jsonb_build_object('session_id', v_s.id, 'amount', v_payment.amount, 'method', v_payment.payment_method));

    return to_jsonb(v_payment);
end;
$$;

-- Record refund atomically & idempotently
create or replace function public.record_session_refund(
    p_session_id uuid,
    p_amount numeric,
    p_payment_method text,
    p_reason text default '',
    p_idempotency_key text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_key text := coalesce(nullif(trim(p_idempotency_key), ''), gen_random_uuid()::text);
    v_existing public.refunds;
    v_operator_name text;
    v_refund public.refunds;
    v_paid numeric;
    v_refunded numeric;
begin
    if coalesce(p_amount, 0) <= 0 then
        raise exception 'Refund amount must be greater than zero';
    end if;

    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN']) then
        raise exception 'Permission denied: only OWNER or ADMIN can issue refunds';
    end if;

    select * into v_existing from public.refunds
    where group_id = v_s.group_id and idempotency_key = v_key;
    if v_existing.id is not null then
        return to_jsonb(v_existing);
    end if;

    select coalesce(sum(amount), 0) into v_paid from public.payments where session_id = v_s.id;
    select coalesce(sum(amount), 0) into v_refunded from public.refunds where session_id = v_s.id;

    if (v_refunded + p_amount) > v_paid then
        raise exception 'Refund exceeds total paid amount for this session';
    end if;

    select display_name into v_operator_name
    from public.group_members where group_id = v_s.group_id and user_id = v_user_id;

    insert into public.refunds (
        group_id, session_id, amount, payment_method, reason,
        operator_id, operator_name, refunded_at, idempotency_key
    ) values (
        v_s.group_id, v_s.id, round(p_amount, 2),
        coalesce(nullif(p_payment_method, ''), 'CASH'),
        coalesce(p_reason, ''), v_user_id, coalesce(v_operator_name, 'Admin'),
        now(), v_key
    ) returning * into v_refund;

    update public.sessions
    set refunded_amount = v_refunded + round(p_amount, 2),
        balance_amount = case
            when status = 'COMPLETED' then round(total_amount - (v_paid - (v_refunded + round(p_amount, 2))), 2)
            else 0
        end,
        updated_at = now()
    where id = v_s.id;

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_s.group_id, v_user_id, coalesce(v_operator_name, ''), 'REFUND_ISSUED', 'refunds', v_refund.id,
            jsonb_build_object('session_id', v_s.id, 'amount', v_refund.amount, 'reason', p_reason));

    return to_jsonb(v_refund);
end;
$$;

-- Grant execute permissions on RPCs to authenticated users
grant execute on function public.create_business_group(text, text) to authenticated;
grant execute on function public.accept_invitation(text) to authenticated;
grant execute on function public.start_rental_session(uuid, uuid, text, text, integer, numeric, text, text) to authenticated;
grant execute on function public.pause_rental_session(uuid) to authenticated;
grant execute on function public.resume_rental_session(uuid) to authenticated;
grant execute on function public.extend_rental_session(uuid, integer) to authenticated;
grant execute on function public.stop_rental_session(uuid, numeric, numeric, text) to authenticated;
grant execute on function public.record_session_payment(uuid, numeric, text, text, text) to authenticated;
grant execute on function public.record_session_refund(uuid, numeric, text, text, text) to authenticated;

-- ----------------------------------------------------------------------------
-- 7. ENABLE SUPABASE REALTIME ON LIVE TABLES
-- ----------------------------------------------------------------------------
alter publication supabase_realtime add table public.toys;
alter publication supabase_realtime add table public.sessions;
alter publication supabase_realtime add table public.payments;
alter publication supabase_realtime add table public.expenses;
alter publication supabase_realtime add table public.group_members;
alter publication supabase_realtime add table public.backup_logs;
