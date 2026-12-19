-- ============================================================================
-- Mini Construction Zone — Team Names, Single Group Invite & Collaborative Sessions
-- File: supabase/migrations/003_team_single_invite_and_session_edits.sql
--
-- Safe & idempotent migration. Run in Supabase Dashboard -> SQL Editor -> New Query.
--
-- What this adds:
--   1. Proper display name editing RPC (`update_member_display_name`) + backfill
--   2. Single reusable group invite code (`get_or_create_group_invite` + reusable `accept_invitation`)
--   3. Collaborative session detail edits (`update_rental_session_details`) by any staff member
--   4. Proper operator/actor names recorded on start, pause, resume, extend, edit & complete
-- ============================================================================

begin;

-- 1. Allow 'DETAILS_UPDATED' event type in session_events
do $$
declare
    v_con text;
begin
    select c.conname into v_con
    from pg_constraint c
    join pg_class t on t.oid = c.conrelid
    join pg_namespace n on n.oid = t.relnamespace
    where n.nspname = 'public'
      and t.relname = 'session_events'
      and c.contype = 'c'
      and pg_get_constraintdef(c.oid) ilike '%event_type%';
    if v_con is not null then
        execute format('alter table public.session_events drop constraint %I', v_con);
    end if;
end $$;

alter table public.session_events
    add constraint session_events_event_type_check
    check (event_type in (
        'STARTED', 'PAUSED', 'RESUMED', 'EXTENDED', 'STOPPED',
        'CANCELLED', 'DISCOUNT_APPLIED', 'ADJUSTMENT_APPLIED', 'DETAILS_UPDATED'
    ));

-- 2. Backfill proper display names for existing members and sessions where blank
update public.group_members gm
set display_name = coalesce(
    nullif(trim(p.full_name), ''),
    nullif(split_part(coalesce(gm.email, p.email, ''), '@', 1), ''),
    'Team Member'
),
email = coalesce(nullif(trim(gm.email), ''), coalesce(p.email, ''))
from public.profiles p
where p.id = gm.user_id
  and (trim(coalesce(gm.display_name, '')) = '' or lower(trim(gm.display_name)) = 'operator');

update public.sessions s
set operator_name = gm.display_name
from public.group_members gm
where gm.group_id = s.group_id
  and gm.user_id = s.operator_id
  and (trim(coalesce(s.operator_name, '')) = '' or lower(trim(s.operator_name)) = 'operator')
  and trim(coalesce(gm.display_name, '')) <> '';

-- Helper to resolve a member's proper display name cleanly
create or replace function public.resolve_member_name(p_group_id uuid, p_user_id uuid)
returns text
language sql
stable
security definer
set search_path = public
as $$
    select coalesce(
        (select nullif(trim(gm.display_name), '') from public.group_members gm where gm.group_id = p_group_id and gm.user_id = p_user_id limit 1),
        (select nullif(trim(p.full_name), '') from public.profiles p where p.id = p_user_id limit 1),
        (select nullif(split_part(coalesce(p.email, ''), '@', 1), '') from public.profiles p where p.id = p_user_id limit 1),
        'Team Member'
    );
$$;

-- 3. Update member display name (self or OWNER/ADMIN)
create or replace function public.update_member_display_name(
    p_member_id uuid,
    p_display_name text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_name text := trim(coalesce(p_display_name, ''));
    v_target public.group_members;
    v_actor_name text;
begin
    if v_user_id is null then
        raise exception 'Authentication required';
    end if;
    if char_length(v_name) < 2 or char_length(v_name) > 80 then
        raise exception 'Display name must be between 2 and 80 characters';
    end if;

    select * into v_target from public.group_members where id = p_member_id for update;
    if v_target.id is null then
        raise exception 'Team member not found';
    end if;

    if v_target.user_id <> v_user_id and not public.has_group_role(v_target.group_id, array['OWNER', 'ADMIN']) then
        raise exception 'Permission denied: you can only rename yourself unless you are an Owner or Admin';
    end if;

    update public.group_members
    set display_name = v_name
    where id = v_target.id
    returning * into v_target;

    -- Keep profile full_name in sync when editing own name
    if v_target.user_id = v_user_id then
        update public.profiles
        set full_name = v_name, updated_at = now()
        where id = v_user_id;
    end if;

    v_actor_name := public.resolve_member_name(v_target.group_id, v_user_id);

    -- Also backfill operator_name on sessions started by this member when it was generic/blank
    update public.sessions
    set operator_name = v_name
    where group_id = v_target.group_id
      and operator_id = v_target.user_id
      and (trim(coalesce(operator_name, '')) = '' or lower(trim(operator_name)) = 'operator');

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_target.group_id, v_user_id, v_actor_name, 'MEMBER_RENAMED', 'group_members', v_target.id,
            jsonb_build_object('display_name', v_name));

    return to_jsonb(v_target);
