-- ============================================================================
-- Mini Construction Zone — Shared Payment QR Code (Admin Upload -> Everywhere)
-- File: supabase/migrations/006_payment_qr.sql
--
-- Safe & idempotent migration. Run in Supabase Dashboard -> SQL Editor -> New Query.
--
-- What this adds:
--   1. Columns on public.business_settings:
--        - payment_qr_url   (text, nullable)   -- compressed data:image/... URL or HTTPS URL
--        - payment_upi_id   (text, nullable)   -- optional UPI ID for 1-tap copy
--        - payment_qr_label (text, nullable)   -- optional payee/shop label
--   2. RPC public.update_group_payment_qr(p_group_id, p_qr_url, p_upi_id, p_qr_label)
--      Allows OWNER or ADMIN to upload/update/remove the group's Payment QR
--      and logs the change in public.audit_logs.
-- ============================================================================

begin;

alter table public.business_settings
    add column if not exists payment_qr_url text,
    add column if not exists payment_upi_id text not null default '',
    add column if not exists payment_qr_label text not null default '';

create or replace function public.update_group_payment_qr(
    p_group_id uuid,
    p_qr_url text default null,
    p_upi_id text default '',
    p_qr_label text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user_id uuid := auth.uid();
    v_clean_url text := nullif(trim(coalesce(p_qr_url, '')), '');
    v_clean_upi text := trim(coalesce(p_upi_id, ''));
    v_clean_label text := trim(coalesce(p_qr_label, ''));
    v_actor text;
    v_row public.business_settings;
begin
    if v_user_id is null then
        raise exception 'Authentication required';
    end if;
    if not public.has_group_role(p_group_id, array['OWNER', 'ADMIN']) then
        raise exception 'Permission denied: only OWNER or ADMIN can update Payment QR';
    end if;
    if v_clean_url is not null and char_length(v_clean_url) > 650000 then
        raise exception 'QR image is too large. Please upload a smaller image.';
    end if;

    update public.business_settings
    set payment_qr_url = v_clean_url,
        payment_upi_id = v_clean_upi,
        payment_qr_label = v_clean_label,
        updated_at = now()
    where group_id = p_group_id
    returning * into v_row;

    if v_row.id is null then
        insert into public.business_settings (
            group_id, payment_qr_url, payment_upi_id, payment_qr_label, updated_at
        )
        values (
            p_group_id, v_clean_url, v_clean_upi, v_clean_label, now()
        )
        returning * into v_row;
    end if;

    select coalesce(nullif(trim(display_name), ''), nullif(trim(email), ''), 'Admin')
    into v_actor
    from public.group_members
    where group_id = p_group_id and user_id = v_user_id
    limit 1;

    insert into public.audit_logs (
        group_id, actor_id, actor_name, action, entity_type, entity_id, details
    )
    values (
        p_group_id, v_user_id, coalesce(v_actor, 'Admin'),
        case when v_clean_url is null then 'PAYMENT_QR_REMOVED' else 'PAYMENT_QR_UPDATED' end,
        'business_settings', v_row.id,
        jsonb_build_object(
            'has_qr', v_clean_url is not null,
            'upi_id', v_clean_upi,
            'qr_label', v_clean_label
        )
    );

    return to_jsonb(v_row);
end;
$$;

grant execute on function public.update_group_payment_qr(uuid, text, text, text) to authenticated;

commit;
