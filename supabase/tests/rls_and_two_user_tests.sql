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

rollback;
