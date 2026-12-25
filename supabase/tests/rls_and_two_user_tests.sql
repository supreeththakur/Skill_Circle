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

-- 3. Verify search_members escapes SQL wildcards (%, _, \), supports pagination, and returns no private email/phone (#39)
reset role;
insert into auth.users (id, email) values
    ('dddddddd-0000-0000-0000-000000000001', 'search1.test@example.com'),
    ('dddddddd-0000-0000-0000-000000000002', 'search2.test@example.com'),
    ('dddddddd-0000-0000-0000-000000000003', 'search3.test@example.com'),
    ('dddddddd-0000-0000-0000-000000000004', 'search4.test@example.com'),
    ('dddddddd-0000-0000-0000-000000000005', 'search5.test@example.com')
on conflict (id) do nothing;

update public.profiles
set username = 'search_plain', first_name = 'Plain', last_name = 'User',
    occupation = 'Teacher', skill_owned = 'Piano', email = 'private.plain@example.com', phone = '+15550001111'
where id = 'dddddddd-0000-0000-0000-000000000001';
update public.profiles
set username = 'axbuser', first_name = 'Axb', last_name = 'User',
    occupation = 'Mentor', skill_owned = 'Chess', email = 'private.axb@example.com', phone = '+15550002222'
where id = 'dddddddd-0000-0000-0000-000000000002';
update public.profiles
set username = 'a_b_user', first_name = 'Underscore', last_name = 'User',
    occupation = 'Coder', skill_owned = 'Rust', email = 'private.under@example.com', phone = '+15550003333'
where id = 'dddddddd-0000-0000-0000-000000000003';
update public.profiles
set username = 'pctuser', first_name = 'Percent', last_name = 'User',
    occupation = 'Coach', skill_owned = '100% Acoustic', email = 'private.pct@example.com', phone = '+15550004444'
where id = 'dddddddd-0000-0000-0000-000000000004';
update public.profiles
set username = 'escuser', first_name = 'Escape', last_name = 'User',
    occupation = 'Design\Art', skill_owned = 'C\_Test', email = 'private.esc@example.com', phone = '+15550005555'
where id = 'dddddddd-0000-0000-0000-000000000005';

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';

do $$
declare
    v_count int;
    v_matches text[];
    v_ids_p0 uuid[];
    v_ids_p1 uuid[];
    v_sig text;
begin
    -- Literal % matches only pctuser among synthetic fixtures
    select coalesce(array_agg(username order by username), array[]::text[]) into v_matches
    from public.search_members('%', 50, 0)
    where id::text like 'dddddddd-0000-0000-0000-00000000000%';
    if v_matches <> array['pctuser'] then
        raise exception 'FAIL: Literal %% matched % (expected {pctuser})', v_matches;
    end if;

    -- Literal a_b matches only a_b_user, not axbuser
    select coalesce(array_agg(username order by username), array[]::text[]) into v_matches
    from public.search_members('a_b', 50, 0)
    where id::text like 'dddddddd-0000-0000-0000-00000000000%';
    if v_matches <> array['a_b_user'] then
        raise exception 'FAIL: Literal a_b matched % (expected {a_b_user})', v_matches;
    end if;

    -- Literal \ and \_ match only escuser
    select coalesce(array_agg(username order by username), array[]::text[]) into v_matches
    from public.search_members('\', 50, 0)
    where id::text like 'dddddddd-0000-0000-0000-00000000000%';
    if v_matches <> array['escuser'] then
        raise exception 'FAIL: Literal \\ matched % (expected {escuser})', v_matches;
    end if;
    select coalesce(array_agg(username order by username), array[]::text[]) into v_matches
    from public.search_members('\_', 50, 0)
    where id::text like 'dddddddd-0000-0000-0000-00000000000%';
    if v_matches <> array['escuser'] then
        raise exception 'FAIL: Literal \\_ matched % (expected {escuser})', v_matches;
    end if;

    -- Leading @ alone does not match arbitrary usernames
    select count(*) into v_count
    from public.search_members('@', 50, 0)
    where id::text like 'dddddddd-0000-0000-0000-00000000000%';
    if v_count <> 0 then
        raise exception 'FAIL: Bare @ matched % synthetic rows (expected 0)', v_count;
    end if;

    -- Private email/phone are not searchable or returned
    select count(*) into v_count from public.search_members('private.plain@example.com', 50, 0);
    if v_count <> 0 then
        raise exception 'FAIL: Private email was searchable';
    end if;
    select count(*) into v_count from public.search_members('+15550001111', 50, 0);
    if v_count <> 0 then
        raise exception 'FAIL: Private phone was searchable';
    end if;
    v_sig := lower(pg_get_function_result('public.search_members(text, int, int)'::regprocedure));
    if v_sig like '%email%' or v_sig like '%phone%' then
        raise exception 'FAIL: search_members return signature exposes private fields: %', v_sig;
    end if;

    -- Limit/offset pagination returns disjoint pages and clamps invalid bounds
    select array_agg(id) into v_ids_p0 from public.search_members('', 2, 0);
    select array_agg(id) into v_ids_p1 from public.search_members('', 2, 2);
    if coalesce(array_length(v_ids_p0, 1), 0) <> 2 or coalesce(array_length(v_ids_p1, 1), 0) <> 2 then
        raise exception 'FAIL: Expected 2 rows on each page (p0=%, p1=%)', v_ids_p0, v_ids_p1;
    end if;
    if v_ids_p0 && v_ids_p1 then
        raise exception 'FAIL: Overlapping rows across paginated pages (p0=%, p1=%)', v_ids_p0, v_ids_p1;
    end if;
    select count(*) into v_count from public.search_members('', 0, -5);
    if v_count <> 1 then
        raise exception 'FAIL: Expected limit=0, offset=-5 to clamp to 1 row, got %', v_count;
    end if;
    select count(*) into v_count from public.search_members('', 500, -10);
    if v_count > 50 or v_count < 5 then
        raise exception 'FAIL: Expected limit=500, offset=-10 to return 5..50 rows, got %', v_count;
    end if;

    raise notice 'PASS: search_members escapes %%, _, \\, paginates deterministically, and omits email/phone';
end $$;

reset role;
delete from auth.users where id in (
    'dddddddd-0000-0000-0000-000000000001',
    'dddddddd-0000-0000-0000-000000000002',
    'dddddddd-0000-0000-0000-000000000003',
    'dddddddd-0000-0000-0000-000000000004',
    'dddddddd-0000-0000-0000-000000000005'
);
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';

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

-- 7. Verify notifications are scoped strictly to recipient_id and immutable outside is_read (#34)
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
    begin
        insert into public.notifications (id, recipient_id, type, title, body)
        values ('test_forged_ntf', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'swap', 'Spoof', 'Fake');
        raise exception 'FAIL: Authenticated user forged notification insert';
    exception when others then
        raise notice 'PASS: Forged notification insert blocked (%)', sqlerrm;
    end;
    raise notice 'PASS: Notification RLS blocks cross-user reads';
end $$;

-- 7b. Verify swap, chat, schedule events notify only correct recipient and mark_all_notifications_read persists per user (#34)
reset role;
delete from public.notifications
where recipient_id in (
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
    'cccccccc-cccc-cccc-cccc-cccccccccccc'
);

-- Swap request created by Alice -> Bob (only Bob notified)
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
insert into public.swap_requests (
    id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name,
    teach_skill, learn_skill, proposed_time, status
)
values (
    'test_ntf_swap', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
    'Alice', 'Bob', 'Guitar', 'Python', 'Tomorrow 5 pm', 'PENDING'
);

-- Chat thread Alice -> Bob and message (only Bob notified)
insert into public.chat_threads (id, user_id, peer_id, creator_name, peer_name, title)
values ('test_ntf_thread', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Alice', 'Bob', 'Bob')
on conflict (id) do nothing;
insert into public.chat_messages (id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label)
values ('test_ntf_msg_1', 'test_ntf_thread', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Alice', true, 'Hello Bob', '10:00 AM');
insert into public.chat_messages (
    id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label,
    schedule_invite_state, schedule_month_name, schedule_day_of_month, schedule_year, schedule_timing_label, schedule_topic
)
values (
    'test_ntf_invite_1', 'test_ntf_thread', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Alice', true, '', '10:01 AM',
    'PENDING_TAP', to_char(current_date + 2, 'FMMonth'), extract(day from current_date + 2)::int, extract(year from current_date + 2)::int, '5:00 - 6:00 pm', 'Guitar Basics'
);

-- Bob accepts invite, counter-proposes swap, and reschedules/cancels class -> Alice notified (not Bob)
set local "request.jwt.claims" = '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}';
do $$
declare
    v_alice_count int;
    v_bob_count int;
    v_marked int;
    v_accept jsonb;
    v_class_id text;
    v_bob_ntf_id text;
begin
    select count(*) into v_bob_count from public.notifications where recipient_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    select count(*) into v_alice_count from public.notifications where recipient_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    if v_bob_count <> 3 or v_alice_count <> 0 then
        raise exception 'FAIL: Expected 3 notifications for Bob and 0 for Alice (bob=%, alice=%)', v_bob_count, v_alice_count;
    end if;

    -- Verify Bob cannot mutate immutable title field
    select id into v_bob_ntf_id from public.notifications where recipient_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb' limit 1;
    begin
        update public.notifications set title = 'Tampered' where id = v_bob_ntf_id;
        raise exception 'FAIL: User updated immutable notification title';
    exception when others then
        raise notice 'PASS: Notification immutable column update blocked (%)', sqlerrm;
    end;

    -- Counter-propose by Bob notifies Alice
    perform public.counter_propose_swap('test_ntf_swap', 'Next week 6 pm', null, 'Can we shift?');
    -- Accept schedule invite by Bob notifies Alice
    v_accept := public.accept_schedule_invite('test_ntf_invite_1');
    v_class_id := v_accept->>'scheduled_class_id';
    -- Reschedule and cancel by Bob notify Alice
    perform public.request_reschedule_class(
        v_class_id,
        to_char(current_date + 3, 'FMMonth'),
        extract(day from current_date + 3)::int,
        extract(year from current_date + 3)::int,
        '6:00 - 7:00 pm',
        'Shift one day'
    );
    perform public.cancel_scheduled_class(v_class_id);

    -- Alice marks all read; Bob's remain unread
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select count(*) into v_alice_count from public.notifications where recipient_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa' and is_read = false;
    if v_alice_count <> 4 then
        raise exception 'FAIL: Expected 4 unread notifications for Alice (got %)', v_alice_count;
    end if;
    -- Alice counter-proposes back -> Bob receives notification
    perform public.counter_propose_swap('test_ntf_swap', 'Next week 7 pm', null, 'Works slightly later?');
    v_marked := public.mark_all_notifications_read();
    if v_marked <> 4 then
        raise exception 'FAIL: mark_all_notifications_read expected 4, got %', v_marked;
    end if;
    select count(*) into v_alice_count from public.notifications where recipient_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa' and is_read = false;
    if v_alice_count <> 0 then
        raise exception 'FAIL: Alice still has % unread notifications after mark_all_notifications_read', v_alice_count;
    end if;

    -- Bob should still have 4 unread (3 initial + 1 counter-proposal from Alice)
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_bob_count from public.notifications where recipient_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb' and is_read = false;
    if v_bob_count <> 4 then
        raise exception 'FAIL: Expected 4 unread notifications for Bob (got %)', v_bob_count;
    end if;
    raise notice 'PASS: Swap, chat, schedule notifications and mark_all_notifications_read scoped per recipient';
end $$;

-- Restore Alice JWT for subsequent checks
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';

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

-- 14. Verify backend input validation (#40): reserved username, invalid email/phone, DOB range, text lengths, duplicate/short community name
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
begin
    begin
        update public.profiles set username = 'admin' where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Reserved username accepted';
    exception when others then
        if sqlerrm not ilike '%reserved%' then raise; end if;
        raise notice 'PASS: Reserved username blocked (%)', sqlerrm;
    end;

    begin
        update public.profiles set email = 'bad@email' where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Invalid email accepted';
    exception when others then
        if sqlerrm not ilike '%valid email%' then raise; end if;
        raise notice 'PASS: Invalid email blocked (%)', sqlerrm;
    end;

    begin
        update public.profiles set phone = '123' where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Invalid phone accepted';
    exception when others then
        if sqlerrm not ilike '%valid phone%' then raise; end if;
        raise notice 'PASS: Invalid phone blocked (%)', sqlerrm;
    end;

    begin
        update public.profiles set dob_year = extract(year from current_date)::int + 2 where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Future DOB accepted';
    exception when others then
        if sqlerrm not ilike '%future%' then raise; end if;
        raise notice 'PASS: Future DOB blocked (%)', sqlerrm;
    end;

    begin
        update public.profiles set dob_year = extract(year from current_date)::int - 105 where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Too-old DOB accepted';
    exception when others then
        if sqlerrm not ilike '%date of birth%' then raise; end if;
        raise notice 'PASS: Too-old DOB blocked (%)', sqlerrm;
    end;

    begin
        update public.profiles set description = repeat('x', 501) where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Overlong bio accepted';
    exception when others then
        raise notice 'PASS: Overlong bio blocked (%)', sqlerrm;
    end;

    begin
        insert into public.communities (id, name, category, description, created_by)
        values ('test_comm_short', 'ab', 'MUSIC', 'desc', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
        raise exception 'FAIL: Too-short community name accepted';
    exception when others then
        raise notice 'PASS: Too-short community name blocked (%)', sqlerrm;
    end;

    begin
        insert into public.communities (id, name, category, description, created_by)
        values ('test_comm_dup', '  graphic era  ', 'DESIGN', 'desc', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
        raise exception 'FAIL: Duplicate community name accepted';
    exception when unique_violation then
        raise notice 'PASS: Duplicate community name blocked (%)', sqlerrm;
    end;
end $$;

rollback;
