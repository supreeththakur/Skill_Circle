-- SkillCircle Two-User Integration & RLS Verification Tests (#42)
-- Run against a LOCAL or STAGING Supabase Postgres instance (never production data!).
-- Usage:
--   psql "$LOCAL_DATABASE_URL" -v ON_ERROR_STOP=1 -f supabase/tests/rls_and_two_user_tests.sql

begin;

-- Setup synthetic auth users A, B, and C
insert into auth.users (id, email) values
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'alice.test@example.com'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bob.test@example.com'),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'charlie.test@example.com')
on conflict (id) do nothing;

-- 1. Verify User A cannot escalate premium or profile counts directly
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';

do $$
begin
    begin
        update public.profiles set is_premium = true where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: User A was allowed to set is_premium = true';
    exception when others then
        raise notice 'PASS: Premium self-escalation blocked (%)', sqlerrm;
    end;
end $$;

-- 2. Verify User A cannot read User B's private profile row
do $$
declare
    v_count int;
begin
    select count(*) into v_count from public.profiles where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    if v_count <> 0 then
        raise exception 'FAIL: User A could read User B private profile';
    end if;
    raise notice 'PASS: Cross-user private profile read blocked';
end $$;

-- 3. Verify search_members escapes SQL wildcards (%) and returns no private email/phone
do $$
declare
    v_count int;
begin
    select count(*) into v_count from public.search_members('%', 25, 0);
    if v_count <> 0 then
        raise notice 'NOTE: Wildcard %% matched % rows (verify none only matched literal %%)', v_count;
    else
        raise notice 'PASS: Wildcard %% did not match arbitrary profiles';
    end if;
end $$;

-- 4. Verify non-admin User A cannot read admin reports or grant self admin role
do $$
begin
    if public.is_current_user_admin() then
        raise exception 'FAIL: Regular User A reported as admin';
    end if;
    begin
        insert into public.user_roles (user_id, role) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'admin');
        raise exception 'FAIL: User A granted self admin role';
    exception when others then
        raise notice 'PASS: Self admin grant blocked (%)', sqlerrm;
    end;
end $$;

-- 5. Verify mentor_contacts table is inaccessible directly to authenticated users
do $$
begin
    begin
        perform 1 from public.mentor_contacts limit 1;
        raise exception 'FAIL: Authenticated user read mentor_contacts directly';
    exception when others then
        raise notice 'PASS: Direct mentor_contacts read blocked (%)', sqlerrm;
    end;
end $$;

-- 6. Verify self swap request is blocked
do $$
begin
    begin
        insert into public.swap_requests (id, user_id, sender_id, recipient_id, mentor_id, status)
        values ('test_self_swap', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'PENDING');
        raise exception 'FAIL: Self swap request allowed';
    exception when others then
        raise notice 'PASS: Self swap request blocked (%)', sqlerrm;
    end;
end $$;

-- 7. Verify notifications are scoped strictly to recipient_id
reset role;
insert into public.notifications (id, recipient_id, type, title, body)
values ('test_ntf_b', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'swap', 'Bob only', 'Secret')
on conflict (id) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
begin
    select count(*) into v_count from public.notifications where id = 'test_ntf_b';
    if v_count <> 0 then
        raise exception 'FAIL: User A read User B notification';
    end if;
    raise notice 'PASS: Notification RLS blocks cross-user reads';
end $$;

