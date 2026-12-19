-- ============================================================================
-- Mini Construction Zone — Safe Test Data Wipe Script (Run Before Going Live)
-- File: supabase/migrations/002_wipe_test_data.sql
--
-- WHAT THIS SCRIPT KEEPS (Safe!):
--   ✓ Your database schema, tables, RLS policies, and RPC functions
--   ✓ Your Auth login accounts (auth.users & public.profiles)
--   ✓ Your Business Group(s), Team Members, and Business Settings
--   ✓ Your Toy Inventory (all toys are reset to 'AVAILABLE')
--
-- WHAT THIS SCRIPT WIPES (Test Activity):
--   ✗ Payments & Refunds (immutable ledger test entries)
--   ✗ Session Events & Rental Sessions
--   ✗ Expenses & Customers
--   ✗ Audit Logs & Backup Logs
--   ✗ Pending Invitations (optional — remove line below if you want to keep them)
--
-- HOW TO USE:
--   1. Open Supabase Dashboard -> SQL Editor -> New Query
--   2. Paste this script and click "Run"
--   3. Verify the row counts returned at the bottom are all 0!
-- ============================================================================

begin;

-- 1. Preview counts BEFORE wiping
select 'BEFORE WIPE' as stage,
    (select count(*) from public.payments) as payments,
    (select count(*) from public.refunds) as refunds,
    (select count(*) from public.session_events) as session_events,
    (select count(*) from public.sessions) as sessions,
    (select count(*) from public.expenses) as expenses,
    (select count(*) from public.customers) as customers,
    (select count(*) from public.audit_logs) as audit_logs,
    (select count(*) from public.backup_logs) as backup_logs,
    (select count(*) from public.toys) as toys_kept;

-- 2. Delete child financial tables FIRST (payments & refunds reference sessions with RESTRICT)
delete from public.refunds;
delete from public.payments;
delete from public.session_events;
delete from public.sessions;

-- 3. Delete operational test records
delete from public.expenses;
delete from public.customers;
delete from public.audit_logs;
delete from public.backup_logs;
delete from public.invitations;

-- 4. Reset all toys back to AVAILABLE so your fleet is ready for day 1
update public.toys
set status = 'AVAILABLE',
    maintenance_notes = '',
    updated_at = now();

-- ----------------------------------------------------------------------------
-- OPTIONAL: Uncomment the line below ONLY if you also want to delete test TOYS
-- (Keep commented if you already entered your real Excavator/Dumper inventory!)
-- ----------------------------------------------------------------------------
-- delete from public.toys;

-- 5. Preview counts AFTER wiping (everything operational should be 0)
select 'AFTER WIPE' as stage,
    (select count(*) from public.payments) as payments,
    (select count(*) from public.refunds) as refunds,
    (select count(*) from public.session_events) as session_events,
    (select count(*) from public.sessions) as sessions,
    (select count(*) from public.expenses) as expenses,
    (select count(*) from public.customers) as customers,
    (select count(*) from public.audit_logs) as audit_logs,
    (select count(*) from public.backup_logs) as backup_logs,
    (select count(*) from public.toys) as toys_kept;

commit;
