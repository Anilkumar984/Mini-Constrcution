-- ============================================================================
-- Mini Construction Zone — Checkout Overrun Fix & Admin Session/Payment Edits
-- File: supabase/migrations/004_billing_fix_and_admin_edits.sql
--
-- Safe & idempotent migration. Run in Supabase Dashboard -> SQL Editor -> New Query.
--
-- What this adds/fixes:
--   1. Checkout grace buffer (3 min) in `stop_rental_session` so finishing a
--      planned session shortly after Time's Up never jumps to 2 sessions' amount.
--   2. `admin_update_closed_session` RPC (OWNER/ADMIN only) to modify completed
--      session customer details, billable minutes, subtotal, discount, adjustment & notes.
--   3. `admin_update_payment` RPC (OWNER/ADMIN only) to fix erroneous payment
--      amount, method, type, or note with automatic session balance recalculation.
--   4. `admin_delete_payment` RPC (OWNER/ADMIN only) to remove duplicate/wrong
--      payment entries with automatic session balance recalculation & audit log.
--   5. Keeps `balance_amount` accurately computed on partial/zero-payment closes.
-- ============================================================================

begin;

-- 1. Update stop_rental_session to include a 3-minute checkout buffer for planned sessions
--    Keeps exact 4-argument signature so all existing app versions remain compatible.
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
    v_billable_elapsed integer;
    v_checkout_grace integer;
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

    v_actor := coalesce(public.resolve_member_name(v_s.group_id, v_user_id), 'Team Member');
    v_paused := v_s.total_paused_seconds;
    if v_s.status = 'PAUSED' and v_s.paused_at is not null then
        v_paused := v_paused + greatest(0, extract(epoch from (v_now - v_s.paused_at))::integer);
    end if;

    v_elapsed := greatest(0, extract(epoch from (v_now - v_s.started_at))::integer - v_paused);

    -- Prevent jumping to 2x session charge when stopping shortly after planned time ends
    v_checkout_grace := greatest(coalesce(v_s.snap_grace_minutes, 0), 3) * 60;
    if v_s.planned_minutes is not null and v_s.planned_minutes > 0
       and v_elapsed > v_s.planned_minutes * 60
       and v_elapsed <= (v_s.planned_minutes * 60) + v_checkout_grace then
        v_billable_elapsed := v_s.planned_minutes * 60;
    else
        v_billable_elapsed := v_elapsed;
    end if;

    select * into v_calc from public.compute_rental_amount(
        v_billable_elapsed,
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
    values (
        v_s.group_id, v_s.id, 'STOPPED', v_user_id,
        'Completed by ' || v_actor || '. Total: ₹' || v_total || ', Remaining: ₹' || greatest(0, v_s.balance_amount)
    );

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (
        v_s.group_id, v_user_id, v_actor, 'SESSION_STOPPED', 'sessions', v_s.id,
        jsonb_build_object(
            'billable_minutes', v_calc.billable_minutes,
            'subtotal', v_calc.subtotal,
            'total', v_total,
            'paid', v_paid,
            'balance', v_s.balance_amount,
            'discount', v_discount,
            'adjustment', v_adjust
        )
    );

    return to_jsonb(v_s);
end;
$$;

-- 2. Admin/Owner RPC to edit completed/closed session details & financial totals
create or replace function public.admin_update_closed_session(
    p_session_id uuid,
    p_customer_name text default null,
    p_customer_phone text default null,
    p_billable_minutes integer default null,
    p_subtotal_amount numeric default null,
    p_discount_amount numeric default null,
    p_adjustment_amount numeric default null,
    p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_s public.sessions;
    v_old_total numeric;
    v_old_balance numeric;
    v_actor text;
    v_cust_name text;
    v_cust_phone text;
    v_bill_mins integer;
    v_subtotal numeric;
    v_discount numeric;
    v_adjust numeric;
    v_total numeric;
    v_paid numeric;
    v_refunded numeric;
    v_reason text;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN']) then
        raise exception 'Permission denied: only OWNER or ADMIN can modify closed session billing';
    end if;

    v_old_total := v_s.total_amount;
    v_old_balance := v_s.balance_amount;
    v_actor := coalesce(public.resolve_member_name(v_s.group_id, v_user_id), 'Admin');

    v_cust_name := coalesce(nullif(trim(coalesce(p_customer_name, '')), ''), v_s.customer_name, 'Walk-in Customer');
    v_cust_phone := case when p_customer_phone is null then v_s.customer_phone else nullif(trim(p_customer_phone), '') end;
    v_bill_mins := greatest(0, coalesce(p_billable_minutes, v_s.billable_minutes));
    v_subtotal := round(greatest(0, coalesce(p_subtotal_amount, v_s.subtotal_amount)), 2);
    v_discount := round(greatest(0, coalesce(p_discount_amount, v_s.discount_amount)), 2);
    v_adjust := round(coalesce(p_adjustment_amount, v_s.adjustment_amount), 2);
    v_total := round(greatest(0, v_subtotal - v_discount + v_adjust), 2);
    v_reason := coalesce(nullif(trim(coalesce(p_reason, '')), ''), v_s.adjustment_reason, '');

    select coalesce(sum(amount), 0) into v_paid from public.payments where session_id = v_s.id;
    select coalesce(sum(amount), 0) into v_refunded from public.refunds where session_id = v_s.id;

    update public.sessions
    set customer_name = v_cust_name,
        customer_phone = v_cust_phone,
        billable_minutes = v_bill_mins,
        subtotal_amount = v_subtotal,
        discount_amount = v_discount,
        adjustment_amount = v_adjust,
        adjustment_reason = v_reason,
        total_amount = v_total,
        paid_amount = v_paid,
        refunded_amount = v_refunded,
        balance_amount = case
            when status in ('COMPLETED', 'CANCELLED') then round(v_total - (v_paid - v_refunded), 2)
            else 0
        end,
        updated_at = now()
    where id = v_s.id
    returning * into v_s;

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (
        v_s.group_id, v_s.id, 'DETAILS_UPDATED', v_user_id,
        'Admin edited closed session (' || v_actor || '): Total ₹' || v_old_total || ' → ₹' || v_total ||
        case when trim(v_reason) <> '' then ' (' || v_reason || ')' else '' end
    );

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (
        v_s.group_id, v_user_id, v_actor, 'ADMIN_SESSION_EDITED', 'sessions', v_s.id,
        jsonb_build_object(
            'old_total', v_old_total,
            'new_total', v_total,
            'old_balance', v_old_balance,
            'new_balance', v_s.balance_amount,
            'billable_minutes', v_bill_mins,
            'subtotal', v_subtotal,
            'discount', v_discount,
            'adjustment', v_adjust,
            'reason', v_reason
        )
    );

    return to_jsonb(v_s);
end;
$$;

-- 3. Admin/Owner RPC to fix an existing payment record & recalculate session balance
create or replace function public.admin_update_payment(
    p_payment_id uuid,
    p_amount numeric,
    p_payment_method text,
    p_payment_type text default null,
    p_reference_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_p public.payments;
    v_s public.sessions;
    v_old_amount numeric;
    v_old_method text;
    v_new_amount numeric := round(coalesce(p_amount, 0), 2);
    v_new_method text := case when upper(trim(coalesce(p_payment_method, ''))) in ('CASH', 'UPI', 'OTHER')
                              then upper(trim(p_payment_method)) else 'CASH' end;
    v_new_type text;
    v_paid numeric;
    v_refunded numeric;
    v_actor text;
begin
    if v_new_amount <= 0 then
        raise exception 'Payment amount must be greater than zero';
    end if;

    select * into v_p from public.payments where id = p_payment_id for update;
    if v_p.id is null then raise exception 'Payment not found'; end if;
    if not public.has_group_role(v_p.group_id, array['OWNER', 'ADMIN']) then
        raise exception 'Permission denied: only OWNER or ADMIN can edit payments';
    end if;

    select * into v_s from public.sessions where id = v_p.session_id for update;
    v_old_amount := v_p.amount;
    v_old_method := v_p.payment_method;
    v_new_type := case when upper(trim(coalesce(p_payment_type, ''))) in ('ADVANCE', 'PARTIAL', 'FULL')
                       then upper(trim(p_payment_type)) else v_p.payment_type end;

    select coalesce(sum(amount), 0) into v_refunded from public.refunds where session_id = v_p.session_id;
    select coalesce(sum(amount), 0) - v_p.amount + v_new_amount into v_paid from public.payments where session_id = v_p.session_id;
    if v_paid < v_refunded then
        raise exception 'Cannot reduce total paid below already refunded amount (₹%)', v_refunded;
    end if;

    update public.payments
    set amount = v_new_amount,
        payment_method = v_new_method,
        payment_type = v_new_type,
        reference_note = coalesce(trim(p_reference_note), '')
    where id = v_p.id
    returning * into v_p;

    update public.sessions
    set paid_amount = v_paid,
        balance_amount = case
            when status in ('COMPLETED', 'CANCELLED') then round(total_amount - (v_paid - v_refunded), 2)
            else 0
        end,
        updated_at = now()
    where id = v_p.session_id;

    v_actor := coalesce(public.resolve_member_name(v_p.group_id, v_user_id), 'Admin');

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (
        v_p.group_id, v_p.session_id, 'DETAILS_UPDATED', v_user_id,
        'Admin edited payment (' || v_actor || '): ₹' || v_old_amount || ' ' || v_old_method ||
        ' → ₹' || v_new_amount || ' ' || v_new_method
    );

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (
        v_p.group_id, v_user_id, v_actor, 'ADMIN_PAYMENT_EDITED', 'payments', v_p.id,
        jsonb_build_object(
            'session_id', v_p.session_id,
            'old_amount', v_old_amount,
            'new_amount', v_new_amount,
            'old_method', v_old_method,
            'new_method', v_new_method,
            'payment_type', v_new_type,
            'note', p_reference_note
        )
    );

    return to_jsonb(v_p);
end;
$$;

-- 4. Admin/Owner RPC to delete a duplicate/erroneous payment record & recalculate session balance
create or replace function public.admin_delete_payment(
    p_payment_id uuid,
    p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_p public.payments;
    v_paid numeric;
    v_refunded numeric;
    v_actor text;
begin
    select * into v_p from public.payments where id = p_payment_id for update;
    if v_p.id is null then raise exception 'Payment not found'; end if;
    if not public.has_group_role(v_p.group_id, array['OWNER', 'ADMIN']) then
        raise exception 'Permission denied: only OWNER or ADMIN can delete payments';
    end if;

    select coalesce(sum(amount), 0) into v_refunded from public.refunds where session_id = v_p.session_id;
    select coalesce(sum(amount), 0) - v_p.amount into v_paid from public.payments where session_id = v_p.session_id;
    if v_paid < v_refunded then
        raise exception 'Cannot delete payment: remaining paid total (₹%) would be less than refunded amount (₹%)', v_paid, v_refunded;
    end if;

    delete from public.payments where id = v_p.id;

    update public.sessions
    set paid_amount = greatest(0, v_paid),
        balance_amount = case
            when status in ('COMPLETED', 'CANCELLED') then round(total_amount - (greatest(0, v_paid) - v_refunded), 2)
            else 0
        end,
        updated_at = now()
    where id = v_p.session_id;

    v_actor := coalesce(public.resolve_member_name(v_p.group_id, v_user_id), 'Admin');

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (
        v_p.group_id, v_p.session_id, 'DETAILS_UPDATED', v_user_id,
        'Admin removed payment (' || v_actor || '): ₹' || v_p.amount || ' ' || v_p.payment_method ||
        case when trim(coalesce(p_reason, '')) <> '' then ' (' || trim(p_reason) || ')' else '' end
    );

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (
        v_p.group_id, v_user_id, v_actor, 'ADMIN_PAYMENT_DELETED', 'payments', v_p.id,
        jsonb_build_object(
            'session_id', v_p.session_id,
            'deleted_amount', v_p.amount,
            'deleted_method', v_p.payment_method,
            'reason', coalesce(trim(p_reason), '')
        )
    );

    return jsonb_build_object('deleted', true, 'payment_id', v_p.id, 'session_id', v_p.session_id);
end;
$$;

grant execute on function public.admin_update_closed_session(uuid, text, text, integer, numeric, numeric, numeric, text) to authenticated;
grant execute on function public.admin_update_payment(uuid, numeric, text, text, text) to authenticated;
grant execute on function public.admin_delete_payment(uuid, text) to authenticated;

commit;