end;
$$;

-- 4. Maintain ONE active reusable invite code per group
create or replace function public.get_or_create_group_invite(
    p_group_id uuid,
    p_role text default 'OPERATOR',
    p_regenerate boolean default false
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_role text := case when upper(trim(coalesce(p_role, 'OPERATOR'))) in ('ADMIN', 'OPERATOR', 'VIEWER')
                        then upper(trim(p_role)) else 'OPERATOR' end;
    v_inv public.invitations;
    v_alphabet text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    v_code text;
    v_try integer;
begin
    if not public.has_group_role(p_group_id, array['OWNER', 'ADMIN']) then
        raise exception 'Permission denied: only OWNER or ADMIN can manage the group invite code';
    end if;

    if not p_regenerate then
        select * into v_inv
        from public.invitations
        where group_id = p_group_id
          and accepted_at is null
          and expires_at > now()
        order by created_at desc
        limit 1;

        if v_inv.id is not null then
            -- Ensure only this single active code remains for the group
            delete from public.invitations
            where group_id = p_group_id
              and accepted_at is null
              and id <> v_inv.id;

            if v_inv.role <> v_role then
                update public.invitations
                set role = v_role, expires_at = now() + interval '90 days'
                where id = v_inv.id
                returning * into v_inv;
            end if;
            return to_jsonb(v_inv);
        end if;
    end if;

    -- Remove any previous unaccepted codes so the group always has strictly ONE active invite code
    delete from public.invitations
    where group_id = p_group_id
      and accepted_at is null;

    for v_try in 1..10 loop
        v_code := '';
        for i in 1..8 loop
            v_code := v_code || substr(v_alphabet, 1 + floor(random() * length(v_alphabet))::int, 1);
        end loop;
        exit when not exists (select 1 from public.invitations where upper(invite_code) = v_code);
    end loop;

    insert into public.invitations (group_id, email, role, invite_code, invited_by, expires_at)
    values (p_group_id, null, v_role, v_code, v_user_id, now() + interval '90 days')
    returning * into v_inv;

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (p_group_id, v_user_id, public.resolve_member_name(p_group_id, v_user_id),
            case when p_regenerate then 'INVITE_REGENERATED' else 'INVITE_CREATED' end,
            'invitations', v_inv.id, jsonb_build_object('role', v_role));

    return to_jsonb(v_inv);
end;
$$;

-- Make accept_invitation reusable for the single group invite code (does not expire after 1 join)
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
    v_display text;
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
    v_display := coalesce(nullif(trim(v_profile.full_name), ''), nullif(split_part(coalesce(v_profile.email, ''), '@', 1), ''), 'Team Member');

    insert into public.group_members (group_id, user_id, role, display_name, email)
    values (v_inv.group_id, v_user_id, v_inv.role, v_display, coalesce(v_profile.email, ''))
    on conflict (group_id, user_id) do update
        set is_active = true,
            display_name = case when trim(coalesce(public.group_members.display_name, '')) = '' then excluded.display_name else public.group_members.display_name end,
            email = case when trim(coalesce(public.group_members.email, '')) = '' then excluded.email else public.group_members.email end
    returning * into v_member;

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_inv.group_id, v_user_id, v_display, 'MEMBER_JOINED', 'group_members', v_member.id, jsonb_build_object('role', v_member.role));

    return to_jsonb(v_member);
end;
$$;

-- 5. Any OWNER, ADMIN, or OPERATOR can update session details (customer name, phone, planned time, notes)
create or replace function public.update_rental_session_details(
    p_session_id uuid,
    p_customer_name text default null,
    p_customer_phone text default null,
    p_planned_minutes integer default null,
    p_notes text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_actor_name text;
    v_cust_name text;
    v_cust_phone text;
    v_planned integer;
    v_notes text;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied: only OWNER, ADMIN, or OPERATOR can update session details';
    end if;

    v_cust_name := coalesce(nullif(trim(coalesce(p_customer_name, '')), ''), 'Walk-in Customer');
    v_cust_phone := nullif(trim(coalesce(p_customer_phone, '')), '');
    v_planned := case
        when v_s.status in ('ACTIVE', 'PAUSED') then
            case when p_planned_minutes is not null and p_planned_minutes > 0 then p_planned_minutes else null end
        else v_s.planned_minutes
    end;
    v_notes := coalesce(trim(p_notes), v_s.adjustment_reason);
    v_actor_name := public.resolve_member_name(v_s.group_id, v_user_id);

    update public.sessions
    set customer_name = v_cust_name,
        customer_phone = v_cust_phone,
        planned_minutes = v_planned,
        adjustment_reason = v_notes,
        updated_at = now()
    where id = v_s.id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (
        v_s.group_id, v_s.id, 'DETAILS_UPDATED', v_user_id,
        'Updated by ' || v_actor_name || ' (Customer: ' || v_cust_name || coalesce(' • ' || v_planned || 'm', '') || ')'
    );

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_s.group_id, v_user_id, v_actor_name, 'SESSION_DETAILS_UPDATED', 'sessions', v_s.id,
            jsonb_build_object('customer_name', v_cust_name, 'planned_minutes', v_planned, 'notes', v_notes));

    return to_jsonb(v_s);
