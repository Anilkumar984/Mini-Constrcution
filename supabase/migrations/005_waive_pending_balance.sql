-- ============================================================================
-- Mini Construction Zone — Complete Pending Session Without Remaining Amount
-- File: supabase/migrations/005_waive_pending_balance.sql
--
-- Safe & idempotent migration. Run in Supabase Dashboard -> SQL Editor -> New Query.
--
-- What this adds:
--   `waive_session_balance(p_session_id uuid, p_reason text default '')` RPC
--   Allows OWNER, ADMIN, or OPERATOR to complete/settle a Pending Pay session
--   without collecting the remaining unpaid balance.
--
-- Accounting behavior:
--   - Does NOT insert a fake cash/UPI payment (keeps Cash/UPI reports accurate).
--   - Waives the remaining unpaid amount by adding it to `discount_amount`,
--     bringing `balance_amount` cleanly to ₹0.00 so it exits Pending Pay.
--   - Records a clear entry in `session_events` and `audit_logs` with the
--     actor name, exact waived amount, and optional reason.
-- ============================================================================

begin;

create or replace function public.waive_session_balance(
    p_session_id uuid,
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
    v_paid numeric;
    v_refunded numeric;
    v_net_paid numeric;
    v_remaining numeric;
    v_old_total numeric;
    v_old_balance numeric;
    v_new_discount numeric;
    v_new_total numeric;
    v_reason text := coalesce(nullif(trim(coalesce(p_reason, '')), ''), 'Completed without collecting remaining amount');
    v_updated_note text;
    v_actor text;
begin
    select * into v_s from public.sessions where id = p_session_id for update;
    if v_s.id is null then raise exception 'Session not found'; end if;
    if not public.has_group_role(v_s.group_id, array['OWNER', 'ADMIN', 'OPERATOR']) then
        raise exception 'Permission denied: only OWNER, ADMIN, or OPERATOR can waive pending balance';
    end if;
    if v_s.status in ('ACTIVE', 'PAUSED') then
        raise exception 'Stop the session first before waiving its pending balance';
    end if;

    select coalesce(sum(amount), 0) into v_paid from public.payments where session_id = v_s.id;
    select coalesce(sum(amount), 0) into v_refunded from public.refunds where session_id = v_s.id;
    v_net_paid := round(greatest(0, v_paid - v_refunded), 2);

    v_old_total := round(coalesce(v_s.total_amount, 0), 2);
    v_old_balance := round(coalesce(v_s.balance_amount, 0), 2);
    v_remaining := round(greatest(0, v_old_total - v_net_paid), 2);

    if v_remaining <= 0.009 then
        update public.sessions
        set balance_amount = round(v_old_total - (v_paid - v_refunded), 2),
            paid_amount = v_paid,
            refunded_amount = v_refunded,
            updated_at = now()
        where id = v_s.id
        returning * into v_s;
        return to_jsonb(v_s);
    end if;

    v_new_discount := round(greatest(0, coalesce(v_s.discount_amount, 0) + v_remaining), 2);
    v_new_total := round(greatest(0, coalesce(v_s.subtotal_amount, 0) - v_new_discount + coalesce(v_s.adjustment_amount, 0)), 2);

    v_updated_note := case
        when trim(coalesce(v_s.adjustment_reason, '')) = ''
            then 'Waived ₹' || v_remaining || ': ' || v_reason
        else trim(v_s.adjustment_reason) || ' • Waived ₹' || v_remaining || ': ' || v_reason
    end;

    update public.sessions
    set discount_amount = v_new_discount,
        total_amount = v_new_total,
        paid_amount = v_paid,
        refunded_amount = v_refunded,
        balance_amount = round(v_new_total - (v_paid - v_refunded), 2),
        adjustment_reason = v_updated_note,
        updated_at = now()
    where id = v_s.id
    returning * into v_s;

    v_actor := coalesce(public.resolve_member_name(v_s.group_id, v_user_id), 'Team Member');

    insert into public.session_events (group_id, session_id, event_type, actor_id, note)
    values (
        v_s.group_id, v_s.id, 'DETAILS_UPDATED', v_user_id,
        'Completed without remaining payment by ' || v_actor || ': waived ₹' || v_remaining || ' (' || v_reason || ')'
    );

    insert into public.audit_logs (group_id, actor_id, actor_name, action, entity_type, entity_id, details)
    values (
        v_s.group_id, v_user_id, v_actor, 'SESSION_BALANCE_WAIVED', 'sessions', v_s.id,
        jsonb_build_object(
            'old_total', v_old_total,
            'new_total', v_new_total,
            'old_balance', v_old_balance,
            'new_balance', v_s.balance_amount,
            'waived_amount', v_remaining,
            'net_paid', v_net_paid,
            'reason', v_reason
        )
    );

    return to_jsonb(v_s);
end;
$$;

grant execute on function public.waive_session_balance(uuid, text) to authenticated;

commit;