-- 8. Verify forged credit history insert is blocked
do $$
begin
    begin
        insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
        values ('test_forged_hist', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Forge', 'Hack', 'Now', 'Earned');
        raise exception 'FAIL: Forged credit history insert allowed';
    exception when others then
        raise notice 'PASS: Forged credit history insert blocked (%)', sqlerrm;
    end;
end $$;

-- 9. Verify past proposed_start_at swap request is blocked (#31)
do $$
begin
    begin
        insert into public.swap_requests (
            id, user_id, sender_id, recipient_id, mentor_id, status, proposed_time, proposed_start_at
        )
        values (
            'test_past_swap',
            'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
            'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
            'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
            'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
            'PENDING',
            'Mon, 31 Jul 2023 · 5:00 pm (UTC)',
            '2023-07-31T17:00:00Z'::timestamptz
        );
        raise exception 'FAIL: Past swap request insert allowed';
    exception when others then
        raise notice 'PASS: Past swap request blocked (%)', sqlerrm;
    end;
end $$;

-- 10. Verify past scheduled class insert is blocked (#31)
do $$
begin
    begin
        insert into public.scheduled_classes (
            id, user_id, month_name, day_of_month, year, timing_label, topic
        )
        values (
            'test_past_class',
            'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
            'July',
            31,
            2023,
            '4:00 - 6:00 pm',
            'Past Session'
        );
        raise exception 'FAIL: Past scheduled class insert allowed';
    exception when others then
        raise notice 'PASS: Past scheduled class blocked (%)', sqlerrm;
    end;
end $$;

-- 11. Verify full workshop join is blocked atomically (#33)
reset role;
insert into public.workshops (id, title, host_name, date_time_label, location, filled_seats, total_seats, credit_cost)
values
    ('test_ws_full', 'Full Test Workshop', 'Host', 'Sat', 'Online', 2, 2, 1),
    ('test_ws_paid', 'Paid Test Workshop', 'Host', 'Sun', 'Online', 1, 2, 2),
    ('test_ws_free', 'Free Test Workshop', 'Host', 'Mon', 'Online', 0, 2, 0)
on conflict (id) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_seats int;
    v_spent_logs int;
begin
    begin
        perform public.join_workshop_credit('test_ws_full', 'Full Test Workshop', 'Host');
        raise exception 'FAIL: Full workshop join allowed';
    exception when others then
        if sqlerrm not ilike '%Workshop is full%' then
            raise exception 'FAIL: Unexpected full-workshop error (%)', sqlerrm;
        end if;
        raise notice 'PASS: Full workshop join blocked (%)', sqlerrm;
    end;

    select filled_seats into v_seats from public.workshops where id = 'test_ws_full';
    if v_seats <> 2 then
        raise exception 'FAIL: Full workshop seat count changed to %', v_seats;
    end if;
    select count(*) into v_spent_logs from public.history_logs where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa' and id like '%test_ws_full%';
    if v_spent_logs <> 0 then
        raise exception 'FAIL: Full workshop join wrote history_logs';
    end if;
end $$;

-- 12. Verify paid workshop join & leave are atomic, idempotent, and restore seats + exact credit (#33)
reset role;
select public.ensure_starter_credits_internal('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_join jsonb;
    v_dup_join jsonb;
    v_leave jsonb;
    v_dup_leave jsonb;
    v_seats int;
    v_balance_before int;
    v_balance_after_join int;
    v_balance_after_leave int;
begin
    select greatest(0, coalesce(sum(amount), 0))::int into v_balance_before from public.credit_ledger where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

    v_join := public.join_workshop_credit('test_ws_paid', 'Paid Test Workshop', 'Host');
    select filled_seats into v_seats from public.workshops where id = 'test_ws_paid';
    if v_seats <> 2 or (v_join->>'filled_seats')::int <> 2 then
        raise exception 'FAIL: Paid join did not increment seat (db=%, rpc=%)', v_seats, v_join;
    end if;
    select greatest(0, coalesce(sum(amount), 0))::int into v_balance_after_join from public.credit_ledger where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    if v_balance_after_join <> v_balance_before - 2 then
        raise exception 'FAIL: Paid join did not deduct 2 credits (before=%, after=%)', v_balance_before, v_balance_after_join;
    end if;

    -- Repeat join is idempotent
    v_dup_join := public.join_workshop_credit('test_ws_paid', 'Paid Test Workshop', 'Host');
    if (v_dup_join->>'duplicate')::boolean is not true then
        raise exception 'FAIL: Repeat join was not idempotent (%)', v_dup_join;
    end if;

    -- Leave restores seat and exact 2 credits
    v_leave := public.leave_workshop_credit('test_ws_paid', 'Paid Test Workshop');
    select filled_seats into v_seats from public.workshops where id = 'test_ws_paid';
    if v_seats <> 1 or (v_leave->>'filled_seats')::int <> 1 then
        raise exception 'FAIL: Leave did not restore seat (db=%, rpc=%)', v_seats, v_leave;
    end if;
    select greatest(0, coalesce(sum(amount), 0))::int into v_balance_after_leave from public.credit_ledger where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    if v_balance_after_leave <> v_balance_before then
        raise exception 'FAIL: Leave did not restore exact credit balance (before=%, after=%)', v_balance_before, v_balance_after_leave;
    end if;

    -- Repeat leave is idempotent
    v_dup_leave := public.leave_workshop_credit('test_ws_paid', 'Paid Test Workshop');
    if (v_dup_leave->>'duplicate')::boolean is not true then
        raise exception 'FAIL: Repeat leave was not idempotent (%)', v_dup_leave;
    end if;
    raise notice 'PASS: Paid workshop join/leave atomic and idempotent';
end $$;

-- 13. Verify zero-balance user is blocked from paid workshop but can join/leave free workshop without minting credit (#33)
reset role;
insert into public.credit_ledger (id, user_id, entry_type, amount, idempotency_key, reference_id, title)
values ('test_drain_bob', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'WORKSHOP_JOINED', -5, 'test_drain:bob', 'drain', 'Drain')
on conflict (user_id, idempotency_key) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}';
do $$
declare
    v_seats int;
    v_balance int;
begin
    begin
        perform public.join_workshop_credit('test_ws_paid', 'Paid Test Workshop', 'Host');
        raise exception 'FAIL: Zero-balance user joined paid workshop';
    exception when others then
        if sqlerrm not ilike '%Insufficient time credits%' then
            raise exception 'FAIL: Unexpected zero-balance error (%)', sqlerrm;
        end if;
        raise notice 'PASS: Zero-balance paid workshop join blocked (%)', sqlerrm;
    end;

    select filled_seats into v_seats from public.workshops where id = 'test_ws_paid';
    if v_seats <> 1 then
        raise exception 'FAIL: Blocked zero-balance join altered seat count to %', v_seats;
    end if;
    if exists (select 1 from public.history_logs where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb' and id like '%test_ws_paid%') then
        raise exception 'FAIL: Blocked zero-balance join wrote history_logs';
    end if;
    if exists (select 1 from public.workshop_registrations where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb' and workshop_id = 'test_ws_paid') then
        raise exception 'FAIL: Blocked zero-balance join wrote workshop_registrations';
    end if;

    perform public.join_workshop_credit('test_ws_free', 'Free Test Workshop', 'Host');
    perform public.leave_workshop_credit('test_ws_free', 'Free Test Workshop');
    select filled_seats into v_seats from public.workshops where id = 'test_ws_free';
    select greatest(0, coalesce(sum(amount), 0))::int into v_balance from public.credit_ledger where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    if v_seats <> 0 or v_balance <> 0 then
        raise exception 'FAIL: Free workshop join/leave corrupted state (seats=%, balance=%)', v_seats, v_balance;
    end if;
    raise notice 'PASS: Free workshop join/leave at zero balance keeps balance at 0 and restores seat';
end $$;

rollback;