end;
$$;

-- 6. Ensure pause, resume, extend, and stop record proper actor names (any team operator can perform them)
create or replace function public.pause_rental_session(p_session_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_actor text;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;
    if v_s.status <> 'ACTIVE' then return to_jsonb(v_s); end if;

    v_actor := public.resolve_member_name(v_s.group_id, v_user_id);

    update public.sessions
    set status = 'PAUSED', paused_at = now(), updated_at = now()
    where id = p_session_id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (v_s.group_id, v_s.id, 'PAUSED', v_user_id, 'Paused by ' || v_actor);

    return to_jsonb(v_s);
end;
$$;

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
    v_actor text;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;
    if v_s.status <> 'PAUSED' then return to_jsonb(v_s); end if;

    v_paused_delta := greatest(0, extract(epoch from (now() - coalesce(v_s.paused_at, now())))::integer);
    v_actor := public.resolve_member_name(v_s.group_id, v_user_id);

    update public.sessions
    set status = 'ACTIVE',
        paused_at = null,
        total_paused_seconds = v_s.total_paused_seconds + v_paused_delta,
        updated_at = now()
    where id = p_session_id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (v_s.group_id, v_s.id, 'RESUMED', v_user_id, 'Resumed by ' || v_actor || ' (+' || v_paused_delta || 's paused)');

    return to_jsonb(v_s);
end;
$$;

create or replace function public.extend_rental_session(p_session_id uuid, p_extra_minutes integer)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_actor text;
begin
    if coalesce(p_extra_minutes, 0) <= 0 then
        raise exception 'Extension minutes must be positive';
    end if;
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;

    v_actor := public.resolve_member_name(v_s.group_id, v_user_id);

    update public.sessions
    set planned_minutes = coalesce(planned_minutes, 0) + p_extra_minutes, updated_at = now()
    where id = p_session_id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (v_s.group_id, v_s.id, 'EXTENDED', v_user_id, 'Extended +' || p_extra_minutes || 'm by ' || v_actor);

    return to_jsonb(v_s);
end;
$$;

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
    v_actor text;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied';
    end if;
    if v_s.status in ('COMPLETED', 'CANCELLED') then
        return to_jsonb(v_s);
    end if;

    v_actor := public.resolve_member_name(v_s.group_id, v_user_id);
    v_paused := v_s.total_paused_seconds;
    if v_s.status = 'PAUSED' and v_s.paused_at is not null then
        v_paused := v_paused + greatest(0, extract(epoch from (v_now - v_s.paused_at))::integer);
    end if;

    v_elapsed := greatest(0, extract(epoch from (v_now - v_s.started_at))::integer - v_paused);

    select * into v_calc from public.compute_rental_amount(
        v_elapsed, v_s.snap_pricing_method, v_s.snap_rental_rate, v_s.snap_minimum_charge,
        v_s.snap_increment_minutes, v_s.snap_grace_minutes, v_s.snap_rounding_mode, v_s.snap_fixed_package_minutes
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
        adjustment_reason = coalesce(nullif(trim(p_adjustment_reason), ''), v_s.adjustment_reason),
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
    values (v_s.group_id, v_s.id, 'STOPPED', v_user_id, 'Completed by ' || v_actor || '. Total: ₹' || v_total);

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (v_s.group_id, v_user_id, v_actor, 'SESSION_STOPPED', 'sessions', v_s.id,
            jsonb_build_object('billable_minutes', v_calc.billable_minutes, 'total', v_total, 'discount', v_discount, 'adjustment', v_adjust));

    return to_jsonb(v_s);
end;
$$;

grant execute on function public.resolve_member_name(uuid, uuid) to authenticated;
grant execute on function public.update_member_display_name(uuid, text) to authenticated;
grant execute on function public.get_or_create_group_invite(uuid, text, boolean) to authenticated;
grant execute on function public.accept_invitation(text) to authenticated;
grant execute on function public.update_rental_session_details(uuid, text, text, integer, text) to authenticated;

commit;
