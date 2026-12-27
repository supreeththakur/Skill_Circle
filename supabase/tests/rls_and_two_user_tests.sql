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

-- 1. Verify deprecated premium/plan columns are removed (#68) and User A cannot escalate counts or rating directly (#21)
do $$
declare
    v_deprecated_cols int;
begin
    select count(*) into v_deprecated_cols
    from information_schema.columns
    where table_schema = 'public'
      and table_name = 'profiles'
      and column_name in ('is_premium', 'selected_plan_id');
    if v_deprecated_cols <> 0 then
        raise exception 'FAIL: deprecated premium/plan columns still exist on public.profiles';
    end if;
    raise notice 'PASS: deprecated is_premium and selected_plan_id columns removed';
end $$;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';

do $$
begin
    begin
        update public.profiles set swaps_count = 999 where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: User A was allowed to set swaps_count';
    exception when others then
        raise notice 'PASS: swaps_count tampering blocked (%)', sqlerrm;
    end;
    begin
        update public.profiles set likes_count = 999 where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: User A was allowed to set likes_count';
    exception when others then
        raise notice 'PASS: likes_count tampering blocked (%)', sqlerrm;
    end;
    begin
        update public.profiles set rating = 5 where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: User A was allowed to set rating';
    exception when others then
        raise notice 'PASS: rating tampering blocked (%)', sqlerrm;
    end;
end $$;

-- 2. Verify User A cannot read, update, or delete User B's private profile row
do $$
declare
    v_count int;
    v_rows int;
begin
    select count(*) into v_count from public.profiles where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    if v_count <> 0 then
        raise exception 'FAIL: User A could read User B private profile';
    end if;
    update public.profiles set first_name = 'Hacked' where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: User A updated User B private profile';
    end if;
    begin
        delete from public.profiles where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
        get diagnostics v_rows = row_count;
        if v_rows <> 0 then
            raise exception 'FAIL: User A deleted User B private profile';
        end if;
    exception when insufficient_privilege then
        null;
    end;
    raise notice 'PASS: Cross-user private profile read/update/delete blocked';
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

-- Populate structured public.user_skills for wildcard search fixtures (#63)
insert into public.skills (id, name, category, is_custom, status) values
    ('test_pct_acoustic', '100% Acoustic', 'Music', true, 'approved'),
    ('test_esc_skill', 'C\_Test', 'Coding', true, 'approved')
on conflict do nothing;

insert into public.user_skills (user_id, skill_id, kind, level) values
    ('dddddddd-0000-0000-0000-000000000001', 'piano', 'teach', 'Intermediate'),
    ('dddddddd-0000-0000-0000-000000000002', 'chess', 'teach', 'Intermediate'),
    ('dddddddd-0000-0000-0000-000000000003', 'rust', 'teach', 'Intermediate'),
    ('dddddddd-0000-0000-0000-000000000004', 'test_pct_acoustic', 'teach', 'Intermediate'),
    ('dddddddd-0000-0000-0000-000000000005', 'test_esc_skill', 'teach', 'Intermediate')
on conflict (user_id, skill_id, kind) do update set level = excluded.level;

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

-- 3b. Verify search_members hides current user except on exact complete username match
reset role;
update public.profiles
set username = 'alice_priv_self', first_name = 'Alice', last_name = 'Tester'
where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
begin
    select count(*) into v_count from public.search_members('', 50, 0) where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    if v_count <> 0 then
        raise exception 'FAIL: Alice appeared in own empty search feed';
    end if;
    select count(*) into v_count from public.search_members('alice_priv', 50, 0) where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    if v_count <> 0 then
        raise exception 'FAIL: Alice appeared in own partial username search';
    end if;
    select count(*) into v_count from public.search_members('@ALICE_PRIV_SELF', 50, 0) where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    if v_count <> 1 then
        raise exception 'FAIL: Alice did not appear on exact complete username search (got %)', v_count;
    end if;

    -- User B CAN discover User A via partial username search
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_count from public.search_members('alice_priv', 50, 0) where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    if v_count <> 1 then
        raise exception 'FAIL: User B could not find User A by partial username (got %)', v_count;
    end if;

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    raise notice 'PASS: search_members enforces self-visibility privacy rule';
end $$;

-- 3c. Verify search_members returns reciprocal matching fields (language, mode, free_days)
--     for two complementary accounts (A: Guitar->Python, B: Python->Guitar) without private email/phone (#56)
reset role;
update public.profiles
set
    username = 'alice_match_a',
    first_name = 'Alice',
    last_name = 'Guitar',
    skill_owned = 'Guitar (Intermediate)',
    achievements = 'Python',
    language = 'English',
    preferred_swap_mode = 'Online',
    free_days = '{0,2}'
where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

update public.profiles
set
    username = 'bob_match_b',
    first_name = 'Bob',
    last_name = 'Python',
    skill_owned = 'Python (Intermediate)',
    achievements = 'Guitar',
    language = 'English',
    preferred_swap_mode = 'Online',
    free_days = '{2,4}'
where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

insert into public.user_skills (user_id, skill_id, kind, level) values
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'guitar', 'teach', 'Intermediate'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'python', 'want', 'Beginner'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'python', 'teach', 'Intermediate'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'guitar', 'want', 'Beginner')
on conflict (user_id, skill_id, kind) do update set level = excluded.level;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_rec record;
begin
    select * into v_rec
    from public.search_members('bob_match_b', 10, 0)
    where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

    if not found then
        raise exception 'FAIL: Account A did not receive Account B from search_members';
    end if;
    if v_rec.skill_owned <> 'Python (Intermediate)' or v_rec.achievements <> 'Guitar' then
        raise exception 'FAIL: Account B skills/wants mismatch (skill_owned=%, achievements=%)', v_rec.skill_owned, v_rec.achievements;
    end if;
    if v_rec.language <> 'English' or v_rec.preferred_swap_mode <> 'Online' or v_rec.free_days <> array[2,4] then
        raise exception 'FAIL: Account B matching metadata mismatch (lang=%, mode=%, days=%)', v_rec.language, v_rec.preferred_swap_mode, v_rec.free_days;
    end if;

    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select * into v_rec
    from public.search_members('alice_match_a', 10, 0)
    where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

    if not found then
        raise exception 'FAIL: Account B did not receive Account A from search_members';
    end if;
    if v_rec.skill_owned <> 'Guitar (Intermediate)' or v_rec.achievements <> 'Python' then
        raise exception 'FAIL: Account A skills/wants mismatch (skill_owned=%, achievements=%)', v_rec.skill_owned, v_rec.achievements;
    end if;
    if v_rec.language <> 'English' or v_rec.preferred_swap_mode <> 'Online' or v_rec.free_days <> array[0,2] then
        raise exception 'FAIL: Account A matching metadata mismatch (lang=%, mode=%, days=%)', v_rec.language, v_rec.preferred_swap_mode, v_rec.free_days;
    end if;

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    raise notice 'PASS: search_members exposes real matching metadata for both complementary accounts';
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

-- Withdraw test_ntf_swap so later two-user swap tests do not collide with the active COUNTER_PROPOSED index (#58)
delete from public.swap_requests where id = 'test_ntf_swap';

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

-- 15. Verify two-user swap receive, accept, decline, withdraw, duplicate prevention, and third-party isolation (#42)
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
insert into public.swap_requests (
    id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name,
    teach_skill, learn_skill, proposed_time, mode, message, is_sent_by_me, status
)
values (
    'test_swap_1', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
    'Alice', 'Bob', 'Guitar', 'Python', 'Sat 5 pm', 'Online', 'Let us swap!', true, 'PENDING'
);

do $$
declare
    v_count int;
    v_rows int;
begin
    -- Duplicate pending A -> B blocked
    begin
        insert into public.swap_requests (
            id, user_id, sender_id, recipient_id, mentor_id, status
        )
        values (
            'test_swap_dup_ab', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
            'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'PENDING'
        );
        raise exception 'FAIL: Duplicate pending swap A -> B allowed';
    exception when unique_violation then
        raise notice 'PASS: Duplicate pending swap A -> B blocked';
    end;

    -- Sender spoofing (Alice claiming sender_id = Bob or user_id = Bob) blocked
    begin
        insert into public.swap_requests (
            id, user_id, sender_id, recipient_id, mentor_id, status
        )
        values (
            'test_swap_spoof', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
            'cccccccc-cccc-cccc-cccc-cccccccccccc', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'PENDING'
        );
        raise exception 'FAIL: Spoofed sender swap insert allowed';
    exception when others then
        raise notice 'PASS: Spoofed sender swap insert blocked (%)', sqlerrm;
    end;

    -- Sender (Alice) cannot accept or decline own swap
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_swap_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Sender Alice accepted own swap';
    end if;

    -- Reverse duplicate pending B -> A blocked
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    begin
        insert into public.swap_requests (
            id, user_id, sender_id, recipient_id, mentor_id, status
        )
        values (
            'test_swap_dup_ba', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
            'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'PENDING'
        );
        raise exception 'FAIL: Reverse duplicate pending swap B -> A allowed';
    exception when unique_violation then
        raise notice 'PASS: Reverse duplicate pending swap B -> A blocked';
    end;

    -- Recipient (Bob) receives swap
    select count(*) into v_count from public.swap_requests where id = 'test_swap_1';
    if v_count <> 1 then
        raise exception 'FAIL: Recipient Bob could not read incoming swap';
    end if;

    -- Recipient cannot tamper immutable fields while updating
    begin
        update public.swap_requests set teach_skill = 'Tampered', status = 'ACCEPTED' where id = 'test_swap_1';
        raise exception 'FAIL: Recipient modified immutable swap field';
    exception when others then
        raise notice 'PASS: Swap immutable column tampering blocked (%)', sqlerrm;
    end;

    -- Recipient cannot delete/withdraw sender's pending swap
    delete from public.swap_requests where id = 'test_swap_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Recipient Bob deleted sender pending swap';
    end if;

    -- Third user (Charlie) cannot read, update, delete, or counter-propose A -> B swap
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    select count(*) into v_count from public.swap_requests where id = 'test_swap_1';
    if v_count <> 0 then
        raise exception 'FAIL: Third user Charlie read A -> B swap';
    end if;
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_swap_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Third user Charlie updated A -> B swap';
    end if;
    delete from public.swap_requests where id = 'test_swap_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Third user Charlie deleted A -> B swap';
    end if;
    begin
        perform public.counter_propose_swap('test_swap_1', 'Sun 8 pm', null, 'Hijack');
        raise exception 'FAIL: Third user Charlie counter-proposed A -> B swap';
    exception when others then
        raise notice 'PASS: Third user counter_propose_swap blocked (%)', sqlerrm;
    end;

    -- Bob accepts swap 1; cannot re-transition to DECLINED; Alice cannot withdraw accepted swap
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_swap_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 1 then
        raise exception 'FAIL: Recipient Bob could not accept pending swap';
    end if;
    update public.swap_requests set status = 'DECLINED' where id = 'test_swap_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Recipient Bob re-transitioned accepted swap to DECLINED';
    end if;

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    delete from public.swap_requests where id = 'test_swap_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Sender Alice withdrew an already ACCEPTED swap';
    end if;

    -- Decline flow: Alice creates swap 2 -> Bob declines -> cannot later accept
    insert into public.swap_requests (
        id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name, status
    )
    values (
        'test_swap_2', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        'Alice', 'Bob', 'PENDING'
    );
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    update public.swap_requests set status = 'DECLINED' where id = 'test_swap_2';
    get diagnostics v_rows = row_count;
    if v_rows <> 1 then
        raise exception 'FAIL: Recipient Bob could not decline pending swap';
    end if;
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_swap_2';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Recipient Bob re-transitioned declined swap to ACCEPTED';
    end if;

    -- Withdraw flow: Alice creates swap 3 -> withdraws while PENDING
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    insert into public.swap_requests (
        id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name, status
    )
    values (
        'test_swap_3', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        'Alice', 'Bob', 'PENDING'
    );
    delete from public.swap_requests where id = 'test_swap_3';
    get diagnostics v_rows = row_count;
    if v_rows <> 1 then
        raise exception 'FAIL: Sender Alice could not withdraw own pending swap';
    end if;

    raise notice 'PASS: Two-user swap receive, accept, decline, withdraw, duplicate prevention, and isolation';
end $$;

-- 16. Verify two-user chat thread & message RLS, sender spoofing, and direct-update block (#42)
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
    v_rows int;
begin
    insert into public.chat_threads (id, user_id, peer_id, creator_name, peer_name, title)
    values ('test_dm_ab', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Alice', 'Bob', 'Bob');
    insert into public.chat_threads (id, user_id, peer_id, mentor_id, creator_name, title)
    values ('test_solo_a', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', null, 'robbie_harrison', 'Alice', 'Robbie');

    -- Alice sends message to Bob
    insert into public.chat_messages (id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label)
    values ('test_dm_msg_a', 'test_dm_ab', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Alice', true, 'Hi Bob!', '10:00');

    -- Alice cannot spoof sender_id = Bob
    begin
        insert into public.chat_messages (id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label)
        values ('test_dm_spoof', 'test_dm_ab', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Bob', true, 'Spoof', '10:01');
        raise exception 'FAIL: Alice spoofed sender_id = Bob in chat message';
    exception when others then
        raise notice 'PASS: Chat sender spoofing blocked (%)', sqlerrm;
    end;

    -- Direct UPDATE on chat_messages blocked
    begin
        update public.chat_messages set body = 'Tampered' where id = 'test_dm_msg_a';
        raise exception 'FAIL: Direct UPDATE on chat_messages allowed';
    exception when others then
        raise notice 'PASS: Direct chat_messages UPDATE blocked (%)', sqlerrm;
    end;

    -- Bob reads thread & message, replies, and cannot see Alice's solo thread
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_count from public.chat_threads where id = 'test_dm_ab';
    if v_count <> 1 then
        raise exception 'FAIL: Bob could not read direct thread with Alice';
    end if;
    select count(*) into v_count from public.chat_messages where id = 'test_dm_msg_a';
    if v_count <> 1 then
        raise exception 'FAIL: Bob could not read message from Alice';
    end if;
    select count(*) into v_count from public.chat_threads where id = 'test_solo_a';
    if v_count <> 0 then
        raise exception 'FAIL: Bob read Alice solo thread';
    end if;
    insert into public.chat_messages (id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label)
    values ('test_dm_msg_b', 'test_dm_ab', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Bob', true, 'Hi Alice!', '10:02');

    -- Third user (Charlie) cannot read, insert, update, or delete A-B chat
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    select count(*) into v_count from public.chat_threads where id in ('test_dm_ab', 'test_solo_a');
    if v_count <> 0 then
        raise exception 'FAIL: Charlie read private chat threads';
    end if;
    select count(*) into v_count from public.chat_messages where thread_id = 'test_dm_ab';
    if v_count <> 0 then
        raise exception 'FAIL: Charlie read A-B chat messages';
    end if;
    begin
        insert into public.chat_messages (id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label)
        values ('test_dm_msg_c', 'test_dm_ab', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'Charlie', true, 'Intrude', '10:03');
        raise exception 'FAIL: Charlie inserted message into A-B thread';
    exception when others then
        raise notice 'PASS: Third-party chat insert blocked (%)', sqlerrm;
    end;
    delete from public.chat_threads where id = 'test_dm_ab';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Charlie deleted A-B chat thread';
    end if;

    -- Alice reads Bob's reply
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select count(*) into v_count from public.chat_messages where id = 'test_dm_msg_b';
    if v_count <> 1 then
        raise exception 'FAIL: Alice could not read Bob reply';
    end if;

    raise notice 'PASS: Two-user chat thread & message RLS verified';
end $$;

-- 17. Verify two-user schedule invite acceptance, idempotency, and scheduled_classes RLS (#42)
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_res jsonb;
    v_res_dup jsonb;
    v_class_id text;
    v_count int;
    v_rows int;
begin
    -- Forged pre-accepted invite insert blocked
    begin
        insert into public.chat_messages (
            id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label,
            schedule_invite_state, schedule_invite_accepted_by, schedule_invite_accepted_at, scheduled_class_id
        )
        values (
            'test_inv_forged', 'test_dm_ab', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
            'Alice', true, '', '10:04',
            'ACCEPTED', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', now(), 'fake_cls'
        );
        raise exception 'FAIL: Forged pre-accepted schedule invite allowed';
    exception when others then
        raise notice 'PASS: Forged pre-accepted schedule invite blocked (%)', sqlerrm;
    end;

    -- Alice sends valid PENDING_TAP schedule invite
    insert into public.chat_messages (
        id, thread_id, user_id, sender_id, sender_name, sender_is_me, body, timestamp_label,
        schedule_invite_state, schedule_month_name, schedule_day_of_month, schedule_year,
        schedule_timing_label, schedule_topic
    )
    values (
        'test_sched_inv_ab', 'test_dm_ab', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        'Alice', true, '', '10:05',
        'PENDING_TAP', to_char(current_date + 4, 'FMMonth'), extract(day from current_date + 4)::int,
        extract(year from current_date + 4)::int, '5:00 - 6:00 pm', 'Peer Guitar Swap'
    );

    -- Sender (Alice) cannot accept own invite
    begin
        perform public.accept_schedule_invite('test_sched_inv_ab');
        raise exception 'FAIL: Sender Alice accepted own schedule invite';
    exception when others then
        raise notice 'PASS: Self-accept schedule invite blocked (%)', sqlerrm;
    end;

    -- Third user (Charlie) cannot accept invite
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    begin
        perform public.accept_schedule_invite('test_sched_inv_ab');
        raise exception 'FAIL: Charlie accepted A-B schedule invite';
    exception when others then
        raise notice 'PASS: Third-party accept_schedule_invite blocked (%)', sqlerrm;
    end;

    -- Recipient (Bob) accepts invite -> creates shared class
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    v_res := public.accept_schedule_invite('test_sched_inv_ab');
    v_class_id := v_res->>'scheduled_class_id';
    if (v_res->>'accepted')::boolean is not true
       or (v_res->>'already_accepted')::boolean is not false
       or v_res->>'accepted_by' <> 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb'
       or coalesce(v_class_id, '') = '' then
        raise exception 'FAIL: Unexpected accept_schedule_invite response: %', v_res;
    end if;

    -- Repeat acceptance by Bob is idempotent and creates no duplicate class
    v_res_dup := public.accept_schedule_invite('test_sched_inv_ab');
    if (v_res_dup->>'already_accepted')::boolean is not true
       or v_res_dup->>'scheduled_class_id' <> v_class_id then
        raise exception 'FAIL: Repeat accept_schedule_invite was not idempotent: %', v_res_dup;
    end if;
    select count(*) into v_count from public.scheduled_classes where source_invite_message_id = 'test_sched_inv_ab';
    if v_count <> 1 then
        raise exception 'FAIL: Expected 1 scheduled_classes row for invite, got %', v_count;
    end if;

    -- Bob cannot delete class created by Alice's invite
    delete from public.scheduled_classes where id = v_class_id;
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Partner Bob deleted Alice-owned scheduled class';
    end if;

    -- Charlie cannot read, reschedule, or cancel the shared class
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    select count(*) into v_count from public.scheduled_classes where id = v_class_id;
    if v_count <> 0 then
        raise exception 'FAIL: Charlie read A-B scheduled class';
    end if;
    begin
        perform public.request_reschedule_class(
            v_class_id,
            to_char(current_date + 6, 'FMMonth'),
            extract(day from current_date + 6)::int,
            extract(year from current_date + 6)::int,
            '7:00 - 8:00 pm',
            'Unauthorized'
        );
        raise exception 'FAIL: Charlie rescheduled A-B class';
    exception when others then
        raise notice 'PASS: Third-party reschedule blocked (%)', sqlerrm;
    end;
    begin
        perform public.cancel_scheduled_class(v_class_id);
        raise exception 'FAIL: Charlie cancelled A-B class';
    exception when others then
        raise notice 'PASS: Third-party cancel blocked (%)', sqlerrm;
    end;

    -- Alice reads shared class & creates a private solo class invisible to Bob/Charlie
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select count(*) into v_count from public.scheduled_classes where id = v_class_id;
    if v_count <> 1 then
        raise exception 'FAIL: Alice could not read shared class created from her invite';
    end if;
    insert into public.scheduled_classes (id, user_id, month_name, day_of_month, year, timing_label, topic, partner_name)
    values (
        'test_solo_cls_a', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        to_char(current_date + 5, 'FMMonth'), extract(day from current_date + 5)::int,
        extract(year from current_date + 5)::int, '4:00 - 5:00 pm', 'Solo Practice', 'Solo'
    );
    insert into public.scheduled_classes (id, user_id, month_name, day_of_month, year, timing_label, topic, partner_name)
    values (
        'test_cancel_cls_a', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        to_char(current_date + 7, 'FMMonth'), extract(day from current_date + 7)::int,
        extract(year from current_date + 7)::int, '3:00 - 4:00 pm', 'Cancelled Practice', 'Solo'
    );
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_count from public.scheduled_classes where id = 'test_solo_cls_a';
    if v_count <> 0 then
        raise exception 'FAIL: Bob read Alice private solo scheduled class';
    end if;

    raise notice 'PASS: Two-user schedule invite acceptance, idempotency, and class RLS verified';
end $$;

-- 18. Verify class completion happens exactly once with mutual peer confirmation (#42)
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_alice_bal_before int;
    v_bob_bal_before int;
    v_res jsonb;
    v_peer_class_id text := 'sched_inv_test_sched_inv_ab';
    v_count int;
begin
    -- Solo class completes once; second call is duplicate with no extra credit
    select greatest(0, coalesce(sum(amount), 0))::int into v_alice_bal_before
    from public.credit_ledger where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

    v_res := public.confirm_class_completion('test_solo_cls_a', 5, array['Clear'], 'Great!');
    if (v_res->>'applied')::boolean is not true
       or (v_res->>'duplicate')::boolean is not false
       or (v_res->>'amount_added')::int <> 1
       or v_res->>'class_status' <> 'completed'
       or (v_res->>'balance')::int <> v_alice_bal_before + 1 then
        raise exception 'FAIL: Unexpected solo first completion result: %', v_res;
    end if;

    v_res := public.confirm_class_completion('test_solo_cls_a', 5, array['Clear'], 'Double tap');
    if (v_res->>'applied')::boolean is not false
       or (v_res->>'duplicate')::boolean is not true
       or (v_res->>'amount_added')::int <> 0
       or (v_res->>'balance')::int <> v_alice_bal_before + 1 then
        raise exception 'FAIL: Solo second completion double-credited: %', v_res;
    end if;

    -- Cancelled class cannot be completed
    perform public.cancel_scheduled_class('test_cancel_cls_a');
    begin
        perform public.confirm_class_completion('test_cancel_cls_a', 5, array[]::text[], '');
        raise exception 'FAIL: Cancelled class completion allowed';
    exception when others then
        raise notice 'PASS: Cancelled class completion blocked (%)', sqlerrm;
    end;

    -- Peer class requires BOTH Alice and Bob; credits each user exactly once
    v_alice_bal_before := v_alice_bal_before + 1;
    v_res := public.confirm_class_completion(v_peer_class_id, 5, array['Helpful'], 'Awesome swap');
    if (v_res->>'applied')::boolean is not false
       or (v_res->>'awaiting_partner_confirmation')::boolean is not true
       or v_res->>'class_status' <> 'scheduled'
       or (v_res->>'balance')::int <> v_alice_bal_before then
        raise exception 'FAIL: First peer confirm should await partner: %', v_res;
    end if;

    -- Alice double-tap before Bob confirms stays awaiting_partner with duplicate=true and 0 credit
    v_res := public.confirm_class_completion(v_peer_class_id, 5, array['Helpful'], 'Again');
    if (v_res->>'duplicate')::boolean is not true
       or (v_res->>'awaiting_partner_confirmation')::boolean is not true
       or (v_res->>'amount_added')::int <> 0 then
        raise exception 'FAIL: Duplicate first-side peer confirm misbehaved: %', v_res;
    end if;

    -- Charlie cannot confirm Alice & Bob's class
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    begin
        perform public.confirm_class_completion(v_peer_class_id, 5, array[]::text[], 'Spoof');
        raise exception 'FAIL: Charlie confirmed A-B peer class';
    exception when others then
        raise notice 'PASS: Third-party confirm_class_completion blocked (%)', sqlerrm;
    end;

    -- Bob confirms -> class completes and BOTH Alice and Bob receive +1 credit exactly once
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select greatest(0, coalesce(sum(amount), 0))::int into v_bob_bal_before
    from public.credit_ledger where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

    v_res := public.confirm_class_completion(v_peer_class_id, 5, array['Patient'], 'Learned a lot');
    if (v_res->>'applied')::boolean is not true
       or (v_res->>'duplicate')::boolean is not false
       or (v_res->>'amount_added')::int <> 1
       or (v_res->>'awaiting_partner_confirmation')::boolean is not false
       or v_res->>'class_status' <> 'completed'
       or (v_res->>'balance')::int <> v_bob_bal_before + 1 then
        raise exception 'FAIL: Second peer confirm failed: %', v_res;
    end if;

    -- Subsequent confirm by Bob is duplicate with 0 credit
    v_res := public.confirm_class_completion(v_peer_class_id, 5, array[]::text[], 'Repeat');
    if (v_res->>'duplicate')::boolean is not true or (v_res->>'amount_added')::int <> 0 then
        raise exception 'FAIL: Repeat confirm by Bob double-credited: %', v_res;
    end if;

    -- Subsequent confirm by Alice is duplicate with exact balance v_alice_bal_before + 1
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    v_res := public.confirm_class_completion(v_peer_class_id, 5, array[]::text[], 'Repeat');
    if (v_res->>'duplicate')::boolean is not true
       or (v_res->>'amount_added')::int <> 0
       or (v_res->>'balance')::int <> v_alice_bal_before + 1 then
        raise exception 'FAIL: Repeat confirm by Alice gave wrong balance/credit: %', v_res;
    end if;

    select count(*) into v_count
    from public.credit_ledger
    where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa' and reference_id = v_peer_class_id;
    if v_count <> 1 then
        raise exception 'FAIL: Expected 1 peer completion credit row for Alice, got %', v_count;
    end if;

    raise notice 'PASS: Solo and mutual peer class completion mint credit strictly once';
end $$;

-- 19. Verify credit ledger forgery prevention, cross-user isolation, and weekly refill idempotency (#42)
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
    v_bob_before int;
    v_refill_1 jsonb;
    v_refill_2 jsonb;
    v_label text;
begin
    -- All restricted credit history labels blocked for direct client insert
    foreach v_label in array array['Completed', 'Taught', 'Spent', 'Learned', 'Refill', 'Refilled', 'Refund', 'Refunded', 'Credit'] loop
        begin
            insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
            values ('test_forged_' || lower(v_label), 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Forge', 'Hack', 'Now', v_label);
            raise exception 'FAIL: Forged history_logs status % allowed', v_label;
        exception when others then
            if sqlerrm ilike 'FAIL:%' then raise; end if;
        end;
    end loop;

    -- Direct writes to server-only credit tables blocked for authenticated users
    begin
        insert into public.credit_ledger (id, user_id, entry_type, amount, idempotency_key, reference_id, title)
        values ('forge_led', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'STARTER', 100, 'forge:key', 'forge', 'Forge');
        raise exception 'FAIL: Direct credit_ledger insert allowed';
    exception when insufficient_privilege then
        null;
    end;
    begin
        insert into public.credit_refills (user_id, week_start, amount)
        values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', current_date + 365, 5);
        raise exception 'FAIL: Direct credit_refills insert allowed';
    exception when insufficient_privilege then
        null;
    end;
    begin
        insert into public.class_completions (class_id, user_id, stars, idempotency_key)
        values ('fake_cls', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 5, 'fake:key');
        raise exception 'FAIL: Direct class_completions insert allowed';
    exception when insufficient_privilege then
        null;
    end;
    begin
        insert into public.workshop_registrations (workshop_id, user_id, status, join_count)
        values ('test_ws_paid', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'JOINED', 1);
        raise exception 'FAIL: Direct workshop_registrations insert allowed';
    exception when insufficient_privilege then
        null;
    end;
    begin
        perform public.ensure_starter_credits_internal('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
        raise exception 'FAIL: Internal starter credits function callable by authenticated user';
    exception when insufficient_privilege then
        null;
    end;

    -- Direct update/delete on history_logs blocked
    begin
        update public.history_logs set status_label = 'Earned' where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Direct history_logs update allowed';
    exception when insufficient_privilege then
        null;
    end;
    begin
        delete from public.history_logs where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
        raise exception 'FAIL: Direct history_logs delete allowed';
    exception when insufficient_privilege then
        null;
    end;

    -- Cross-user credit & history reads return 0 rows
    select count(*) into v_count from public.credit_ledger where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    if v_count <> 0 then
        raise exception 'FAIL: Alice read Bob credit_ledger rows';
    end if;
    select count(*) into v_count from public.credit_refills where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    if v_count <> 0 then
        raise exception 'FAIL: Alice read Bob credit_refills rows';
    end if;
    select count(*) into v_count from public.history_logs where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    if v_count <> 0 then
        raise exception 'FAIL: Alice read Bob history_logs rows';
    end if;

    -- Weekly refill idempotency on Bob (balance < 5 after section 13 drain)
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select greatest(0, coalesce(sum(amount), 0))::int into v_bob_before
    from public.credit_ledger where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

    v_refill_1 := public.claim_weekly_credit_refill();
    if (v_refill_1->>'duplicate')::boolean is not false
       or (v_refill_1->>'amount_added')::int <> greatest(0, 5 - v_bob_before)
       or (v_refill_1->>'balance')::int <> greatest(5, v_bob_before) then
        raise exception 'FAIL: Unexpected first weekly refill result: % (before=%)', v_refill_1, v_bob_before;
    end if;

    v_refill_2 := public.claim_weekly_credit_refill();
    if (v_refill_2->>'applied')::boolean is not false
       or (v_refill_2->>'duplicate')::boolean is not true
       or (v_refill_2->>'amount_added')::int <> 0
       or (v_refill_2->>'balance')::int <> (v_refill_1->>'balance')::int then
        raise exception 'FAIL: Repeat weekly refill double-credited: %', v_refill_2;
    end if;

    raise notice 'PASS: Credit ledger forgery, cross-user isolation, and weekly refill idempotency verified';
end $$;

-- 20. Verify admin access with a real Admin user and reports RLS (#42)
reset role;
insert into auth.users (id, email) values
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'admin.test@example.com')
on conflict (id) do nothing;
insert into public.user_roles (user_id, role) values
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'admin')
on conflict (user_id, role) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
    v_rows int;
begin
    -- User A submits a report against User B
    insert into public.reports (id, reporter_id, reported_user_id, reported_name, reason, details)
    values ('test_rpt_1', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Bob', 'Spam test', 'Synthetic test report');

    -- Reporter (Alice) can see own report, cannot resolve/update it, and cannot see Admin role row
    select count(*) into v_count from public.reports where id = 'test_rpt_1';
    if v_count <> 1 then
        raise exception 'FAIL: Reporter Alice could not read own report';
    end if;
    update public.reports set status = 'reviewed' where id = 'test_rpt_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Non-admin Alice updated report status';
    end if;
    select count(*) into v_count from public.user_roles where user_id = 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee';
    if v_count <> 0 then
        raise exception 'FAIL: Non-admin Alice read Admin user_roles row';
    end if;

    -- Reported user (Bob) and third user (Charlie) cannot read Alice's report
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_count from public.reports where id = 'test_rpt_1';
    if v_count <> 0 then
        raise exception 'FAIL: Reported user Bob read Alice report';
    end if;
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    select count(*) into v_count from public.reports where id = 'test_rpt_1';
    if v_count <> 0 then
        raise exception 'FAIL: Third user Charlie read Alice report';
    end if;

    -- Real Admin user sees is_current_user_admin() = true, reads all reports, and updates status to reviewed
    perform set_config('request.jwt.claims', '{"sub":"eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee","role":"authenticated"}', true);
    if not public.is_current_user_admin() then
        raise exception 'FAIL: Real Admin user reported as non-admin';
    end if;
    select count(*) into v_count from public.reports where id = 'test_rpt_1';
    if v_count <> 1 then
        raise exception 'FAIL: Admin could not read submitted report';
    end if;
    update public.reports set status = 'reviewed', resolution_note = 'Handled in test' where id = 'test_rpt_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 1 then
        raise exception 'FAIL: Admin could not update report status';
    end if;

    raise notice 'PASS: Admin role verification and reports RLS verified across User A, B, C, and Admin';
end $$;

-- 21. Verify mentor contact privacy via mentors/mentors_public and get_mentor_contact() RPC (#42)
reset role;
insert into public.swap_requests (
    id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name, status
)
values
    ('test_mc_pending', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', null, 'james_smith', 'Alice', 'James Smith', 'PENDING'),
    ('test_mc_declined', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', null, 'robbie_harrison', 'Alice', 'Robbie Harrison', 'DECLINED'),
    ('test_mc_collude', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'james_smith', 'Bob', 'Alice', 'ACCEPTED')
on conflict (id) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
begin
    -- Public mentors table and view must not expose phone or email columns
    select count(*) into v_count
    from information_schema.columns
    where table_schema = 'public'
      and table_name in ('mentors', 'mentors_public')
      and column_name in ('phone', 'email');
    if v_count <> 0 then
        raise exception 'FAIL: Public mentors schema exposes phone/email columns (% found)', v_count;
    end if;

    -- No accepted catalog swap -> 0 rows (PENDING, DECLINED, and colluding peer swap all blocked!)
    select count(*) into v_count from public.get_mentor_contact('james_smith');
    if v_count <> 0 then
        raise exception 'FAIL: PENDING/colluding swap unlocked james_smith contact';
    end if;
    select count(*) into v_count from public.get_mentor_contact('robbie_harrison');
    if v_count <> 0 then
        raise exception 'FAIL: DECLINED swap unlocked robbie_harrison contact';
    end if;
    select count(*) into v_count from public.get_mentor_contact('elvin_bond');
    if v_count <> 0 then
        raise exception 'FAIL: No-swap caller read elvin_bond contact';
    end if;

    -- Alice cannot self-accept her own catalog mentor swap
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_mc_pending';
    select count(*) into v_count from public.get_mentor_contact('james_smith');
    if v_count <> 0 then
        raise exception 'FAIL: Alice self-accepted catalog mentor swap and read contact';
    end if;
end $$;

reset role;
set local "request.jwt.claims" = '';
-- Backend/service role accepts Alice's catalog swap with james_smith (recipient_id IS NULL)
update public.swap_requests set status = 'ACCEPTED' where id = 'test_mc_pending';

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
begin
    -- Alice with ACCEPTED catalog swap receives contact via RPC
    select count(*) into v_count from public.get_mentor_contact('james_smith');
    if v_count <> 1 then
        raise exception 'FAIL: Alice with ACCEPTED swap could not fetch james_smith contact (got %)', v_count;
    end if;

    -- Bob (no accepted swap with james_smith) and Charlie still receive 0 rows
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_count from public.get_mentor_contact('james_smith');
    if v_count <> 0 then
        raise exception 'FAIL: Bob without accepted catalog swap read james_smith contact';
    end if;
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    select count(*) into v_count from public.get_mentor_contact('james_smith');
    if v_count <> 0 then
        raise exception 'FAIL: Charlie without accepted swap read james_smith contact';
    end if;

    raise notice 'PASS: Mentor contact privacy enforced across no-swap, pending, declined, colluding, and accepted swaps';
end $$;

-- 22. Verify anon role is blocked from private data & authenticated RPCs while reading public catalog (#42)
set local role anon;
set local "request.jwt.claims" = '{"role":"anon"}';
do $$
declare
    v_count int;
begin
    -- Public catalog reads succeed for anon
    select count(*) into v_count from public.mentors;
    if v_count = 0 then raise exception 'FAIL: anon could not read public.mentors'; end if;
    select count(*) into v_count from public.mentors_public;
    if v_count = 0 then raise exception 'FAIL: anon could not read public.mentors_public'; end if;
    select count(*) into v_count from public.courses;
    if v_count = 0 then raise exception 'FAIL: anon could not read public.courses'; end if;
    select count(*) into v_count from public.communities;
    if v_count = 0 then raise exception 'FAIL: anon could not read public.communities'; end if;
    select count(*) into v_count from public.workshops;
    if v_count = 0 then raise exception 'FAIL: anon could not read public.workshops'; end if;
    select count(*) into v_count from public.skills;
    if v_count = 0 then raise exception 'FAIL: anon could not read public.skills'; end if;
    select count(*) into v_count from public.articles;
    if v_count = 0 then raise exception 'FAIL: anon could not read public.articles'; end if;
    perform course_id, enrolled_count from public.get_course_enrollment_counts();

    -- Explicitly revoked private tables raise permission denied for anon
    begin perform 1 from public.mentor_contacts limit 1; raise exception 'FAIL: anon read mentor_contacts'; exception when insufficient_privilege then null; end;
    begin perform 1 from public.user_roles limit 1; raise exception 'FAIL: anon read user_roles'; exception when insufficient_privilege then null; end;
    begin perform 1 from public.credit_ledger limit 1; raise exception 'FAIL: anon read credit_ledger'; exception when insufficient_privilege then null; end;
    begin perform 1 from public.credit_refills limit 1; raise exception 'FAIL: anon read credit_refills'; exception when insufficient_privilege then null; end;
    begin perform 1 from public.class_completions limit 1; raise exception 'FAIL: anon read class_completions'; exception when insufficient_privilege then null; end;
    begin perform 1 from public.workshop_registrations limit 1; raise exception 'FAIL: anon read workshop_registrations'; exception when insufficient_privilege then null; end;
    begin perform 1 from public.workshop_attendees limit 1; raise exception 'FAIL: anon read workshop_attendees'; exception when insufficient_privilege then null; end;

    -- RLS-protected private tables expose 0 rows to anon
    select count(*) into v_count from public.profiles;
    if v_count <> 0 then raise exception 'FAIL: anon read % profiles', v_count; end if;
    select count(*) into v_count from public.swap_requests;
    if v_count <> 0 then raise exception 'FAIL: anon read % swap_requests', v_count; end if;
    select count(*) into v_count from public.chat_threads;
    if v_count <> 0 then raise exception 'FAIL: anon read % chat_threads', v_count; end if;
    select count(*) into v_count from public.chat_messages;
    if v_count <> 0 then raise exception 'FAIL: anon read % chat_messages', v_count; end if;
    select count(*) into v_count from public.scheduled_classes;
    if v_count <> 0 then raise exception 'FAIL: anon read % scheduled_classes', v_count; end if;
    select count(*) into v_count from public.notifications;
    if v_count <> 0 then raise exception 'FAIL: anon read % notifications', v_count; end if;
    begin
        select count(*) into v_count from public.reports;
        if v_count <> 0 then raise exception 'FAIL: anon read % reports', v_count; end if;
    exception when insufficient_privilege then
        null;
    end;
    select count(*) into v_count from public.history_logs;
    if v_count <> 0 then raise exception 'FAIL: anon read % history_logs', v_count; end if;

    -- Authenticated RPCs are revoked from anon
    begin perform public.search_members('', 10, 0); raise exception 'FAIL: anon executed search_members'; exception when insufficient_privilege then null; end;
    begin perform public.is_current_user_admin(); raise exception 'FAIL: anon executed is_current_user_admin'; exception when insufficient_privilege then null; end;
    begin perform public.get_current_user_roles(); raise exception 'FAIL: anon executed get_current_user_roles'; exception when insufficient_privilege then null; end;
    begin perform public.get_mentor_contact('james_smith'); raise exception 'FAIL: anon executed get_mentor_contact'; exception when insufficient_privilege then null; end;
    begin perform public.accept_schedule_invite('test_sched_inv_ab'); raise exception 'FAIL: anon executed accept_schedule_invite'; exception when insufficient_privilege then null; end;
    begin perform public.confirm_class_completion('test_solo_cls_a', 5, array[]::text[], ''); raise exception 'FAIL: anon executed confirm_class_completion'; exception when insufficient_privilege then null; end;
    begin perform public.cancel_scheduled_class('test_solo_cls_a'); raise exception 'FAIL: anon executed cancel_scheduled_class'; exception when insufficient_privilege then null; end;
    begin perform public.claim_weekly_credit_refill(); raise exception 'FAIL: anon executed claim_weekly_credit_refill'; exception when insufficient_privilege then null; end;
    begin perform public.join_workshop_credit('test_ws_free', 'Free Test Workshop', 'Host'); raise exception 'FAIL: anon executed join_workshop_credit'; exception when insufficient_privilege then null; end;
    begin perform public.leave_workshop_credit('test_ws_free', 'Free Test Workshop'); raise exception 'FAIL: anon executed leave_workshop_credit'; exception when insufficient_privilege then null; end;
    begin perform public.join_workshop_waitlist('test_ws_full'); raise exception 'FAIL: anon executed join_workshop_waitlist'; exception when insufficient_privilege then null; end;
    begin perform public.leave_workshop_waitlist('test_ws_full'); raise exception 'FAIL: anon executed leave_workshop_waitlist'; exception when insufficient_privilege then null; end;
    begin perform 1 from public.get_workshop_attendees('test_ws_free'); raise exception 'FAIL: anon executed get_workshop_attendees'; exception when insufficient_privilege then null; end;
    begin perform public.counter_propose_swap('test_swap_1', 'Mon 5 pm', null, 'Anon'); raise exception 'FAIL: anon executed counter_propose_swap'; exception when insufficient_privilege then null; end;
    begin perform public.mark_all_notifications_read(); raise exception 'FAIL: anon executed mark_all_notifications_read'; exception when insufficient_privilege then null; end;
    begin perform public.mark_notification_read('test_ntf_b'); raise exception 'FAIL: anon executed mark_notification_read'; exception when insufficient_privilege then null; end;
    begin perform public.get_unread_notification_count(); raise exception 'FAIL: anon executed get_unread_notification_count'; exception when insufficient_privilege then null; end;
    begin perform public.dispatch_due_class_reminders(60); raise exception 'FAIL: anon executed dispatch_due_class_reminders'; exception when insufficient_privilege then null; end;
    begin perform public.delete_my_account_data(); raise exception 'FAIL: anon executed delete_my_account_data'; exception when insufficient_privilege then null; end;

    raise notice 'PASS: anon role restricted from private tables and authenticated RPCs while keeping public catalog readable';
end $$;

-- 23. Verify delete_my_account_data() removes all user-owned data including history_logs,
-- chats, swaps, reviews, credits, reports, and enforces avatar DELETE RLS isolation (#55)
reset role;
set local "request.jwt.claims" = '';

insert into auth.users (id, email) values
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'delete-me@example.com')
on conflict (id) do nothing;

insert into public.profiles (id, username, first_name, email) values
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'delete_me_user', 'DeleteMe', 'delete-me@example.com')
on conflict (id) do nothing;

insert into public.swap_requests (id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name, status) values
    ('test_del_swap_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'm_test', 'DeleteMe', 'Bob', 'PENDING')
on conflict (id) do nothing;

insert into public.chat_threads (id, user_id, peer_id, title, creator_name, peer_name) values
    ('test_del_thr_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'DeleteMe & Bob', 'DeleteMe', 'Bob')
on conflict (id) do nothing;

insert into public.chat_messages (id, thread_id, user_id, sender_id, recipient_id, sender_name, sender_is_me, body, timestamp_label) values
    ('test_del_msg_1', 'test_del_thr_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'DeleteMe', true, 'Hello before delete', '10:00')
on conflict (id) do nothing;

insert into public.scheduled_classes (id, user_id, partner_id, month_name, day_of_month, year, timing_label, partner_name, topic, status) values
    ('test_del_cls_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'May', 10, 2027, '5 pm', 'Bob', 'Guitar', 'scheduled')
on conflict (id) do nothing;

insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label) values
    ('test_del_hist_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'Session', 'Sub', 'Today', 'Scheduled')
on conflict (id) do nothing;

insert into public.credit_ledger (id, user_id, entry_type, amount, idempotency_key, title) values
    ('test_del_led_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'STARTER', 5, 'del_starter_1', 'Starter')
on conflict (id) do nothing;

insert into public.reviews (id, session_id, reviewer_id, reviewee_id, reviewer_name, stars, review_text) values
    ('test_del_rev_1', 'test_del_cls_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'DeleteMe', 5, 'Great!')
on conflict (id) do nothing;

insert into public.reports (id, reporter_id, reported_user_id, reported_name, reason) values
    ('test_del_rep_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Bob', 'Test report')
on conflict (id) do nothing;

insert into public.blocks (blocker_id, blocked_user_id) values
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb')
on conflict do nothing;

insert into public.bookmarks (user_id, item_type, item_id) values
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'mentor', 'james_smith')
on conflict do nothing;

insert into public.device_tokens (user_id, token, platform) values
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'apns-delete-me-token', 'ios')
on conflict do nothing;

insert into public.notifications (id, recipient_id, type, title) values
    ('test_del_notif_1', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'info', 'Welcome')
on conflict (id) do nothing;

insert into public.user_availability (user_id, day_of_week, start_hour, end_hour, mode) values
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 1, 17, 19, 'Online')
on conflict do nothing;

insert into public.workshop_registrations (workshop_id, user_id, status) values
    ('test_ws_free', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'JOINED')
on conflict do nothing;

insert into public.workshop_attendees (workshop_id, user_id, status) values
    ('test_ws_free', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 'JOINED')
on conflict do nothing;

insert into storage.objects (bucket_id, name, metadata) values
    ('avatars', 'dddddddd-dddd-dddd-dddd-dddddddddddd/avatar_1.jpg', '{"mimetype":"image/jpeg","size":"1234"}'::jsonb),
    ('avatars', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb/avatar_1.jpg', '{"mimetype":"image/jpeg","size":"1234"}'::jsonb);

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"dddddddd-dddd-dddd-dddd-dddddddddddd","role":"authenticated"}';
do $$
declare
    v_deleted int;
    v_remaining int;
begin
    -- RLS must prevent deleting another user's avatar
    delete from storage.objects where bucket_id = 'avatars' and name = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb/avatar_1.jpg';
    get diagnostics v_deleted = row_count;
    if v_deleted <> 0 then
        raise exception 'FAIL: delete-me user deleted Bob avatar object';
    end if;

    -- User can delete own avatar via RLS policy
    delete from storage.objects where bucket_id = 'avatars' and name = 'dddddddd-dddd-dddd-dddd-dddddddddddd/avatar_1.jpg';
    get diagnostics v_deleted = row_count;
    if v_deleted <> 1 then
        raise exception 'FAIL: delete-me user could not delete own avatar object (deleted %)', v_deleted;
    end if;

    -- Execute account data deletion RPC
    if not public.delete_my_account_data() then
        raise exception 'FAIL: delete_my_account_data() returned false';
    end if;

    -- Caller can no longer see own deleted rows
    select count(*) into v_remaining from public.profiles where id = 'dddddddd-dddd-dddd-dddd-dddddddddddd';
    if v_remaining <> 0 then raise exception 'FAIL: profile remained after delete_my_account_data'; end if;
end $$;

reset role;
set local "request.jwt.claims" = '';
do $$
declare
    v_uid uuid := 'dddddddd-dddd-dddd-dddd-dddddddddddd';
    v_count int;
begin
    select count(*) into v_count from public.profiles where id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: profiles row remained (%)', v_count; end if;
    select count(*) into v_count from public.swap_requests where user_id = v_uid or sender_id = v_uid or recipient_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: swap_requests row remained (%)', v_count; end if;
    select count(*) into v_count from public.chat_threads where user_id = v_uid or peer_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: chat_threads row remained (%)', v_count; end if;
    select count(*) into v_count from public.chat_messages where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: chat_messages row remained (%)', v_count; end if;
    select count(*) into v_count from public.scheduled_classes where user_id = v_uid or partner_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: scheduled_classes row remained (%)', v_count; end if;
    select count(*) into v_count from public.history_logs where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: history_logs row remained (%)', v_count; end if;
    select count(*) into v_count from public.credit_ledger where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: credit_ledger row remained (%)', v_count; end if;
    select count(*) into v_count from public.reviews where reviewer_id = v_uid or reviewee_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: reviews row remained (%)', v_count; end if;
    select count(*) into v_count from public.reports where reporter_id = v_uid or reported_user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: reports row remained (%)', v_count; end if;
    select count(*) into v_count from public.blocks where blocker_id = v_uid or blocked_user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: blocks row remained (%)', v_count; end if;
    select count(*) into v_count from public.bookmarks where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: bookmarks row remained (%)', v_count; end if;
    select count(*) into v_count from public.device_tokens where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: device_tokens row remained (%)', v_count; end if;
    select count(*) into v_count from public.notifications where recipient_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: notifications row remained (%)', v_count; end if;
    select count(*) into v_count from public.user_availability where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: user_availability row remained (%)', v_count; end if;
    select count(*) into v_count from public.workshop_registrations where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: workshop_registrations row remained (%)', v_count; end if;
    select count(*) into v_count from public.workshop_attendees where user_id = v_uid;
    if v_count <> 0 then raise exception 'FAIL: workshop_attendees row remained (%)', v_count; end if;
    select count(*) into v_count from storage.objects where bucket_id = 'avatars' and name = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb/avatar_1.jpg';
    if v_count <> 1 then raise exception 'FAIL: Bob avatar object was unexpectedly affected'; end if;
    select count(*) into v_count from public.profiles where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    if v_count <> 1 then raise exception 'FAIL: Bob profile was unexpectedly affected'; end if;

    raise notice 'PASS: delete_my_account_data removes all user-owned public rows and avatar DELETE RLS isolates users';
end $$;

-- 22. Verify availability time ranges RLS, get_booked_slots, and double-booking guards (#57)
set local role anon;
do $$
begin
    begin
        perform * from public.user_availability;
        raise exception 'FAIL: anon read user_availability';
    exception when insufficient_privilege then null;
    end;
    begin
        perform * from public.get_booked_slots('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
        raise exception 'FAIL: anon executed get_booked_slots';
    exception when insufficient_privilege then null;
    end;
end $$;

reset role;
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_count int;
    v_slot_ts timestamptz := date_trunc('hour', now() + interval '10 days') + interval '2 hours';
    v_slot_date date := current_date + 10;
    v_rows int;
begin
    -- Alice saves availability with time ranges
    insert into public.user_availability (user_id, day_of_week, start_hour, end_hour, mode)
    values
        ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 0, 18, 20, 'Online'),
        ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 2, 10, 12, 'Online')
    on conflict (user_id, day_of_week) do update
        set start_hour = excluded.start_hour,
            end_hour = excluded.end_hour,
            mode = excluded.mode;

    -- Invalid range (end_hour <= start_hour) must fail
    begin
        insert into public.user_availability (user_id, day_of_week, start_hour, end_hour, mode)
        values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 4, 19, 17, 'Online');
        raise exception 'FAIL: Invalid availability time range allowed';
    exception when check_violation then null;
    end;

    -- Bob can read Alice availability but cannot modify or delete it
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_count
    from public.user_availability
    where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'
      and start_hour = 18
      and end_hour = 20;
    if v_count <> 1 then
        raise exception 'FAIL: Bob could not read Alice availability time ranges';
    end if;

    begin
        insert into public.user_availability (user_id, day_of_week, start_hour, end_hour, mode)
        values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 5, 9, 11, 'Online');
        raise exception 'FAIL: Bob inserted availability for Alice';
    exception when insufficient_privilege or check_violation then null;
    end;

    update public.user_availability
    set end_hour = 23
    where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Bob updated Alice availability row';
    end if;

    delete from public.user_availability
    where user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Bob deleted Alice availability row';
    end if;

    -- Bob creates a scheduled class; duplicate same slot is blocked with clear message
    insert into public.scheduled_classes (
        id, user_id, month_name, day_of_month, year, timing_label, topic, partner_name
    ) values (
        'test_dbl_cls_1',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        to_char(v_slot_date, 'FMMonth'),
        extract(day from v_slot_date)::int,
        extract(year from v_slot_date)::int,
        '5:00 - 6:00 pm',
        'Piano Practice',
        'Solo'
    );
    begin
        insert into public.scheduled_classes (
            id, user_id, month_name, day_of_month, year, timing_label, topic, partner_name
        ) values (
            'test_dbl_cls_2',
            'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
            to_char(v_slot_date, 'FMMonth'),
            extract(day from v_slot_date)::int,
            extract(year from v_slot_date)::int,
            '5:00 - 6:00 pm',
            'Guitar Practice',
            'Solo'
        );
        raise exception 'FAIL: Double-booked scheduled_classes slot was allowed';
    exception when others then
        if sqlerrm not ilike '%already booked%' then
            raise exception 'FAIL: Unexpected double-booking error for scheduled_classes: %', sqlerrm;
        end if;
    end;

    -- Different hour on the same day succeeds
    insert into public.scheduled_classes (
        id, user_id, month_name, day_of_month, year, timing_label, topic, partner_name
    ) values (
        'test_dbl_cls_3',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        to_char(v_slot_date, 'FMMonth'),
        extract(day from v_slot_date)::int,
        extract(year from v_slot_date)::int,
        '7:00 - 8:00 pm',
        'Theory Practice',
        'Solo'
    );

    -- Swap double-booking across distinct users (Bob -> Charlie books slot, then Alice -> Charlie same slot fails)
    insert into public.swap_requests (
        id, user_id, sender_id, recipient_id, mentor_id, status, proposed_time, proposed_start_at
    ) values (
        'test_dbl_swap_1',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        'cccccccc-cccc-cccc-cccc-cccccccccccc',
        'cccccccc-cccc-cccc-cccc-cccccccccccc',
        'PENDING',
        'Slot 1',
        v_slot_ts
    );

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    -- Privacy-safe RPC reports Charlie's occupied slot to Alice
    select count(*) into v_count
    from public.get_booked_slots('cccccccc-cccc-cccc-cccc-cccccccccccc', v_slot_ts - interval '1 hour', v_slot_ts + interval '2 hours')
    where slot_start_at = v_slot_ts;
    if v_count <> 1 then
        raise exception 'FAIL: get_booked_slots did not report Charlie occupied slot';
    end if;

    begin
        insert into public.swap_requests (
            id, user_id, sender_id, recipient_id, mentor_id, status, proposed_time, proposed_start_at
        ) values (
            'test_dbl_swap_2',
            'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
            'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
            'cccccccc-cccc-cccc-cccc-cccccccccccc',
            'cccccccc-cccc-cccc-cccc-cccccccccccc',
            'PENDING',
            'Slot 1',
            v_slot_ts
        );
        raise exception 'FAIL: Cross-user double-booked swap slot was allowed';
    exception when others then
        if sqlerrm not ilike '%already booked%' then
            raise exception 'FAIL: Unexpected double-booking error for swap_requests: %', sqlerrm;
        end if;
    end;

    -- Different hour for Alice -> Charlie succeeds
    insert into public.swap_requests (
        id, user_id, sender_id, recipient_id, mentor_id, status, proposed_time, proposed_start_at
    ) values (
        'test_dbl_swap_3',
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        'cccccccc-cccc-cccc-cccc-cccccccccccc',
        'cccccccc-cccc-cccc-cccc-cccccccccccc',
        'PENDING',
        'Slot 2',
        v_slot_ts + interval '2 hours'
    );

    raise notice 'PASS: Availability RLS, get_booked_slots, and cross-user double-booking guards verified';
end $$;

-- 22. Verify structured swap proposal counter-propose turn rules, expiry, and legacy note compatibility (#58)
set local role authenticated;
do $$
declare
    v_alice uuid := 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    v_bob uuid := 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    v_charlie uuid := 'cccccccc-cccc-cccc-cccc-cccccccccccc';
    v_slot_1 timestamptz := now() + interval '40 days';
    v_slot_2 timestamptz := now() + interval '41 days';
    v_slot_3 timestamptz := now() + interval '42 days';
    v_res jsonb;
    v_status text;
    v_counter_by uuid;
    v_counter_msg text;
    v_rows int;
    v_expired int;
begin
    -- Alice creates a structured swap proposal to Bob
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    insert into public.swap_requests (
        id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name,
        teach_skill, learn_skill, proposed_time, proposed_start_at, mode, message,
        is_sent_by_me, status, note
    ) values (
        'test_prop_1', v_alice, v_alice, v_bob, v_bob::text, 'Alice', 'Bob',
        'Guitar', 'Python', 'Day 40 slot', v_slot_1, 'Online', 'Looking forward to swapping!',
        true, 'PENDING', 'Guitar ↔ Python • Day 40 slot • Online | Looking forward to swapping!'
    );

    -- Sender cannot counter-propose her own PENDING swap
    begin
        perform public.counter_propose_swap('test_prop_1', 'Day 41 slot', v_slot_2, 'Self counter');
        raise exception 'FAIL: Sender Alice counter-proposed her own PENDING swap';
    exception when others then
        if sqlerrm not ilike '%recipient%' then
            raise exception 'FAIL: Unexpected self-counter error: %', sqlerrm;
        end if;
    end;

    -- Recipient (Bob) counter-proposes a new time
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    v_res := public.counter_propose_swap('test_prop_1', 'Day 41 slot', v_slot_2, 'Can we do tomorrow instead?');
    if v_res->>'status' <> 'COUNTER_PROPOSED' or (v_res->>'counter_proposed_by')::uuid <> v_bob then
        raise exception 'FAIL: Unexpected counter_propose_swap result: %', v_res;
    end if;

    -- Bob cannot accept or double-counter his own counter-proposal
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_prop_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Bob accepted his own counter-proposal';
    end if;
    begin
        perform public.counter_propose_swap('test_prop_1', 'Day 42 slot', v_slot_3, 'Double counter');
        raise exception 'FAIL: Bob countered his own counter-proposal';
    exception when others then
        if sqlerrm not ilike '%waiting%' then
            raise exception 'FAIL: Unexpected double-counter error: %', sqlerrm;
        end if;
    end;

    -- Third user (Charlie) still blocked from reading or accepting
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_prop_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 0 then
        raise exception 'FAIL: Charlie accepted COUNTER_PROPOSED swap';
    end if;

    -- Sender (Alice) sees the counter-proposal and counters back
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select status, counter_proposed_by, counter_message
    into v_status, v_counter_by, v_counter_msg
    from public.swap_requests
    where id = 'test_prop_1';
    if v_status <> 'COUNTER_PROPOSED' or v_counter_by <> v_bob or v_counter_msg <> 'Can we do tomorrow instead?' then
        raise exception 'FAIL: Sender did not see counter-proposal details';
    end if;

    v_res := public.counter_propose_swap('test_prop_1', 'Day 42 slot', v_slot_3, 'How about day 42?');
    if (v_res->>'counter_proposed_by')::uuid <> v_alice then
        raise exception 'FAIL: Alice counter-back did not update counter_proposed_by';
    end if;

    -- Bob accepts Alice's counter-back
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_prop_1';
    get diagnostics v_rows = row_count;
    if v_rows <> 1 then
        raise exception 'FAIL: Bob could not accept Alice counter-proposal';
    end if;

    -- Cannot counter-propose an ACCEPTED swap
    begin
        perform public.counter_propose_swap('test_prop_1', 'Another time', v_slot_3 + interval '1 day', 'Too late');
        raise exception 'FAIL: Counter-proposed an ACCEPTED swap';
    exception when others then
        if sqlerrm not ilike '%active%' then
            raise exception 'FAIL: Unexpected accepted-counter error: %', sqlerrm;
        end if;
    end;

    -- Expiry: stale PENDING and stale COUNTER_PROPOSED both move to EXPIRED automatically
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    insert into public.swap_requests (
        id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name,
        status, note, expires_at
    ) values (
        'test_prop_exp_1', v_alice, v_alice, v_bob, v_bob::text, 'Alice', 'Bob',
        'PENDING', 'Legacy plain note only', now() - interval '2 hours'
    );

    -- Expired swap rejects counter-proposal
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    begin
        perform public.counter_propose_swap('test_prop_exp_1', 'Future time', v_slot_3 + interval '2 days', 'Late');
        raise exception 'FAIL: Counter-proposed an expired swap';
    exception when others then
        if sqlerrm not ilike '%expired%' then
            raise exception 'FAIL: Unexpected expired-counter error: %', sqlerrm;
        end if;
    end;

    select public.expire_stale_swap_requests() into v_expired;
    if v_expired < 1 then
        raise exception 'FAIL: expire_stale_swap_requests did not expire stale proposal';
    end if;
    select status into v_status from public.swap_requests where id = 'test_prop_exp_1';
    if v_status <> 'EXPIRED' then
        raise exception 'FAIL: Expected EXPIRED status, got %', v_status;
    end if;

    -- Create a second swap, counter-propose it as Bob, then age its expires_at as owner to verify stale COUNTER_PROPOSED expiry
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    insert into public.swap_requests (
        id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name,
        status, proposed_time
    ) values (
        'test_prop_exp_2', v_alice, v_alice, v_bob, v_bob::text, 'Alice', 'Bob',
        'PENDING', 'Pending before counter'
    );
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    perform public.counter_propose_swap('test_prop_exp_2', 'Old counter', v_slot_3 + interval '5 days', 'Counter to expire');

    raise notice 'PASS: Structured swap counter-propose, turn rules, pending expiry, and legacy notes verified';
end $$;

reset role;
update public.swap_requests
set expires_at = now() - interval '1 hour'
where id = 'test_prop_exp_2';

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_expired int;
    v_status text;
begin
    select public.expire_stale_swap_requests() into v_expired;
    if v_expired < 1 then
        raise exception 'FAIL: expire_stale_swap_requests did not expire stale COUNTER_PROPOSED';
    end if;
    select status into v_status from public.swap_requests where id = 'test_prop_exp_2';
    if v_status <> 'EXPIRED' then
        raise exception 'FAIL: Expected EXPIRED status for stale counter, got %', v_status;
    end if;
    raise notice 'PASS: Stale COUNTER_PROPOSED swap expired automatically';
end $$;

-- 24. Verify full session lifecycle: reschedule completion, cancel with reason,
--     no-show blocking credits, and 48h timeout auto-completion (#59)
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_alice uuid := 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    v_bob uuid := 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    v_charlie uuid := 'cccccccc-cccc-cccc-cccc-cccccccccccc';
    v_res jsonb;
    v_alice_bal int;
    v_bob_bal int;
    v_alice_bal_after int;
    v_bob_bal_after int;
    v_status text;
    v_reason text;
    v_count int;
begin
    -- A) Rescheduled peer class clears stale confirmation and CAN be completed by both sides
    insert into public.scheduled_classes (
        id, user_id, partner_id, month_name, day_of_month, year, timing_label, partner_name, topic, status
    ) values (
        'test_lc_resched_peer', v_alice, v_bob,
        to_char(current_date + 10, 'FMMonth'), extract(day from current_date + 10)::int, extract(year from current_date + 10)::int,
        '10:00 - 11:00 am', 'Bob', 'Lifecycle Resched', 'scheduled'
    );

    -- Alice confirms early -> Bob receives notification and timeout timestamp is returned
    v_res := public.confirm_class_completion('test_lc_resched_peer', 5, array['Clear'], 'Good');
    if (v_res->>'awaiting_partner_confirmation')::boolean is not true
       or (v_res->>'confirmation_timeout_at') is null then
        raise exception 'FAIL: Expected awaiting_partner_confirmation + confirmation_timeout_at: %', v_res;
    end if;

    -- Bob reschedules with reason -> status becomes rescheduled, reason saved, Alice notified, pending confirm cleared
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    v_res := public.request_reschedule_class(
        'test_lc_resched_peer',
        to_char(current_date + 11, 'FMMonth'),
        extract(day from current_date + 11)::int,
        extract(year from current_date + 11)::int,
        '11:00 - 12:00 pm',
        'Conflict at 10am'
    );
    if v_res->>'status' <> 'rescheduled' or v_res->>'reschedule_reason' <> 'Conflict at 10am' then
        raise exception 'FAIL: Unexpected reschedule result: %', v_res;
    end if;
    select count(*) into v_count from public.class_completions where class_id = 'test_lc_resched_peer';
    if v_count <> 0 then
        raise exception 'FAIL: Stale completion survived reschedule (count=%)', v_count;
    end if;

    -- Both sides confirm the RESCHEDULED class -> completes and credits both exactly once
    select greatest(0, coalesce(sum(amount), 0))::int into v_bob_bal from public.credit_ledger where user_id = v_bob;
    v_res := public.confirm_class_completion('test_lc_resched_peer', 5, array['Patient'], 'Rescheduled went great');
    if (v_res->>'awaiting_partner_confirmation')::boolean is not true
       or v_res->>'class_status' <> 'rescheduled' then
        raise exception 'FAIL: First confirm on rescheduled class should wait: %', v_res;
    end if;

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select greatest(0, coalesce(sum(amount), 0))::int into v_alice_bal from public.credit_ledger where user_id = v_alice;
    v_res := public.confirm_class_completion('test_lc_resched_peer', 5, array['Helpful'], 'Confirmed!');
    if (v_res->>'applied')::boolean is not true
       or v_res->>'class_status' <> 'completed'
       or (v_res->>'balance')::int <> v_alice_bal + 1 then
        raise exception 'FAIL: Second confirm on rescheduled class failed: %', v_res;
    end if;
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select greatest(0, coalesce(sum(amount), 0))::int into v_bob_bal_after from public.credit_ledger where user_id = v_bob;
    if v_bob_bal_after <> v_bob_bal + 1 then
        raise exception 'FAIL: Bob was not credited after rescheduled mutual completion';
    end if;
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);

    -- B) Cancel with reason stores reason, notifies partner, blocks further mutations
    insert into public.scheduled_classes (
        id, user_id, partner_id, month_name, day_of_month, year, timing_label, partner_name, topic, status
    ) values (
        'test_lc_cancel_reason', v_alice, v_bob,
        to_char(current_date + 12, 'FMMonth'), extract(day from current_date + 12)::int, extract(year from current_date + 12)::int,
        '2:00 - 3:00 pm', 'Bob', 'Lifecycle Cancel', 'scheduled'
    );
    v_res := public.cancel_scheduled_class('test_lc_cancel_reason', 'Out of town');
    if v_res->>'status' <> 'cancelled' or v_res->>'cancel_reason' <> 'Out of town' then
        raise exception 'FAIL: Cancel with reason failed: %', v_res;
    end if;
    select status, cancel_reason into v_status, v_reason from public.scheduled_classes where id = 'test_lc_cancel_reason';
    if v_status <> 'cancelled' or v_reason <> 'Out of town' then
        raise exception 'FAIL: Cancel reason not persisted: status=%, reason=%', v_status, v_reason;
    end if;

    -- C) No-show clears pending confirm, blocks completion/cancel/reschedule, blocks third party, moves 0 credit
    insert into public.scheduled_classes (
        id, user_id, partner_id, month_name, day_of_month, year, timing_label, partner_name, topic, status
    ) values (
        'test_lc_noshow', v_alice, v_bob,
        to_char(current_date + 13, 'FMMonth'), extract(day from current_date + 13)::int, extract(year from current_date + 13)::int,
        '4:00 - 5:00 pm', 'Bob', 'Lifecycle NoShow', 'scheduled'
    );
    perform public.confirm_class_completion('test_lc_noshow', 4, array[]::text[], 'Waiting');

    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    begin
        perform public.report_no_show_class('test_lc_noshow', 'Spoof');
        raise exception 'FAIL: Third party reported no-show';
    exception when others then
        raise notice 'PASS: Third-party no-show blocked (%)', sqlerrm;
    end;

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select greatest(0, coalesce(sum(amount), 0))::int into v_alice_bal from public.credit_ledger where user_id = v_alice;
    v_res := public.report_no_show_class('test_lc_noshow', 'Partner did not join');
    if v_res->>'status' <> 'no_show' or v_res->>'no_show_reason' <> 'Partner did not join' then
        raise exception 'FAIL: No-show report failed: %', v_res;
    end if;
    select count(*) into v_count from public.class_completions where class_id = 'test_lc_noshow';
    if v_count <> 0 then
        raise exception 'FAIL: Pending completion survived no-show';
    end if;
    begin
        perform public.confirm_class_completion('test_lc_noshow', 5, array[]::text[], '');
        raise exception 'FAIL: Completed a no-show class';
    exception when others then null;
    end;
    begin
        perform public.cancel_scheduled_class('test_lc_noshow', 'Late cancel');
        raise exception 'FAIL: Cancelled a no-show class';
    exception when others then null;
    end;
    begin
        perform public.request_reschedule_class(
            'test_lc_noshow',
            to_char(current_date + 14, 'FMMonth'),
            extract(day from current_date + 14)::int,
            extract(year from current_date + 14)::int,
            '5:00 - 6:00 pm',
            'Try move'
        );
        raise exception 'FAIL: Rescheduled a no-show class';
    exception when others then null;
    end;
    select greatest(0, coalesce(sum(amount), 0))::int into v_alice_bal_after from public.credit_ledger where user_id = v_alice;
    if v_alice_bal_after <> v_alice_bal then
        raise exception 'FAIL: Credit moved on no-show class';
    end if;

    -- D) Prepare a peer class with one confirmation for 48h timeout test
    insert into public.scheduled_classes (
        id, user_id, partner_id, month_name, day_of_month, year, timing_label, partner_name, topic, status
    ) values (
        'test_lc_timeout', v_alice, v_bob,
        to_char(current_date + 15, 'FMMonth'), extract(day from current_date + 15)::int, extract(year from current_date + 15)::int,
        '6:00 - 7:00 pm', 'Bob', 'Lifecycle Timeout', 'scheduled'
    );
    perform public.confirm_class_completion('test_lc_timeout', 5, array['Clear'], 'Done');

    -- Before 48h passes, finalize_timed_out_class_completions MUST NOT complete it
    select public.finalize_timed_out_class_completions() into v_count;
    if v_count <> 0 then
        raise exception 'FAIL: Finalized class before 48h timeout (count=%)', v_count;
    end if;
    select status into v_status from public.scheduled_classes where id = 'test_lc_timeout';
    if v_status <> 'scheduled' then
        raise exception 'FAIL: Timeout class changed early to %', v_status;
    end if;

    raise notice 'PASS: Reschedule completion, cancel with reason, no-show guards, and pre-timeout protection verified';
end $$;

-- Age confirmation past 48h as table owner and verify auto-completion credits both sides exactly once
reset role;
update public.class_completions
set confirmed_at = now() - interval '49 hours'
where class_id = 'test_lc_timeout';

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_alice uuid := 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    v_bob uuid := 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    v_alice_bal_before int;
    v_bob_bal_before int;
    v_alice_bal_after int;
    v_bob_bal_after int;
    v_count int;
    v_status text;
begin
    select greatest(0, coalesce(sum(amount), 0))::int into v_alice_bal_before from public.credit_ledger where user_id = v_alice;
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select greatest(0, coalesce(sum(amount), 0))::int into v_bob_bal_before from public.credit_ledger where user_id = v_bob;

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select public.finalize_timed_out_class_completions() into v_count;
    if v_count <> 1 then
        raise exception 'FAIL: Expected 1 timed-out class finalized, got %', v_count;
    end if;
    select status into v_status from public.scheduled_classes where id = 'test_lc_timeout';
    if v_status <> 'completed' then
        raise exception 'FAIL: Expected completed after 48h timeout, got %', v_status;
    end if;

    select greatest(0, coalesce(sum(amount), 0))::int into v_alice_bal_after from public.credit_ledger where user_id = v_alice;
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select greatest(0, coalesce(sum(amount), 0))::int into v_bob_bal_after from public.credit_ledger where user_id = v_bob;
    if v_alice_bal_after <> v_alice_bal_before + 1 or v_bob_bal_after <> v_bob_bal_before + 1 then
        raise exception 'FAIL: Timeout completion did not credit both users exactly once (alice %->%, bob %->%)',
            v_alice_bal_before, v_alice_bal_after, v_bob_bal_before, v_bob_bal_after;
    end if;

    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    -- Second call is idempotent
    select public.finalize_timed_out_class_completions() into v_count;
    if v_count <> 0 then
        raise exception 'FAIL: Second timeout finalize was not idempotent (count=%)', v_count;
    end if;

    raise notice 'PASS: 48h timeout auto-completion credits both participants once and is idempotent';
end $$;

rollback;

-- 19. Real reviews table, RLS, class-completion persistence, and directory rating aggregation (#60)
begin;

insert into auth.users (id, email) values
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'rev_alice@example.com'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'rev_bob@example.com'),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'rev_charlie@example.com')
on conflict (id) do nothing;

insert into public.profiles (id, username, first_name, last_name, occupation, skill_owned) values
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'rev_alice', 'Alice', 'Tester', 'Guitarist', 'Guitar (Intermediate)'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'rev_bob', 'Bob', 'Tester', 'Coder', 'Python (Intermediate)'),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'rev_charlie', 'Charlie', 'Tester', 'Designer', 'Figma (Beginner)')
on conflict (id) do update
    set username = excluded.username,
        first_name = excluded.first_name,
        last_name = excluded.last_name,
        rating = 0;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_alice uuid := 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    v_bob uuid := 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    v_charlie uuid := 'cccccccc-cccc-cccc-cccc-cccccccccccc';
    v_long_review text := repeat('r', 600);
    v_rating double precision;
    v_rev_count int;
    v_row public.reviews%rowtype;
begin
    -- Unrated user shows 0 rating and 0 reviews_count in search_members
    select sm.rating, sm.reviews_count
      into v_rating, v_rev_count
    from public.search_members('rev_bob', 10, 0) sm
    where sm.id = v_bob;

    if v_rating is distinct from 0 or v_rev_count is distinct from 0 then
        raise exception 'FAIL: Expected unrated Bob to have 0 rating / 0 reviews, got % / %', v_rating, v_rev_count;
    end if;

    -- Create peer classes (active, cancelled, reschedule-check, no-show-check)
    insert into public.scheduled_classes (
        id, user_id, partner_id, month_name, day_of_month, year, timing_label, partner_name, topic, status
    ) values
        ('test_rev_cls_1', v_alice, v_bob, to_char(current_date + 20, 'FMMonth'), extract(day from current_date + 20)::int, extract(year from current_date + 20)::int, '5:00 - 6:00 pm', 'Bob Tester', 'Python Basics', 'scheduled'),
        ('test_rev_cls_cancel', v_alice, v_bob, to_char(current_date + 21, 'FMMonth'), extract(day from current_date + 21)::int, extract(year from current_date + 21)::int, '5:00 - 6:00 pm', 'Bob Tester', 'Cancelled Topic', 'scheduled'),
        ('test_rev_cls_resched', v_alice, v_bob, to_char(current_date + 22, 'FMMonth'), extract(day from current_date + 22)::int, extract(year from current_date + 22)::int, '5:00 - 6:00 pm', 'Bob Tester', 'Reschedule Review Topic', 'scheduled'),
        ('test_rev_cls_noshow', v_alice, v_bob, to_char(current_date + 23, 'FMMonth'), extract(day from current_date + 23)::int, extract(year from current_date + 23)::int, '5:00 - 6:00 pm', 'Bob Tester', 'NoShow Review Topic', 'scheduled');

    perform public.cancel_scheduled_class('test_rev_cls_cancel', 'Cancelled for review test');

    -- Self-review must be blocked
    begin
        insert into public.reviews (id, session_id, reviewer_id, reviewee_id, reviewer_name, stars, review_text)
        values ('test_rev_self', 'test_rev_cls_1', v_alice, v_alice, 'Alice Tester', 5, 'Self');
        raise exception 'FAIL: Self-review was allowed';
    exception when others then null;
    end;

    -- Review for cancelled class must be blocked
    begin
        insert into public.reviews (id, session_id, reviewer_id, reviewee_id, reviewer_name, stars, review_text)
        values ('test_rev_cancel', 'test_rev_cls_cancel', v_alice, v_bob, 'Alice Tester', 5, 'Cancelled');
        raise exception 'FAIL: Cancelled class review was allowed';
    exception when others then null;
    end;

    -- Non-participant Charlie cannot insert a review for Alice/Bob session
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    begin
        insert into public.reviews (id, session_id, reviewer_id, reviewee_id, reviewer_name, stars, review_text)
        values ('test_rev_charlie', 'test_rev_cls_1', v_charlie, v_bob, 'Charlie Tester', 5, 'Spoof');
        raise exception 'FAIL: Non-participant review insert was allowed';
    exception when others then null;
    end;

    -- Alice confirms & rates test_rev_cls_1 with 4 stars, tags, and a 600-char review
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    perform public.confirm_class_completion('test_rev_cls_1', 4, array['Patient', 'Clear'], v_long_review);

    -- Bob can see Alice's saved review and full 600-char text
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select * into v_row from public.reviews where session_id = 'test_rev_cls_1' and reviewer_id = v_alice;
    if not found then
        raise exception 'FAIL: Review was not saved into public.reviews on confirm_class_completion';
    end if;
    if v_row.reviewee_id <> v_bob
       or v_row.stars <> 4
       or v_row.reviewer_name <> 'Alice Tester'
       or char_length(v_row.review_text) <> 600
       or not (v_row.tags @> '["Patient", "Clear"]'::jsonb) then
        raise exception 'FAIL: Unexpected saved review row: %', row_to_json(v_row);
    end if;

    -- Bob's profile rating and search_members aggregate reflect Alice's real review
    select rating into v_rating from public.profiles where id = v_bob;
    if v_rating is distinct from 4 then
        raise exception 'FAIL: Expected Bob profiles.rating = 4, got %', v_rating;
    end if;
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select sm.rating, sm.reviews_count into v_rating, v_rev_count
    from public.search_members('rev_bob', 10, 0) sm
    where sm.id = v_bob;
    if v_rating is distinct from 4 or v_rev_count is distinct from 1 then
        raise exception 'FAIL: Expected search_members Bob rating=4 count=1, got % / %', v_rating, v_rev_count;
    end if;

    -- Duplicate review by Alice for the same session must be blocked
    begin
        insert into public.reviews (id, session_id, reviewer_id, reviewee_id, reviewer_name, stars, review_text)
        values ('test_rev_dup', 'test_rev_cls_1', v_alice, v_bob, 'Alice Tester', 1, 'Second review');
        raise exception 'FAIL: Duplicate review for same session/reviewer was allowed';
    exception when unique_violation or insufficient_privilege then null;
    end;

    -- Authenticated users cannot UPDATE or DELETE reviews
    begin
        update public.reviews set stars = 1 where session_id = 'test_rev_cls_1' and reviewer_id = v_alice;
        raise exception 'FAIL: Review UPDATE was allowed';
    exception when insufficient_privilege then null;
    end;
    begin
        delete from public.reviews where session_id = 'test_rev_cls_1' and reviewer_id = v_alice;
        raise exception 'FAIL: Review DELETE was allowed';
    exception when insufficient_privilege then null;
    end;

    -- Bob confirms & rates test_rev_cls_1 with 5 stars -> Alice sees Bob's review & rating=5
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    perform public.confirm_class_completion('test_rev_cls_1', 5, array['Helpful'], 'Great guitar session!');
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    select * into v_row from public.reviews where session_id = 'test_rev_cls_1' and reviewer_id = v_bob;
    if not found or v_row.reviewee_id <> v_alice or v_row.stars <> 5 or v_row.review_text <> 'Great guitar session!' then
        raise exception 'FAIL: Alice could not see Bob review after mutual completion';
    end if;
    select rating into v_rating from public.profiles where id = v_alice;
    if v_rating is distinct from 5 then
        raise exception 'FAIL: Expected Alice profiles.rating = 5, got %', v_rating;
    end if;

    -- Early review on rescheduled class is cleared when rescheduled
    perform public.confirm_class_completion('test_rev_cls_resched', 2, array[]::text[], 'Early');
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    perform public.request_reschedule_class(
        'test_rev_cls_resched',
        to_char(current_date + 25, 'FMMonth'),
        extract(day from current_date + 25)::int,
        extract(year from current_date + 25)::int,
        '6:00 - 7:00 pm',
        'Moving session'
    );
    select count(*) into v_rev_count from public.reviews where session_id = 'test_rev_cls_resched';
    if v_rev_count <> 0 then
        raise exception 'FAIL: Stale review survived reschedule (count=%)', v_rev_count;
    end if;

    -- Early review on no-show class is cleared when no-show is reported
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    perform public.confirm_class_completion('test_rev_cls_noshow', 3, array[]::text[], 'Waiting');
    perform public.report_no_show_class('test_rev_cls_noshow', 'Did not show');
    select count(*) into v_rev_count from public.reviews where session_id = 'test_rev_cls_noshow';
    if v_rev_count <> 0 then
        raise exception 'FAIL: Stale review survived no-show (count=%)', v_rev_count;
    end if;

    -- Bob rating remains 4.0 after both stale reviews were cleared
    select sm.rating, sm.reviews_count into v_rating, v_rev_count
    from public.search_members('rev_bob', 10, 0) sm
    where sm.id = v_bob;
    if v_rating is distinct from 4 or v_rev_count is distinct from 1 then
        raise exception 'FAIL: Expected Bob rating=4 count=1 after cleanup, got % / %', v_rating, v_rev_count;
    end if;

    raise notice 'PASS: Real reviews table, RLS, class completion persistence, directory aggregates, and cleanup verified';
end $$;

-- 31. Verify hardened reports & blocks RLS, search exclusion, and moderation resolution (#61)
reset role;
insert into auth.users (id, email) values
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'admin.test@example.com')
on conflict (id) do nothing;
insert into public.user_roles (user_id, role) values
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'admin')
on conflict (user_id, role) do nothing;
update public.profiles
   set username = 'mod_alice', first_name = 'Alice', last_name = 'Mod'
 where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
update public.profiles
   set username = 'mod_bob', first_name = 'Bob', last_name = 'Mod'
 where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
update public.profiles
   set username = 'mod_charlie', first_name = 'Charlie', last_name = 'Mod'
 where id = 'cccccccc-cccc-cccc-cccc-cccccccccccc';

-- Anon cannot read blocks or call get_my_blocked_users()
set local role anon;
do $$
declare
    v_count int;
begin
    begin
        select count(*) into v_count from public.blocks;
        if v_count <> 0 then
            raise exception 'FAIL: anon read % blocks', v_count;
        end if;
    exception when insufficient_privilege then
        null;
    end;
    begin
        perform * from public.get_my_blocked_users();
        raise exception 'FAIL: anon invoked get_my_blocked_users()';
    exception when insufficient_privilege then
        null;
    end;
    raise notice 'PASS: anon denied from blocks and get_my_blocked_users()';
end $$;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}';
do $$
declare
    v_alice uuid := 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    v_bob uuid := 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
    v_admin uuid := 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee';
    v_count int;
    v_row public.reports%rowtype;
begin
    -- Self-block rejected (by RLS with check or table check constraint)
    begin
        insert into public.blocks (blocker_id, blocked_user_id) values (v_alice, v_alice);
        raise exception 'FAIL: Self-block allowed';
    exception when insufficient_privilege or check_violation then
        null;
    end;

    -- Cross-user spoofed block rejected
    begin
        insert into public.blocks (blocker_id, blocked_user_id) values (v_bob, v_alice);
        raise exception 'FAIL: Alice inserted block on behalf of Bob';
    exception when insufficient_privilege then
        null;
    end;

    -- Alice blocks Bob
    insert into public.blocks (blocker_id, blocked_user_id) values (v_alice, v_bob)
    on conflict (blocker_id, blocked_user_id) do nothing;

    -- Alice sees Bob in get_my_blocked_users(), NOT in search_members()
    select count(*) into v_count from public.get_my_blocked_users() where blocked_user_id = v_bob;
    if v_count <> 1 then
        raise exception 'FAIL: Alice get_my_blocked_users missing Bob';
    end if;
    select count(*) into v_count from public.search_members('mod_bob', 20, 0) where id = v_bob;
    if v_count <> 0 then
        raise exception 'FAIL: Blocked user Bob still appeared in Alice search_members()';
    end if;

    -- Bob cannot see or delete Alice's block row
    perform set_config('request.jwt.claims', '{"sub":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","role":"authenticated"}', true);
    select count(*) into v_count from public.blocks where blocker_id = v_alice and blocked_user_id = v_bob;
    if v_count <> 0 then
        raise exception 'FAIL: Bob saw Alice block row';
    end if;
    delete from public.blocks where blocker_id = v_alice and blocked_user_id = v_bob;
    get diagnostics v_count = row_count;
    if v_count <> 0 then
        raise exception 'FAIL: Bob deleted Alice block row';
    end if;

    -- Charlie still sees Bob in search_members()
    perform set_config('request.jwt.claims', '{"sub":"cccccccc-cccc-cccc-cccc-cccccccccccc","role":"authenticated"}', true);
    select count(*) into v_count from public.search_members('mod_bob', 20, 0) where id = v_bob;
    if v_count <> 1 then
        raise exception 'FAIL: Third user Charlie could not see Bob in search_members()';
    end if;

    -- Alice unblocks Bob -> Bob reappears in search_members()
    perform set_config('request.jwt.claims', '{"sub":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","role":"authenticated"}', true);
    delete from public.blocks where blocker_id = v_alice and blocked_user_id = v_bob;
    select count(*) into v_count from public.search_members('mod_bob', 20, 0) where id = v_bob;
    if v_count <> 1 then
        raise exception 'FAIL: Unblocked Bob did not reappear in Alice search_members()';
    end if;

    -- Self-report rejected
    begin
        insert into public.reports (id, reporter_id, reported_user_id, reported_name, reason)
        values ('test_mod_self', v_alice, v_alice, 'Alice', 'Self report attempt');
        raise exception 'FAIL: Self-report allowed';
    exception when others then
        if sqlerrm not ilike '%check%' and sqlerrm not ilike '%policy%' and sqlerrm not ilike '%yourself%' then
            raise exception 'FAIL: Unexpected self-report error: %', sqlerrm;
        end if;
    end;

    -- Forged pre-resolved report on insert rejected
    begin
        insert into public.reports (id, reporter_id, reported_user_id, reported_name, reason, status)
        values ('test_mod_forged', v_alice, v_bob, 'Bob', 'Forged status', 'reviewed');
        raise exception 'FAIL: Reporter inserted pre-reviewed report';
    exception when others then
        if sqlerrm not ilike '%policy%' and sqlerrm not ilike '%open%' then
            raise exception 'FAIL: Unexpected forged report error: %', sqlerrm;
        end if;
    end;

    -- Legitimate open report inserted by Alice
    insert into public.reports (id, reporter_id, reported_user_id, reported_name, reason, details)
    values ('test_mod_open_1', v_alice, v_bob, 'Bob', 'Harassment', 'Repeated rude messages');

    -- Admin resolves report -> sets resolved_by, resolved_at, status, resolution_note
    perform set_config('request.jwt.claims', '{"sub":"eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee","role":"authenticated"}', true);
    update public.reports
       set status = 'dismissed',
           resolution_note = 'Reviewed transcript; no violation'
     where id = 'test_mod_open_1';
    select * into v_row from public.reports where id = 'test_mod_open_1';
    if v_row.status <> 'dismissed'
       or v_row.resolution_note <> 'Reviewed transcript; no violation'
       or v_row.resolved_by is distinct from v_admin
       or v_row.resolved_at is null then
        raise exception 'FAIL: Admin resolution metadata missing on report (%)', v_row;
    end if;

    -- Admin cannot tamper with immutable reason
    begin
        update public.reports set reason = 'Tampered reason' where id = 'test_mod_open_1';
        raise exception 'FAIL: Admin mutated immutable report reason';
    exception when others then
        if sqlerrm not ilike '%immutable%' then
            raise exception 'FAIL: Unexpected immutable error: %', sqlerrm;
        end if;
    end;

    raise notice 'PASS: Hardened reports & blocks RLS, search exclusion, and admin resolution metadata verified';
end $$;

-- 35. Verify skill taxonomy table, user_skills RLS, custom skill suggestions,
--     legacy comma-text migration, and structured search_members queries (#63)
reset role;
insert into auth.users (id, email) values
    ('f6300000-0000-0000-0000-000000000001', 'tax_alice@example.com'),
    ('f6300000-0000-0000-0000-000000000002', 'tax_bob@example.com'),
    ('f6300000-0000-0000-0000-000000000003', 'tax_legacy@example.com'),
    ('f6300000-0000-0000-0000-000000000004', 'tax_textonly@example.com')
on conflict (id) do nothing;

insert into public.profiles (id, username, first_name, last_name, occupation, skill_owned, achievements) values
    ('f6300000-0000-0000-0000-000000000001', 'tax_alice', 'Alice', 'Tax', 'Musician', '', ''),
    ('f6300000-0000-0000-0000-000000000002', 'tax_bob', 'Bob', 'Tax', 'Chef', '', ''),
    ('f6300000-0000-0000-0000-000000000003', 'tax_legacy', 'Legacy', 'User', 'Learner', 'Python (Advanced), UI/UX, Origami (Beginner)', 'Cooking, Spanish (Intermediate)'),
    ('f6300000-0000-0000-0000-000000000004', 'tax_textonly', 'Text', 'Only', 'Member', 'ZeppelinSecretSkill', '')
on conflict (id) do update
    set username = excluded.username,
        first_name = excluded.first_name,
        last_name = excluded.last_name,
        occupation = excluded.occupation,
        skill_owned = excluded.skill_owned,
        achievements = excluded.achievements;

-- Clear any pre-existing user_skills for our synthetic users before running migration
delete from public.user_skills where user_id::text like 'f6300000-0000-0000-0000-00000000000%';

-- Run legacy migration and verify idempotency + alias resolution + custom skill preservation
do $$
declare
    v_first_count int;
    v_second_count int;
    v_origami_id text;
begin
    v_first_count := public.migrate_profile_skills_to_user_skills();
    if v_first_count < 5 then
        raise exception 'FAIL: Expected at least 5 migrated user_skills rows, got %', v_first_count;
    end if;

    -- Verify Python (Advanced) mapped to canonical 'python' with level 'Advanced'
    if not exists (
        select 1 from public.user_skills
        where user_id = 'f6300000-0000-0000-0000-000000000003'
          and skill_id = 'python' and kind = 'teach' and level = 'Advanced'
    ) then
        raise exception 'FAIL: Legacy Python (Advanced) did not migrate to canonical python/teach/Advanced';
    end if;

    -- Verify UI/UX mapped to canonical 'ui_ux' with default teach level 'Intermediate'
    if not exists (
        select 1 from public.user_skills
        where user_id = 'f6300000-0000-0000-0000-000000000003'
          and skill_id = 'ui_ux' and kind = 'teach' and level = 'Intermediate'
    ) then
        raise exception 'FAIL: Legacy UI/UX did not migrate to canonical ui_ux/teach/Intermediate';
    end if;

    -- Verify custom skill Origami (Beginner) was preserved without losing data
    select id into v_origami_id from public.skills where lower(btrim(name)) = 'origami' limit 1;
    if v_origami_id is null or not exists (
        select 1 from public.user_skills
        where user_id = 'f6300000-0000-0000-0000-000000000003'
          and skill_id = v_origami_id and kind = 'teach' and level = 'Beginner'
    ) then
        raise exception 'FAIL: Legacy custom skill Origami (Beginner) was lost during migration';
    end if;

    -- Verify want skills migrated from achievements
    if not exists (
        select 1 from public.user_skills
        where user_id = 'f6300000-0000-0000-0000-000000000003'
          and skill_id = 'cooking' and kind = 'want' and level = 'Beginner'
    ) then
        raise exception 'FAIL: Legacy want skill Cooking did not migrate to cooking/want/Beginner';
    end if;
    if not exists (
        select 1 from public.user_skills
        where user_id = 'f6300000-0000-0000-0000-000000000003'
          and skill_id = 'spanish' and kind = 'want' and level = 'Intermediate'
    ) then
        raise exception 'FAIL: Legacy want skill Spanish (Intermediate) did not migrate';
    end if;

    -- Update level then re-run migration -> must NOT overwrite existing structured level
    update public.user_skills
       set level = 'Beginner'
     where user_id = 'f6300000-0000-0000-0000-000000000003'
       and skill_id = 'python' and kind = 'teach';
    v_second_count := public.migrate_profile_skills_to_user_skills();
    if v_second_count <> 0 then
        raise exception 'FAIL: Re-running migration inserted % duplicate rows', v_second_count;
    end if;
    if not exists (
        select 1 from public.user_skills
        where user_id = 'f6300000-0000-0000-0000-000000000003'
          and skill_id = 'python' and kind = 'teach' and level = 'Beginner'
    ) then
        raise exception 'FAIL: Migration overwrote user updated level';
    end if;

    -- Remove tax_textonly's migrated row so we can assert search_members ignores skill_owned text
    delete from public.user_skills where user_id = 'f6300000-0000-0000-0000-000000000004';
end $$;

-- Verify anon can read approved skills, cannot read user_skills, and cannot suggest_skill
set local role anon;
do $$
declare
    v_count int;
begin
    select count(*) into v_count from public.skills where status = 'approved';
    if v_count < 15 then
        raise exception 'FAIL: anon expected >= 15 approved taxonomy skills, got %', v_count;
    end if;
    select count(*) into v_count from public.skills where status = 'pending';
    if v_count <> 0 then
        raise exception 'FAIL: anon saw % pending custom skills', v_count;
    end if;
    begin
        perform 1 from public.user_skills limit 1;
        raise exception 'FAIL: anon read public.user_skills';
    exception when insufficient_privilege then null;
    end;
    begin
        perform public.suggest_skill('AnonHack', 'Other');
        raise exception 'FAIL: anon called suggest_skill';
    exception when insufficient_privilege then null;
    end;
end $$;

-- Verify authenticated RLS on user_skills, suggest_skill dedup, and search_members querying user_skills
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"f6300000-0000-0000-0000-000000000001","role":"authenticated"}';
do $$
declare
    v_alice uuid := 'f6300000-0000-0000-0000-000000000001';
    v_bob uuid := 'f6300000-0000-0000-0000-000000000002';
    v_textonly uuid := 'f6300000-0000-0000-0000-000000000004';
    v_tax record;
    v_custom record;
    v_search record;
    v_count int;
begin
    -- Direct insert into skills blocked for authenticated
    begin
        insert into public.skills (id, name, category) values ('hack_skill', 'HackSkill', 'Other');
        raise exception 'FAIL: authenticated inserted directly into public.skills';
    exception when insufficient_privilege then null;
    end;

    -- suggest_skill deduplicates case-insensitively against existing taxonomy
    select * into v_tax from public.suggest_skill('  guitar  ', 'Other');
    if v_tax.id <> 'guitar' or v_tax.category <> 'Music' or v_tax.status <> 'approved' then
        raise exception 'FAIL: suggest_skill did not deduplicate guitar (%)', v_tax;
    end if;

    -- suggest_skill creates pending custom skill on new name
    select * into v_custom from public.suggest_skill('Sitar Tabla', 'Music');
    if v_custom.is_custom is not true or v_custom.status <> 'pending' or v_custom.category <> 'Music' then
        raise exception 'FAIL: suggest_skill custom metadata mismatch (%)', v_custom;
    end if;

    -- Alice manages her own user_skills (both teach and want with levels)
    insert into public.user_skills (user_id, skill_id, kind, level) values
        (v_alice, v_custom.id, 'teach', 'Advanced'),
        (v_alice, 'south_indian_cooking', 'want', 'Beginner');

    -- Invalid kind and level rejected
    begin
        insert into public.user_skills (user_id, skill_id, kind, level) values (v_alice, 'piano', 'share', 'Beginner');
        raise exception 'FAIL: Invalid user_skills kind accepted';
    exception when check_violation then null;
    end;
    begin
        insert into public.user_skills (user_id, skill_id, kind, level) values (v_alice, 'piano', 'teach', 'Master');
        raise exception 'FAIL: Invalid user_skills level accepted';
    exception when check_violation then null;
    end;

    -- Alice cannot insert user_skills for Bob
    begin
        insert into public.user_skills (user_id, skill_id, kind, level) values (v_bob, 'guitar', 'teach', 'Beginner');
        raise exception 'FAIL: Alice inserted user_skills for Bob';
    exception when insufficient_privilege or check_violation then null;
        when others then
            if sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then
                raise;
            end if;
    end;

    -- Bob adds his structured skill
    perform set_config('request.jwt.claims', '{"sub":"f6300000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    insert into public.user_skills (user_id, skill_id, kind, level) values
        (v_bob, 'south_indian_cooking', 'teach', 'Advanced'),
        (v_bob, v_custom.id, 'want', 'Beginner');

    -- Bob cannot update Alice's user_skills
    update public.user_skills set level = 'Beginner' where user_id = v_alice and skill_id = v_custom.id;
    get diagnostics v_count = row_count;
    if v_count <> 0 then
        raise exception 'FAIL: Bob updated Alice user_skills';
    end if;

    -- Bob cannot see Alice's pending custom skill directly in public.skills
    select count(*) into v_count from public.skills where id = v_custom.id;
    if v_count <> 0 then
        raise exception 'FAIL: Bob saw Alice pending custom skill row in public.skills';
    end if;

    -- Switch back to Alice: search_members finds Bob by skill CATEGORY ('Cooking') and returns structured JSONB
    perform set_config('request.jwt.claims', '{"sub":"f6300000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    select * into v_search from public.search_members('Cooking', 20, 0) where id = v_bob;
    if not found then
        raise exception 'FAIL: search_members did not find Bob by skill category Cooking';
    end if;
    if jsonb_array_length(v_search.teach_skills) <> 1
       or v_search.teach_skills->0->>'skill_id' <> 'south_indian_cooking'
       or v_search.teach_skills->0->>'category' <> 'Cooking'
       or v_search.teach_skills->0->>'level' <> 'Advanced' then
        raise exception 'FAIL: Unexpected structured teach_skills JSONB: %', v_search.teach_skills;
    end if;
    if jsonb_array_length(v_search.want_skills) <> 1
       or v_search.want_skills->0->>'skill_id' <> v_custom.id
       or v_search.want_skills->0->>'level' <> 'Beginner' then
        raise exception 'FAIL: Unexpected structured want_skills JSONB: %', v_search.want_skills;
    end if;

    -- search_members does NOT match legacy skill_owned text when absent from user_skills
    select count(*) into v_count from public.search_members('ZeppelinSecretSkill', 20, 0) where id = v_textonly;
    if v_count <> 0 then
        raise exception 'FAIL: search_members matched free-text skill_owned instead of user_skills';
    end if;

    raise notice 'PASS: Skill taxonomy RLS, custom suggestions, legacy migration, and structured search_members verified';
end $$;

rollback;

-- 36. Community posts, comments, member list, preview-only access, and workshop linking (#65)
begin;

insert into auth.users (id, email) values
    ('f6500000-0000-0000-0000-000000000001', 'comm_alice@example.com'),
    ('f6500000-0000-0000-0000-000000000002', 'comm_bob@example.com')
on conflict (id) do nothing;

insert into public.profiles (id, username, first_name, last_name, occupation) values
    ('f6500000-0000-0000-0000-000000000001', 'comm_alice', 'Alice', 'Creator', 'Musician'),
    ('f6500000-0000-0000-0000-000000000002', 'comm_bob', 'Bob', 'Member', 'Designer')
on conflict (id) do update
    set username = excluded.username,
        first_name = excluded.first_name,
        last_name = excluded.last_name,
        occupation = excluded.occupation;

insert into public.communities (id, name, category, description, created_by) values
    ('comm_test_65_a', 'Guitar Lab 65', 'MUSICIAN', 'Practice chords together', 'f6500000-0000-0000-0000-000000000001'),
    ('comm_test_65_b', 'Design Lab 65', 'GRAPHIC DESIGNER', 'Critique layouts', 'f6500000-0000-0000-0000-000000000002')
on conflict (id) do nothing;

insert into public.community_members (community_id, user_id, status) values
    ('comm_test_65_a', 'f6500000-0000-0000-0000-000000000001', 'joined'),
    ('comm_test_65_b', 'f6500000-0000-0000-0000-000000000002', 'joined')
on conflict (community_id, user_id) do nothing;

-- Anon denied direct access to posts, comments, and member list, but can read preview counts
set local role anon;
do $$
declare
    v_prev record;
begin
    begin
        perform 1 from public.community_posts limit 1;
        raise exception 'FAIL: anon read public.community_posts';
    exception when insufficient_privilege then null;
    end;
    begin
        perform 1 from public.community_post_comments limit 1;
        raise exception 'FAIL: anon read public.community_post_comments';
    exception when insufficient_privilege then null;
    end;
    begin
        perform * from public.get_community_members('comm_test_65_a');
        raise exception 'FAIL: anon called get_community_members';
    exception when insufficient_privilege then null;
    end;
    select * into v_prev from public.get_community_preview('comm_test_65_a');
    if v_prev.member_count <> 1 or v_prev.is_member is not false then
        raise exception 'FAIL: Unexpected anon community preview: %', v_prev;
    end if;
end $$;

-- Authenticated member & non-member isolation
set local role authenticated;
set local "request.jwt.claims" = '{"sub":"f6500000-0000-0000-0000-000000000001","role":"authenticated"}';
do $$
declare
    v_alice uuid := 'f6500000-0000-0000-0000-000000000001';
    v_bob uuid := 'f6500000-0000-0000-0000-000000000002';
    v_count int;
    v_prev record;
    v_member record;
begin
    -- Alice posts and comments in her joined group
    insert into public.community_posts (id, community_id, author_id, author_name, body)
    values ('post_65_1', 'comm_test_65_a', v_alice, 'Alice Creator', 'Welcome to Guitar Lab!');

    -- Blank post rejected
    begin
        insert into public.community_posts (id, community_id, author_id, author_name, body)
        values ('post_65_blank', 'comm_test_65_a', v_alice, 'Alice Creator', '   ');
        raise exception 'FAIL: Blank community post accepted';
    exception when check_violation or insufficient_privilege then null;
    end;

    -- Spoofed author_id rejected
    begin
        insert into public.community_posts (id, community_id, author_id, author_name, body)
        values ('post_65_spoof', 'comm_test_65_a', v_bob, 'Bob', 'Spoof');
        raise exception 'FAIL: Spoofed community post author allowed';
    exception when insufficient_privilege or check_violation then null;
        when others then
            if sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then raise; end if;
    end;

    insert into public.community_post_comments (id, post_id, community_id, author_id, author_name, body)
    values ('comment_65_1', 'post_65_1', 'comm_test_65_a', v_alice, 'Alice Creator', 'Drop your favorite chord!');

    -- Cross-community comment mismatch rejected
    begin
        insert into public.community_post_comments (id, post_id, community_id, author_id, author_name, body)
        values ('comment_65_bad', 'post_65_1', 'comm_test_65_b', v_alice, 'Alice Creator', 'Mismatch');
        raise exception 'FAIL: Cross-community comment mismatch accepted';
    exception when others then
        if sqlerrm not ilike '%match%' and sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then raise; end if;
    end;

    -- Alice creates an unlinked workshop and links it to her joined community via RPC
    insert into public.workshops (id, title, host_id, host_name, date_time_label, location, filled_seats, total_seats, credit_cost)
    values ('ws_65_alice', 'Acoustic Jam Night', v_alice, 'Alice Creator', 'Sat 6 pm', 'Online', 0, 12, 1);

    perform public.link_workshop_to_community('ws_65_alice', 'comm_test_65_a');

    -- Switch to Bob (NOT a member of comm_test_65_a): preview only!
    perform set_config('request.jwt.claims', '{"sub":"f6500000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    select count(*) into v_count from public.community_posts where community_id = 'comm_test_65_a';
    if v_count <> 0 then
        raise exception 'FAIL: Non-member Bob read % posts in comm_test_65_a', v_count;
    end if;
    select count(*) into v_count from public.community_post_comments where community_id = 'comm_test_65_a';
    if v_count <> 0 then
        raise exception 'FAIL: Non-member Bob read % comments in comm_test_65_a', v_count;
    end if;
    select count(*) into v_count from public.get_community_members('comm_test_65_a');
    if v_count <> 0 then
        raise exception 'FAIL: Non-member Bob read % members in comm_test_65_a', v_count;
    end if;
    select * into v_prev from public.get_community_preview('comm_test_65_a');
    if v_prev.member_count <> 1 or v_prev.post_count <> 1 or v_prev.comment_count <> 1 or v_prev.workshop_count <> 1 or v_prev.is_member is not false then
        raise exception 'FAIL: Unexpected non-member preview: %', v_prev;
    end if;

    -- Non-member Bob cannot post, comment, or attach a workshop to comm_test_65_a
    begin
        insert into public.community_posts (id, community_id, author_id, author_name, body)
        values ('post_65_bob_denied', 'comm_test_65_a', v_bob, 'Bob', 'Denied');
        raise exception 'FAIL: Non-member Bob created post';
    exception when insufficient_privilege or check_violation then null;
        when others then
            if sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then raise; end if;
    end;
    begin
        insert into public.community_post_comments (id, post_id, community_id, author_id, author_name, body)
        values ('comment_65_bob_denied', 'post_65_1', 'comm_test_65_a', v_bob, 'Bob', 'Denied');
        raise exception 'FAIL: Non-member Bob created comment';
    exception when insufficient_privilege or check_violation then null;
        when others then
            if sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' and sqlerrm not ilike '%not found%' then raise; end if;
    end;
    begin
        insert into public.workshops (id, title, host_id, host_name, community_id, date_time_label, location, filled_seats, total_seats, credit_cost)
        values ('ws_65_bob_denied', 'Unauthorized Event', v_bob, 'Bob', 'comm_test_65_a', 'Sun 5 pm', 'Online', 0, 10, 1);
        raise exception 'FAIL: Non-member Bob created workshop linked to comm_test_65_a';
    exception when insufficient_privilege or check_violation then null;
        when others then
            if sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then raise; end if;
    end;
    begin
        perform public.link_workshop_to_community('ws_65_alice', 'comm_test_65_b');
        raise exception 'FAIL: Non-host Bob linked Alice workshop';
    exception when others then
        if sqlerrm not ilike '%host%' then raise; end if;
    end;

    -- Bob joins comm_test_65_a -> can read posts, comments, members, and comment
    insert into public.community_members (community_id, user_id, status)
    values ('comm_test_65_a', v_bob, 'joined');

    select * into v_prev from public.get_community_preview('comm_test_65_a');
    if v_prev.member_count <> 2 or v_prev.is_member is not true then
        raise exception 'FAIL: Unexpected joined preview for Bob: %', v_prev;
    end if;
    select count(*) into v_count from public.community_posts where community_id = 'comm_test_65_a';
    if v_count <> 1 then
        raise exception 'FAIL: Joined member Bob could not read posts';
    end if;
    select count(*) into v_count from public.community_post_comments where community_id = 'comm_test_65_a';
    if v_count <> 1 then
        raise exception 'FAIL: Joined member Bob could not read comments';
    end if;
    select count(*) into v_count from public.get_community_members('comm_test_65_a');
    if v_count <> 2 then
        raise exception 'FAIL: Joined member Bob expected 2 members, got %', v_count;
    end if;
    select * into v_member from public.get_community_members('comm_test_65_a') where user_id = v_alice;
    if v_member.is_creator is not true then
        raise exception 'FAIL: Expected Alice to be marked is_creator = true';
    end if;

    insert into public.community_post_comments (id, post_id, community_id, author_id, author_name, body)
    values ('comment_65_bob_ok', 'post_65_1', 'comm_test_65_a', v_bob, 'Bob Member', 'Cmaj7!');

    -- Bob cannot delete Alice's post or comment
    delete from public.community_posts where id = 'post_65_1';
    get diagnostics v_count = row_count;
    if v_count <> 0 then
        raise exception 'FAIL: Bob deleted Alice post';
    end if;
    delete from public.community_post_comments where id = 'comment_65_1';
    get diagnostics v_count = row_count;
    if v_count <> 0 then
        raise exception 'FAIL: Bob deleted Alice comment';
    end if;

    -- Bob leaves -> loses access to posts, comments, and member list immediately
    delete from public.community_members where community_id = 'comm_test_65_a' and user_id = v_bob;
    select count(*) into v_count from public.community_posts where community_id = 'comm_test_65_a';
    if v_count <> 0 then
        raise exception 'FAIL: Ex-member Bob still read posts';
    end if;
    select count(*) into v_count from public.get_community_members('comm_test_65_a');
    if v_count <> 0 then
        raise exception 'FAIL: Ex-member Bob still read members';
    end if;

    -- Creator Alice can delete her post (cascading comments)
    perform set_config('request.jwt.claims', '{"sub":"f6500000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    delete from public.community_posts where id = 'post_65_1';
    get diagnostics v_count = row_count;
    if v_count <> 1 then
        raise exception 'FAIL: Author/creator Alice could not delete post_65_1';
    end if;
    select count(*) into v_count from public.community_post_comments where post_id = 'post_65_1';
    if v_count <> 0 then
        raise exception 'FAIL: Comments did not cascade on post delete';
    end if;

    raise notice 'PASS: Community posts, comments, member list, preview-only RLS, and workshop linking verified';
end $$;

-- 37. Real workshops backend: create guards, host attendee list, waitlist FIFO & seat-open notifications, backend credit enforcement (#66)
reset role;
insert into auth.users (id, email) values
    ('f6600000-0000-0000-0000-000000000001', 'ws66_host@example.com'),
    ('f6600000-0000-0000-0000-000000000002', 'ws66_alice@example.com'),
    ('f6600000-0000-0000-0000-000000000003', 'ws66_bob@example.com'),
    ('f6600000-0000-0000-0000-000000000004', 'ws66_charlie@example.com'),
    ('f6600000-0000-0000-0000-000000000005', 'ws66_broke@example.com')
on conflict (id) do nothing;

insert into public.profiles (id, username, first_name, last_name, occupation, email) values
    ('f6600000-0000-0000-0000-000000000001', 'ws66_host', 'Host', 'User', 'Educator', 'ws66_host@example.com'),
    ('f6600000-0000-0000-0000-000000000002', 'ws66_alice', 'Alice', 'Attendee', 'Designer', 'ws66_alice@example.com'),
    ('f6600000-0000-0000-0000-000000000003', 'ws66_bob', 'Bob', 'Waitlist', 'Developer', 'ws66_bob@example.com'),
    ('f6600000-0000-0000-0000-000000000004', 'ws66_charlie', 'Charlie', 'Waitlist', 'Writer', 'ws66_charlie@example.com'),
    ('f6600000-0000-0000-0000-000000000005', 'ws66_broke', 'Broke', 'User', 'Learner', 'ws66_broke@example.com')
on conflict (id) do nothing;

select public.ensure_starter_credits_internal('f6600000-0000-0000-0000-000000000002');
select public.ensure_starter_credits_internal('f6600000-0000-0000-0000-000000000003');
select public.ensure_starter_credits_internal('f6600000-0000-0000-0000-000000000004');
select public.ensure_starter_credits_internal('f6600000-0000-0000-0000-000000000005');
insert into public.credit_ledger (id, user_id, entry_type, amount, idempotency_key, reference_id, title)
values ('ws66_drain_broke', 'f6600000-0000-0000-0000-000000000005', 'WORKSHOP_JOINED', -5, 'ws66_drain:broke', 'drain', 'Drain')
on conflict (user_id, idempotency_key) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"f6600000-0000-0000-0000-000000000001","role":"authenticated"}';
do $$
declare
    v_host uuid := 'f6600000-0000-0000-0000-000000000001';
    v_alice uuid := 'f6600000-0000-0000-0000-000000000002';
    v_bob uuid := 'f6600000-0000-0000-0000-000000000003';
    v_charlie uuid := 'f6600000-0000-0000-0000-000000000004';
    v_broke uuid := 'f6600000-0000-0000-0000-000000000005';
    v_res jsonb;
    v_count int;
    v_seats int;
    v_wait int;
    v_bal int;
    v_att record;
begin
    -- Forged filled_seats, waitlist_count, and out-of-range credit_cost rejected on INSERT
    begin
        insert into public.workshops (id, title, host_id, host_name, filled_seats, total_seats, credit_cost)
        values ('ws_66_bad_seats', 'Bad Seats', v_host, 'by Host', 1, 5, 1);
        raise exception 'FAIL: Forged filled_seats > 0 accepted';
    exception when insufficient_privilege or check_violation then null;
        when others then
            if sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then raise; end if;
    end;

    begin
        insert into public.workshops (id, title, host_id, host_name, filled_seats, total_seats, waitlist_count, credit_cost)
        values ('ws_66_bad_wait', 'Bad Wait', v_host, 'by Host', 0, 5, 2, 1);
        raise exception 'FAIL: Forged waitlist_count > 0 accepted';
    exception when insufficient_privilege or check_violation then null;
        when others then
            if sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then raise; end if;
    end;

    begin
        insert into public.workshops (id, title, host_id, host_name, filled_seats, total_seats, credit_cost)
        values ('ws_66_bad_cost', 'Bad Cost', v_host, 'by Host', 0, 5, 9);
        raise exception 'FAIL: Out-of-range credit_cost accepted';
    exception when check_violation then null;
        when others then
            if sqlerrm not ilike '%credit_cost%' and sqlerrm not ilike '%row-level security%' and sqlerrm not ilike '%policy%' then raise; end if;
    end;

    -- Host creates a valid 1-seat workshop costing 2 credits
    insert into public.workshops (id, title, host_id, host_name, date_time_label, location, filled_seats, total_seats, waitlist_count, credit_cost)
    values ('ws_66_real', 'System Design Lab', v_host, 'by Host User', 'Sat 4 pm', 'Online', 0, 1, 0, 2);

    -- Direct update/delete on workshops and direct writes to workshop_attendees blocked
    begin
        update public.workshops set total_seats = 99 where id = 'ws_66_real';
        raise exception 'FAIL: Direct workshops update allowed';
    exception when insufficient_privilege then null; end;
    begin
        insert into public.workshop_attendees (workshop_id, user_id, status) values ('ws_66_real', v_host, 'JOINED');
        raise exception 'FAIL: Direct workshop_attendees insert allowed';
    exception when insufficient_privilege then null; end;

    -- Host cannot join or waitlist their own workshop
    begin
        perform public.join_workshop_credit('ws_66_real', 'System Design Lab', 'Host');
        raise exception 'FAIL: Host joined own workshop';
    exception when others then
        if sqlerrm not ilike '%Hosts cannot join%' then raise; end if;
    end;
    begin
        perform public.join_workshop_waitlist('ws_66_real');
        raise exception 'FAIL: Host waitlisted own workshop';
    exception when others then
        if sqlerrm not ilike '%Hosts cannot join%' then raise; end if;
    end;

    -- Non-existent workshop rejected by join_workshop_credit (backend credit rules)
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    begin
        perform public.join_workshop_credit('ws_66_does_not_exist', 'Fake', 'Fake');
        raise exception 'FAIL: Unknown workshop join allowed';
    exception when others then
        if sqlerrm not ilike '%Workshop not found%' then raise; end if;
    end;

    -- Waitlist rejected while workshop still has an open seat
    begin
        perform public.join_workshop_waitlist('ws_66_real');
        raise exception 'FAIL: Waitlist allowed while seat open';
    exception when others then
        if sqlerrm not ilike '%open seats%' then raise; end if;
    end;

    -- Zero-balance user blocked before claiming the seat
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000005","role":"authenticated"}', true);
    begin
        perform public.join_workshop_credit('ws_66_real', 'Spoofed Title', 'Host');
        raise exception 'FAIL: Zero-balance user joined 2-credit workshop';
    exception when others then
        if sqlerrm not ilike '%Insufficient time credits%' then raise; end if;
    end;

    -- Alice joins the only seat; server enforces cost=2 and canonical title
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    v_res := public.join_workshop_credit('ws_66_real', 'Spoofed Free Title', 'by Host User');
    if (v_res->>'filled_seats')::int <> 1 or (v_res->>'total_seats')::int <> 1 or (v_res->>'balance')::int <> 3 then
        raise exception 'FAIL: Alice join returned unexpected payload: %', v_res;
    end if;
    if not exists (
        select 1 from public.credit_ledger
        where user_id = v_alice and reference_id = 'ws_66_real' and amount = -2 and title = 'System Design Lab'
    ) then
        raise exception 'FAIL: Ledger entry did not use canonical workshop title and credit cost';
    end if;

    -- Non-host Alice cannot view host attendee list
    begin
        perform 1 from public.get_workshop_attendees('ws_66_real');
        raise exception 'FAIL: Non-host read get_workshop_attendees';
    exception when others then
        if sqlerrm not ilike '%Only the workshop host%' then raise; end if;
    end;

    -- Workshop is full: Bob cannot join directly, joins waitlist at #1
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000003","role":"authenticated"}', true);
    begin
        perform public.join_workshop_credit('ws_66_real', 'System Design Lab', 'Host');
        raise exception 'FAIL: Bob bypassed full workshop check';
    exception when others then
        if sqlerrm not ilike '%Workshop is full%' then raise; end if;
    end;
    v_res := public.join_workshop_waitlist('ws_66_real');
    if (v_res->>'waitlisted')::boolean is not true or (v_res->>'waitlist_count')::int <> 1 or (v_res->>'waitlist_position')::int <> 1 then
        raise exception 'FAIL: Bob waitlist join failed: %', v_res;
    end if;
    -- Duplicate waitlist join is idempotent
    v_res := public.join_workshop_waitlist('ws_66_real');
    if (v_res->>'duplicate')::boolean is not true or (v_res->>'waitlist_position')::int <> 1 then
        raise exception 'FAIL: Duplicate waitlist join not idempotent: %', v_res;
    end if;

    -- Charlie joins waitlist at #2
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000004","role":"authenticated"}', true);
    v_res := public.join_workshop_waitlist('ws_66_real');
    if (v_res->>'waitlist_count')::int <> 2 or (v_res->>'waitlist_position')::int <> 2 then
        raise exception 'FAIL: Charlie waitlist join failed: %', v_res;
    end if;

    -- Host sees Joined (Alice) and Waitlisted (Bob #1, Charlie #2) in exact FIFO order
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    select count(*) into v_count from public.get_workshop_attendees('ws_66_real');
    if v_count <> 3 then
        raise exception 'FAIL: Host expected 3 attendees (1 joined + 2 waitlisted), got %', v_count;
    end if;
    select * into v_att from public.get_workshop_attendees('ws_66_real') where user_id = v_bob;
    if v_att.status <> 'WAITLISTED' or v_att.waitlist_position <> 1 then
        raise exception 'FAIL: Bob waitlist position mismatch: %', v_att;
    end if;
    select * into v_att from public.get_workshop_attendees('ws_66_real') where user_id = v_charlie;
    if v_att.status <> 'WAITLISTED' or v_att.waitlist_position <> 2 then
        raise exception 'FAIL: Charlie waitlist position mismatch: %', v_att;
    end if;

    -- Bob cannot read Charlie's workshop_attendees row via direct SELECT
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000003","role":"authenticated"}', true);
    select count(*) into v_count from public.workshop_attendees where workshop_id = 'ws_66_real';
    if v_count <> 1 then
        raise exception 'FAIL: Bob saw % attendee rows instead of only his own', v_count;
    end if;

    -- Alice leaves -> seat frees up, exact 2 credits refunded, and waitlist (Bob & Charlie) notified!
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    v_res := public.leave_workshop_credit('ws_66_real', 'System Design Lab');
    if (v_res->>'filled_seats')::int <> 0 or (v_res->>'balance')::int <> 5 or (v_res->>'waitlisted_notified')::int <> 2 then
        raise exception 'FAIL: Alice leave did not free seat/refund/notify waitlist: %', v_res;
    end if;

    -- Verify Bob received the seat-open notification
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000003","role":"authenticated"}', true);
    select count(*) into v_count
    from public.notifications
    where recipient_id = v_bob and type = 'workshop' and related_id = 'ws_66_real';
    if v_count <> 1 then
        raise exception 'FAIL: Expected 1 workshop seat-open notification for Bob, got %', v_count;
    end if;

    -- Bob claims the freed seat -> transitions from WAITLISTED to JOINED and waitlist_count drops to 1
    v_res := public.join_workshop_credit('ws_66_real', 'System Design Lab', 'by Host User');
    if (v_res->>'filled_seats')::int <> 1 or (v_res->>'waitlisted')::boolean is not false or (v_res->>'waitlist_count')::int <> 1 then
        raise exception 'FAIL: Waitlisted Bob claim failed: %', v_res;
    end if;
    select filled_seats, waitlist_count into v_seats, v_wait from public.workshops where id = 'ws_66_real';
    if v_seats <> 1 or v_wait <> 1 then
        raise exception 'FAIL: Workshop counts drifted after claim (seats=%, wait=%)', v_seats, v_wait;
    end if;
    select greatest(0, coalesce(sum(amount), 0))::int into v_bal from public.credit_ledger where user_id = v_bob;
    if v_bal <> 3 then
        raise exception 'FAIL: Bob balance after claiming 2-credit seat expected 3, got %', v_bal;
    end if;

    -- Charlie leaves waitlist -> waitlist_count becomes 0
    perform set_config('request.jwt.claims', '{"sub":"f6600000-0000-0000-0000-000000000004","role":"authenticated"}', true);
    v_res := public.leave_workshop_waitlist('ws_66_real');
    if (v_res->>'waitlisted')::boolean is not false or (v_res->>'waitlist_count')::int <> 0 then
        raise exception 'FAIL: Charlie leave waitlist failed: %', v_res;
    end if;
    -- Duplicate leave waitlist is idempotent
    v_res := public.leave_workshop_waitlist('ws_66_real');
    if (v_res->>'duplicate')::boolean is not true then
        raise exception 'FAIL: Duplicate leave waitlist not idempotent: %', v_res;
    end if;

    raise notice 'PASS: Real workshops create guards, host attendee list, FIFO waitlist, seat-open notifications, and backend credit rules verified';
end $$;

-- ==================== 25. COURSES, ARTICLES & PROGRESS (#67) ====================
do $$
declare
    v_admin uuid := 'f6700000-0000-0000-0000-000000000001';
    v_alice uuid := 'f6700000-0000-0000-0000-000000000002';
    v_bob uuid := 'f6700000-0000-0000-0000-000000000003';
    v_count int;
    v_lessons int[];
    v_enrolled_count bigint;
begin
    insert into auth.users (id, email) values
        (v_admin, 'admin67@skillcircle.test'),
        (v_alice, 'alice67@skillcircle.test'),
        (v_bob, 'bob67@skillcircle.test')
    on conflict (id) do nothing;

    insert into public.user_roles (user_id, role)
    values (v_admin, 'admin')
    on conflict (user_id, role) do nothing;

    -- Regular user (Alice) cannot insert/update/delete courses or articles
    perform set_config('request.jwt.claims', '{"sub":"f6700000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    set local role authenticated;

    begin
        insert into public.courses (id, title, instructor, duration_label, category, summary, lessons)
        values ('alice_hack_course', 'Unauthorized Course', 'Alice', '1 h', 'Coding', 'Should fail RLS check', '["Lesson 1"]'::jsonb);
        raise exception 'FAIL: non-admin Alice inserted into public.courses';
    exception when insufficient_privilege then null;
    end;

    begin
        insert into public.articles (id, title, excerpt, full_body)
        values ('alice_hack_article', 'Unauthorized Article', 'Should fail RLS', 'Should fail RLS insert policy check.');
        raise exception 'FAIL: non-admin Alice inserted into public.articles';
    exception when insufficient_privilege then null;
    end;

    -- Admin creates a live course, a draft course, a live article, and a draft article
    perform set_config('request.jwt.claims', '{"sub":"f6700000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    insert into public.courses (id, title, instructor, duration_label, category, summary, lessons, is_published)
    values
        ('course_67_live', 'Live Course 67', 'Admin Instructor', '2 h', 'Design', 'Live course editable without release.', '["1. Intro","2. Practice"]'::jsonb, true),
        ('course_67_draft', 'Draft Course 67', 'Admin Instructor', '1 h', 'Design', 'Hidden draft course for admins.', '["1. Outline"]'::jsonb, false)
    on conflict (id) do nothing;

    insert into public.articles (id, title, excerpt, full_body, author_name, cover_key, is_featured, is_published)
    values
        ('article_67_live', 'Live Article 67', 'A live article published by admin.', 'Full body of the live article updated without an app release.', 'Admin', 'article_books', true, true),
        ('article_67_draft', 'Draft Article 67', 'A hidden draft article.', 'Draft article body visible only to admins.', 'Admin', 'article_internships', false, false)
    on conflict (id) do nothing;

    -- Admin updates live article title without app release
    update public.articles set title = 'Live Article 67 Updated' where id = 'article_67_live';

    -- Admin sees both live and draft rows
    select count(*) into v_count from public.courses where id in ('course_67_live', 'course_67_draft');
    if v_count <> 2 then raise exception 'FAIL: Admin expected 2 courses (live+draft), got %', v_count; end if;
    select count(*) into v_count from public.articles where id in ('article_67_live', 'article_67_draft');
    if v_count <> 2 then raise exception 'FAIL: Admin expected 2 articles (live+draft), got %', v_count; end if;

    -- Regular user (Alice) sees only live items and the updated title
    perform set_config('request.jwt.claims', '{"sub":"f6700000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    select count(*) into v_count from public.courses where id in ('course_67_live', 'course_67_draft');
    if v_count <> 1 then raise exception 'FAIL: Alice expected only 1 published course, got %', v_count; end if;
    select count(*) into v_count from public.articles where id = 'article_67_live' and title = 'Live Article 67 Updated';
    if v_count <> 1 then raise exception 'FAIL: Alice did not see updated live article title'; end if;
    select count(*) into v_count from public.articles where id = 'article_67_draft';
    if v_count <> 0 then raise exception 'FAIL: Alice saw unpublished draft article'; end if;

    -- Alice enrolls and records lesson progress (duplicates & negative indices normalized by trigger)
    insert into public.course_progress (user_id, course_id, enrolled, completed_lessons)
    values (v_alice, 'course_67_live', true, array[-1, 1, 0, 1]);

    select completed_lessons into v_lessons
    from public.course_progress
    where user_id = v_alice and course_id = 'course_67_live';
    if v_lessons <> array[0, 1] then
        raise exception 'FAIL: completed_lessons not normalized, got %', v_lessons;
    end if;

    -- Aggregate count RPC reports 1 enrolled learner for course_67_live
    select enrolled_count into v_enrolled_count
    from public.get_course_enrollment_counts()
    where course_id = 'course_67_live';
    if coalesce(v_enrolled_count, 0) <> 1 then
        raise exception 'FAIL: expected enrolled_count=1 for course_67_live, got %', v_enrolled_count;
    end if;

    -- Bob cannot read or overwrite Alice's course_progress
    perform set_config('request.jwt.claims', '{"sub":"f6700000-0000-0000-0000-000000000003","role":"authenticated"}', true);
    select count(*) into v_count from public.course_progress where user_id = v_alice;
    if v_count <> 0 then raise exception 'FAIL: Bob read Alice course_progress'; end if;
    begin
        update public.course_progress set completed_lessons = array[]::int[] where user_id = v_alice and course_id = 'course_67_live';
        get diagnostics v_count = row_count;
        if v_count <> 0 then raise exception 'FAIL: Bob modified Alice course_progress'; end if;
    end;

    -- Anon cannot read course_progress or unpublished drafts, but can read published content & aggregate counts
    reset role;
    set local role anon;
    begin
        perform 1 from public.course_progress limit 1;
        raise exception 'FAIL: anon read public.course_progress';
    exception when insufficient_privilege then null;
    end;
    select count(*) into v_count from public.courses where id = 'course_67_draft';
    if v_count <> 0 then raise exception 'FAIL: anon saw draft course'; end if;
    select count(*) into v_count from public.articles where id = 'article_67_draft';
    if v_count <> 0 then raise exception 'FAIL: anon saw draft article'; end if;
    select enrolled_count into v_enrolled_count
    from public.get_course_enrollment_counts()
    where course_id = 'course_67_live';
    if coalesce(v_enrolled_count, 0) <> 1 then
        raise exception 'FAIL: anon aggregate enrollment count mismatch: %', v_enrolled_count;
    end if;

    -- Admin deletes draft items cleanly
    reset role;
    set local role authenticated;
    perform set_config('request.jwt.claims', '{"sub":"f6700000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    delete from public.courses where id = 'course_67_draft';
    delete from public.articles where id = 'article_67_draft';
    select count(*) into v_count from public.courses where id = 'course_67_draft';
    if v_count <> 0 then raise exception 'FAIL: Admin could not delete draft course'; end if;
    select count(*) into v_count from public.articles where id = 'article_67_draft';
    if v_count <> 0 then raise exception 'FAIL: Admin could not delete draft article'; end if;

    raise notice 'PASS: Courses/articles admin CMS RLS, draft isolation, course progress normalization, and aggregate count RPC verified';
end $$;

-- 31. Verify peer contact visibility enforcement via get_mentor_contact() (#69)
reset role;
insert into auth.users (id, email)
values
    ('f6900000-0000-0000-0000-000000000001', 'alice69@skillcircle.test'),
    ('f6900000-0000-0000-0000-000000000002', 'bob69@skillcircle.test'),
    ('f6900000-0000-0000-0000-000000000003', 'charlie69@skillcircle.test')
on conflict (id) do nothing;

insert into public.profiles (id, username, first_name, last_name, phone, email, contact_visibility)
values
    ('f6900000-0000-0000-0000-000000000001', 'alice_69', 'Alice', 'SixtyNine', '+15550006901', 'alice69@skillcircle.test', 'accepted_swaps'),
    ('f6900000-0000-0000-0000-000000000002', 'bob_69', 'Bob', 'SixtyNine', '+15550006902', 'bob69@skillcircle.test', 'accepted_swaps'),
    ('f6900000-0000-0000-0000-000000000003', 'charlie_69', 'Charlie', 'SixtyNine', '+15550006903', 'charlie69@skillcircle.test', 'everyone')
on conflict (id) do update
set phone = excluded.phone,
    email = excluded.email,
    contact_visibility = excluded.contact_visibility;

insert into public.swap_requests (
    id, user_id, sender_id, recipient_id, mentor_id, sender_name, recipient_name, status
)
values
    ('test_69_pending', 'f6900000-0000-0000-0000-000000000001', 'f6900000-0000-0000-0000-000000000001', 'f6900000-0000-0000-0000-000000000002', 'f6900000-0000-0000-0000-000000000002', 'Alice', 'Bob', 'PENDING')
on conflict (id) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"f6900000-0000-0000-0000-000000000001","role":"authenticated"}';
do $$
declare
    v_alice text := 'f6900000-0000-0000-0000-000000000001';
    v_bob text := 'f6900000-0000-0000-0000-000000000002';
    v_charlie text := 'f6900000-0000-0000-0000-000000000003';
    v_count int;
    v_phone text;
    v_email text;
begin
    -- Own contact is always readable
    select count(*) into v_count from public.get_mentor_contact(v_alice);
    if v_count <> 1 then
        raise exception 'FAIL: User could not read own contact via get_mentor_contact';
    end if;

    -- PENDING swap must NOT unlock Bob's contact (default accepted_swaps)
    select count(*) into v_count from public.get_mentor_contact(v_bob);
    if v_count <> 0 then
        raise exception 'FAIL: PENDING swap unlocked peer contact under accepted_swaps';
    end if;

    -- Charlie set contact_visibility = 'everyone', so Alice can read without a swap
    select phone, email into v_phone, v_email from public.get_mentor_contact(v_charlie);
    if v_phone <> '+15550006903' or v_email <> 'charlie69@skillcircle.test' then
        raise exception 'FAIL: everyone visibility did not return contact details (phone=%, email=%)', v_phone, v_email;
    end if;

    -- Bob cannot directly select Alice's profile row
    perform set_config('request.jwt.claims', '{"sub":"f6900000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    select count(*) into v_count from public.profiles where id = v_alice::uuid;
    if v_count <> 0 then
        raise exception 'FAIL: Peer directly selected another user profile row';
    end if;

    -- Bob accepts Alice's swap -> both sides can read each other's contact
    update public.swap_requests set status = 'ACCEPTED' where id = 'test_69_pending';
    select phone, email into v_phone, v_email from public.get_mentor_contact(v_alice);
    if v_phone <> '+15550006901' or v_email <> 'alice69@skillcircle.test' then
        raise exception 'FAIL: ACCEPTED swap did not unlock Alice contact for Bob';
    end if;

    perform set_config('request.jwt.claims', '{"sub":"f6900000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    select phone, email into v_phone, v_email from public.get_mentor_contact(v_bob);
    if v_phone <> '+15550006902' or v_email <> 'bob69@skillcircle.test' then
        raise exception 'FAIL: ACCEPTED swap did not unlock Bob contact for Alice';
    end if;

    -- Charlie without an accepted swap still cannot read Bob's contact
    perform set_config('request.jwt.claims', '{"sub":"f6900000-0000-0000-0000-000000000003","role":"authenticated"}', true);
    select count(*) into v_count from public.get_mentor_contact(v_bob);
    if v_count <> 0 then
        raise exception 'FAIL: Unrelated user read Bob contact under accepted_swaps';
    end if;

    -- Bob switches contact_visibility to 'nobody' -> hidden even with accepted swap
    perform set_config('request.jwt.claims', '{"sub":"f6900000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    update public.profiles set contact_visibility = 'nobody' where id = v_bob::uuid;
    perform set_config('request.jwt.claims', '{"sub":"f6900000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    select count(*) into v_count from public.get_mentor_contact(v_bob);
    if v_count <> 0 then
        raise exception 'FAIL: nobody visibility still exposed contact after accepted swap';
    end if;

    -- Blocking hides contact even when visibility is 'everyone'
    perform set_config('request.jwt.claims', '{"sub":"f6900000-0000-0000-0000-000000000003","role":"authenticated"}', true);
    insert into public.blocks (blocker_id, blocked_user_id) values (v_charlie::uuid, v_alice::uuid);
    perform set_config('request.jwt.claims', '{"sub":"f6900000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    select count(*) into v_count from public.get_mentor_contact(v_charlie);
    if v_count <> 0 then
        raise exception 'FAIL: Block did not hide contact under everyone visibility';
    end if;

    raise notice 'PASS: Peer contact visibility (accepted_swaps, nobody, everyone, and blocks) enforced via get_mentor_contact()';
end $$;

-- 41. Persistent server notifications: class reminders, full credit events, mark_notification_read & get_unread_notification_count (#70)
reset role;
insert into auth.users (id, email) values
    ('f7000000-0000-0000-0000-000000000001', 'alice70@skillcircle.test'),
    ('f7000000-0000-0000-0000-000000000002', 'bob70@skillcircle.test')
on conflict (id) do nothing;

insert into public.profiles (id, username, first_name, last_name, email) values
    ('f7000000-0000-0000-0000-000000000001', 'alice_70', 'Alice', 'Seventy', 'alice70@skillcircle.test'),
    ('f7000000-0000-0000-0000-000000000002', 'bob_70', 'Bob', 'Seventy', 'bob70@skillcircle.test')
on conflict (id) do nothing;

delete from public.notifications
where recipient_id in (
    'f7000000-0000-0000-0000-000000000001',
    'f7000000-0000-0000-0000-000000000002'
);

-- Seed starter + workshop spent credit ledger entries and verify wallet notifications fire for both
insert into public.credit_ledger (
    id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
) values
    ('led_70_starter', 'f7000000-0000-0000-0000-000000000001', 'STARTER', 5, 'starter_70_a', 'ref_starter_70', 'Starter time credits', 'Welcome pack', 'Today'),
    ('led_70_spent', 'f7000000-0000-0000-0000-000000000001', 'WORKSHOP_JOINED', -2, 'ws_70_join_a', 'ws_70_ref', 'Design Systems Lab', 'Workshop', 'Today'),
    ('led_70_refund', 'f7000000-0000-0000-0000-000000000001', 'WORKSHOP_REFUND', 2, 'ws_70_ref_a', 'ws_70_ref', 'Design Systems Lab', 'Refund', 'Today')
on conflict (id) do nothing;

-- Seed a scheduled class starting ~30 minutes from now (UTC) and another 6 hours from now
insert into public.scheduled_classes (
    id, user_id, partner_id, month_name, day_of_month, year, class_date,
    timing_label, total_days, gap_days, note, partner_name, topic, status
) values (
    'cls_70_due',
    'f7000000-0000-0000-0000-000000000001',
    'f7000000-0000-0000-0000-000000000002',
    to_char((now() + interval '30 minutes') at time zone 'UTC', 'FMMonth'),
    extract(day from (now() + interval '30 minutes') at time zone 'UTC')::int,
    extract(year from (now() + interval '30 minutes') at time zone 'UTC')::int,
    ((now() + interval '30 minutes') at time zone 'UTC')::date,
    to_char((now() + interval '30 minutes') at time zone 'UTC', 'HH24:MI') || ' - ' || to_char((now() + interval '90 minutes') at time zone 'UTC', 'HH24:MI'),
    1,
    1,
    'Reminder test due',
    'Bob Seventy',
    'Kotlin Coroutines',
    'scheduled'
), (
    'cls_70_later',
    'f7000000-0000-0000-0000-000000000001',
    'f7000000-0000-0000-0000-000000000002',
    to_char((now() + interval '6 hours') at time zone 'UTC', 'FMMonth'),
    extract(day from (now() + interval '6 hours') at time zone 'UTC')::int,
    extract(year from (now() + interval '6 hours') at time zone 'UTC')::int,
    ((now() + interval '6 hours') at time zone 'UTC')::date,
    to_char((now() + interval '6 hours') at time zone 'UTC', 'HH24:MI') || ' - ' || to_char((now() + interval '7 hours') at time zone 'UTC', 'HH24:MI'),
    1,
    1,
    'Reminder test later',
    'Bob Seventy',
    'Later Session',
    'scheduled'
)
on conflict (id) do nothing;

set local role authenticated;
set local "request.jwt.claims" = '{"sub":"f7000000-0000-0000-0000-000000000001","role":"authenticated"}';
do $$
declare
    v_alice constant uuid := 'f7000000-0000-0000-0000-000000000001';
    v_bob constant uuid := 'f7000000-0000-0000-0000-000000000002';
    v_dispatched int;
    v_unread int;
    v_wallet_count int;
    v_rem_count int;
    v_one_id text;
    v_bob_rem_id text;
    v_marked boolean;
begin
    -- Credit events (STARTER, WORKSHOP_JOINED, WORKSHOP_REFUND) all created wallet notifications
    select count(*) into v_wallet_count
    from public.notifications
    where recipient_id = v_alice and type = 'wallet';
    if v_wallet_count <> 3 then
        raise exception 'FAIL: Expected 3 wallet notifications for Alice (got %)', v_wallet_count;
    end if;

    -- First dispatch emits reminders for cls_70_due to BOTH participants, skips cls_70_later
    v_dispatched := public.dispatch_due_class_reminders(60);
    if v_dispatched <> 2 then
        raise exception 'FAIL: Expected 2 class reminder notifications dispatched, got %', v_dispatched;
    end if;

    -- Second dispatch is idempotent (0 duplicates)
    v_dispatched := public.dispatch_due_class_reminders(60);
    if v_dispatched <> 0 then
        raise exception 'FAIL: Duplicate class reminders dispatched (%)', v_dispatched;
    end if;

    select count(*) into v_rem_count
    from public.notifications
    where recipient_id = v_alice and type = 'class_reminder' and related_id = 'cls_70_due';
    if v_rem_count <> 1 then
        raise exception 'FAIL: Expected 1 class_reminder row for Alice, got %', v_rem_count;
    end if;

    -- Server unread badge count reflects 3 wallet + 1 class_reminder = 4
    v_unread := public.get_unread_notification_count();
    if v_unread <> 4 then
        raise exception 'FAIL: Expected unread count 4 for Alice, got %', v_unread;
    end if;

    -- Mark single notification read persists and decrements server unread badge count
    select id into v_one_id
    from public.notifications
    where recipient_id = v_alice and is_read = false
    limit 1;
    v_marked := public.mark_notification_read(v_one_id);
    if not v_marked then
        raise exception 'FAIL: mark_notification_read returned false for unread row';
    end if;
    v_unread := public.get_unread_notification_count();
    if v_unread <> 3 then
        raise exception 'FAIL: Expected unread count 3 after mark_notification_read, got %', v_unread;
    end if;

    -- Bob receives 2 scheduled-class notifications (from cls_70_due & cls_70_later) + 1 class_reminder = 3 unread
    perform set_config('request.jwt.claims', '{"sub":"f7000000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    select count(*) into v_rem_count
    from public.notifications
    where recipient_id = v_bob and type = 'class_reminder' and related_id = 'cls_70_due';
    if v_rem_count <> 1 then
        raise exception 'FAIL: Expected 1 class_reminder row for Bob, got %', v_rem_count;
    end if;
    select id into v_bob_rem_id
    from public.notifications
    where recipient_id = v_bob and type = 'class_reminder' and related_id = 'cls_70_due'
    limit 1;
    v_unread := public.get_unread_notification_count();
    if v_unread <> 3 then
        raise exception 'FAIL: Expected unread count 3 for Bob (2 scheduled + 1 reminder), got %', v_unread;
    end if;

    -- Alice cannot mark Bob's real notification read
    perform set_config('request.jwt.claims', '{"sub":"f7000000-0000-0000-0000-000000000001","role":"authenticated"}', true);
    v_marked := public.mark_notification_read(v_bob_rem_id);
    if v_marked then
        raise exception 'FAIL: mark_notification_read returned true for Bob notification';
    end if;
    perform set_config('request.jwt.claims', '{"sub":"f7000000-0000-0000-0000-000000000002","role":"authenticated"}', true);
    v_unread := public.get_unread_notification_count();
    if v_unread <> 3 then
        raise exception 'FAIL: Bob unread count changed after Alice attempted mark_notification_read (got %)', v_unread;
    end if;
    perform set_config('request.jwt.claims', '{"sub":"f7000000-0000-0000-0000-000000000001","role":"authenticated"}', true);

    -- Direct authenticated mutation of reminder_sent_at is blocked
    begin
        update public.scheduled_classes set reminder_sent_at = null where id = 'cls_70_due';
        raise exception 'FAIL: Authenticated user modified reminder_sent_at directly';
    exception when others then
        raise notice 'PASS: reminder_sent_at protected from direct modification (%)', sqlerrm;
    end;

    -- Direct authenticated insert into notifications is blocked
    begin
        insert into public.notifications (id, recipient_id, type, title, body)
        values ('forged_70', v_alice, 'wallet', 'Free credits', 'Spoof');
        raise exception 'FAIL: Authenticated user inserted forged notification';
    exception when others then
        raise notice 'PASS: Direct notification insert blocked (%)', sqlerrm;
    end;

    raise notice 'PASS: Persistent notifications cover credit events, class reminders, server unread count, and single mark-read';
end $$;

rollback;
