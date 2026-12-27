-- SkillCircle Supabase Database Schema, RLS Policies, Indexes, Storage & Seed Data (Idempotent)

-- 1. PROFILES
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    username text not null default '',
    first_name text not null default '',
    last_name text not null default '',
    phone text not null default '',
    email text not null default '',
    dob_day int not null default 6,
    dob_month int not null default 4,
    dob_year int not null default 2003,
    occupation text not null default '',
    skill_owned text not null default '',
    experience_years int not null default 0,
    location text not null default '',
    work_link text not null default '',
    description text not null default '',
    achievements text not null default '',
    avatar_url text not null default '',
    secondary_avatar_url text not null default '',
    swaps_count int not null default 0,
    likes_count int not null default 0,
    rating double precision not null default 0,
    language text not null default 'English',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.profiles add column if not exists username text not null default '';
alter table public.profiles add column if not exists rating double precision not null default 0;
alter table public.profiles add column if not exists preferred_swap_mode text not null default 'Both';
alter table public.profiles add column if not exists free_days int[] not null default '{0,2,4,5}';

update public.profiles
set
    swaps_count = greatest(0, coalesce(swaps_count, 0)),
    likes_count = greatest(0, coalesce(likes_count, 0)),
    rating = least(5, greatest(0, coalesce(rating, 0)))
where swaps_count < 0
   or likes_count < 0
   or rating < 0
   or rating > 5
   or swaps_count is null
   or likes_count is null
   or rating is null;

do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conname = 'profiles_stats_bounds_check'
          and conrelid = 'public.profiles'::regclass
    ) then
        alter table public.profiles
            add constraint profiles_stats_bounds_check
            check (swaps_count >= 0 and likes_count >= 0 and rating >= 0 and rating <= 5);
    end if;
end $$;

do $$
begin
    update public.profiles p
    set username = lower(ltrim(btrim(coalesce(u.raw_user_meta_data->>'username', '')), '@'))
    from auth.users u
    where p.id = u.id
      and btrim(p.username) = ''
      and btrim(coalesce(u.raw_user_meta_data->>'username', '')) <> ''
      and not exists (
          select 1 from public.profiles p2
          where lower(p2.username) = lower(ltrim(btrim(coalesce(u.raw_user_meta_data->>'username', '')), '@'))
            and p2.id <> p.id
      );
exception when unique_violation then null;
end $$;

create unique index if not exists idx_profiles_username_unique
    on public.profiles (lower(username))
    where btrim(username) <> '';

create index if not exists idx_profiles_username_search
    on public.profiles (lower(username) text_pattern_ops);

alter table public.profiles enable row level security;

drop policy if exists "Profiles are viewable by authenticated users" on public.profiles;
drop policy if exists "Users can view own profile" on public.profiles;
create policy "Users can view own profile"
    on public.profiles for select
    to authenticated
    using ((select auth.uid()) = id);

drop policy if exists "Users can insert own profile" on public.profiles;
create policy "Users can insert own profile"
    on public.profiles for insert
    to authenticated
    with check (
        (select auth.uid()) = id
        and swaps_count = 0
        and likes_count = 0
        and rating = 0
    );

drop policy if exists "Users can update own profile" on public.profiles;
create policy "Users can update own profile"
    on public.profiles for update
    to authenticated
    using ((select auth.uid()) = id)
    with check ((select auth.uid()) = id);

-- Protect backend-controlled profile fields (counts, rating, timestamps)
-- via both column-level privileges and a BEFORE INSERT/UPDATE trigger guard.
revoke insert, update, delete, truncate on table public.profiles from public, anon, authenticated;
revoke insert (swaps_count, likes_count, rating, created_at, updated_at)
    on table public.profiles from public, anon, authenticated;
revoke update (swaps_count, likes_count, rating, created_at, updated_at)
    on table public.profiles from public, anon, authenticated;
grant select on table public.profiles to authenticated;
grant insert (
    id,
    username,
    first_name,
    last_name,
    phone,
    email,
    dob_day,
    dob_month,
    dob_year,
    occupation,
    skill_owned,
    experience_years,
    location,
    work_link,
    description,
    achievements,
    avatar_url,
    secondary_avatar_url,
    language
) on table public.profiles to authenticated;
grant update (
    id,
    username,
    first_name,
    last_name,
    phone,
    email,
    dob_day,
    dob_month,
    dob_year,
    occupation,
    skill_owned,
    experience_years,
    location,
    work_link,
    description,
    achievements,
    avatar_url,
    secondary_avatar_url,
    language
) on table public.profiles to authenticated;

create or replace function public.enforce_profile_trusted_fields()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if tg_op = 'INSERT' then
        if current_user in ('anon', 'authenticated') then
            if coalesce(new.swaps_count, 0) is distinct from 0
               or coalesce(new.likes_count, 0) is distinct from 0
               or coalesce(new.rating, 0) is distinct from 0 then
                raise exception 'Profile counts and rating are backend controlled';
            end if;
            new.swaps_count := 0;
            new.likes_count := 0;
            new.rating := 0;
            new.created_at := now();
        end if;
        new.updated_at := now();
        return new;
    end if;

    if current_user in ('anon', 'authenticated') then
        if new.id is distinct from old.id
           or new.swaps_count is distinct from old.swaps_count
           or new.likes_count is distinct from old.likes_count
           or new.rating is distinct from old.rating
           or new.created_at is distinct from old.created_at then
            raise exception 'Profile counts and rating are backend controlled';
        end if;
    end if;
    new.updated_at := now();
    return new;
end;
$$;

revoke execute on function public.enforce_profile_trusted_fields() from public, anon, authenticated;

drop trigger if exists trg_profiles_trusted_fields on public.profiles;
create trigger trg_profiles_trusted_fields
    before insert or update on public.profiles
    for each row execute procedure public.enforce_profile_trusted_fields();

-- Remove deprecated premium flag and plan id columns (#68) after updating
-- the insert policy and trigger above so existing databases migrate cleanly.
alter table public.profiles drop column if exists is_premium;
alter table public.profiles drop column if exists selected_plan_id;

-- Public member search by username/name without exposing private email/phone columns.
-- Escapes SQL LIKE wildcards (\\, %, _) and supports limit/offset pagination (#39).
-- Extended in section 13e (after public.reviews is created) to include real rating & reviews_count.
create or replace function public.escape_like_pattern(raw_text text)
returns text
language sql
immutable
set search_path = ''
as $$
    select replace(replace(replace(coalesce(raw_text, ''), '\', '\\'), '%', '\%'), '_', '\_');
$$;

revoke execute on function public.escape_like_pattern(text) from public, anon, authenticated;

drop function if exists public.search_members(text);
drop function if exists public.search_members(text, int, int);
create or replace function public.search_members(
    search_query text default '',
    page_limit int default 25,
    page_offset int default 0
)
returns table (
    id uuid,
    username text,
    first_name text,
    last_name text,
    occupation text,
    skill_owned text,
    experience_years int,
    location text,
    work_link text,
    description text,
    achievements text,
    avatar_url text,
    swaps_count int,
    likes_count int,
    language text,
    preferred_swap_mode text,
    free_days int[]
)
language sql
security definer
set search_path = ''
as $$
    select
        p.id,
        p.username,
        p.first_name,
        p.last_name,
        p.occupation,
        p.skill_owned,
        p.experience_years,
        p.location,
        p.work_link,
        p.description,
        p.achievements,
        p.avatar_url,
        p.swaps_count,
        p.likes_count,
        p.language,
        p.preferred_swap_mode,
        p.free_days
    from public.profiles p
    where (
        btrim(coalesce(search_query, '')) = ''
        or (
            ltrim(btrim(search_query), '@') <> ''
            and lower(p.username) like '%' || public.escape_like_pattern(lower(ltrim(btrim(search_query), '@'))) || '%' escape '\'
        )
        or lower(trim(p.first_name || ' ' || p.last_name)) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
        or lower(p.occupation) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
        or lower(p.skill_owned) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
    )
    and (btrim(p.username) <> '' or btrim(p.first_name) <> '')
    and (
        p.id is distinct from (select auth.uid())
        or (
            btrim(p.username) <> ''
            and lower(p.username) = lower(ltrim(btrim(coalesce(search_query, '')), '@'))
        )
    )
    order by
        case
            when ltrim(btrim(coalesce(search_query, '')), '@') <> ''
                 and lower(p.username) = lower(ltrim(btrim(coalesce(search_query, '')), '@'))
            then 0
            else 1
        end,
        p.updated_at desc,
        p.id asc
    limit least(greatest(coalesce(page_limit, 25), 1), 50)
    offset greatest(coalesce(page_offset, 0), 0);
$$;

revoke execute on function public.search_members(text, int, int) from public, anon;
grant execute on function public.search_members(text, int, int) to authenticated;

-- Auto-create profile row on auth.users signup
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.profiles (id, username, email, first_name, last_name)
    values (
        new.id,
        lower(ltrim(btrim(coalesce(new.raw_user_meta_data->>'username', '')), '@')),
        coalesce(new.email, ''),
        coalesce(new.raw_user_meta_data->>'first_name', ''),
        coalesce(new.raw_user_meta_data->>'last_name', '')
    )
    on conflict (id) do update
        set username = case
            when btrim(public.profiles.username) = '' then excluded.username
            else public.profiles.username
        end;
    return new;
end;
$$;

revoke execute on function public.handle_new_user() from public, anon, authenticated;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute procedure public.handle_new_user();

-- 1b. USER ROLES (Service-role managed; read-only for clients)
-- Grant admin via SQL / service role only, e.g.:
--   insert into public.user_roles (user_id, role) values ('<user-uuid>', 'admin') on conflict do nothing;
create table if not exists public.user_roles (
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null,
    granted_at timestamptz not null default now(),
    primary key (user_id, role),
    constraint user_roles_role_check check (role in ('user', 'admin'))
);

create index if not exists idx_user_roles_user_id on public.user_roles (user_id);

alter table public.user_roles enable row level security;

drop policy if exists "Users can view own roles" on public.user_roles;
create policy "Users can view own roles"
    on public.user_roles for select
    to authenticated
    using ((select auth.uid()) = user_id);

revoke all on table public.user_roles from public, anon;
revoke insert, update, delete, truncate on table public.user_roles from authenticated;
grant select on table public.user_roles to authenticated;

create or replace function public.enforce_user_roles_write_guard()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if current_user in ('anon', 'authenticated') then
        raise exception 'User roles can only be modified by the service role';
    end if;
    return case when tg_op = 'DELETE' then old else new end;
end;
$$;

revoke execute on function public.enforce_user_roles_write_guard() from public, anon, authenticated;

drop trigger if exists trg_user_roles_write_guard on public.user_roles;
create trigger trg_user_roles_write_guard
    before insert or update or delete on public.user_roles
    for each row execute procedure public.enforce_user_roles_write_guard();

-- Trusted role check: evaluates service-role managed public.user_roles or backend JWT app_metadata only.
-- Never trusts user_metadata, email substrings, or editable profile fields such as occupation.
create or replace function public.is_current_user_admin()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select case
        when (select auth.uid()) is null then false
        else (
            exists (
                select 1
                from public.user_roles ur
                where ur.user_id = (select auth.uid())
                  and ur.role = 'admin'
            )
            or lower(btrim(coalesce((select auth.jwt()) -> 'app_metadata' ->> 'role', ''))) = 'admin'
            or exists (
                select 1
                from jsonb_array_elements_text(
                    case
                        when jsonb_typeof((select auth.jwt()) -> 'app_metadata' -> 'roles') = 'array'
                            then (select auth.jwt()) -> 'app_metadata' -> 'roles'
                        else '[]'::jsonb
                    end
                ) as r(val)
                where lower(btrim(r.val)) = 'admin'
            )
        )
    end;
$$;

revoke execute on function public.is_current_user_admin() from public, anon;
grant execute on function public.is_current_user_admin() to authenticated;

create or replace function public.get_current_user_roles()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_roles text[];
begin
    if v_uid is null then
        return jsonb_build_object('is_admin', false, 'roles', '[]'::jsonb);
    end if;

    select coalesce(array_agg(distinct ur.role order by ur.role), '{}')
      into v_roles
    from public.user_roles ur
    where ur.user_id = v_uid;

    return jsonb_build_object(
        'is_admin', public.is_current_user_admin(),
        'roles', to_jsonb(v_roles)
    );
end;
$$;

revoke execute on function public.get_current_user_roles() from public, anon;
grant execute on function public.get_current_user_roles() to authenticated;

-- 2. MENTORS CATALOG (Public Read — safe columns only; contact details isolated in mentor_contacts)
create table if not exists public.mentors (
    id text primary key,
    name text not null,
    role text not null,
    rating double precision not null default 4.5,
    experience_years int not null default 1,
    likes_label text not null default '0',
    swaps_label text not null default '0',
    reviews_count int not null default 0,
    avatar_key text not null default 'avatar_robbie',
    linkedin_url text not null default '',
    description text not null default '',
    achievements jsonb not null default '[]'::jsonb,
    category_tags jsonb not null default '[]'::jsonb
);

-- Private mentor contact details (never publicly/anon readable; shared only after accepted swap or explicit consent)
create table if not exists public.mentor_contacts (
    mentor_id text primary key references public.mentors(id) on delete cascade,
    phone text not null default '',
    email text not null default '',
    allow_contact_share boolean not null default false,
    updated_at timestamptz not null default now()
);

-- Migrate legacy phone/email columns out of public.mentors into public.mentor_contacts idempotently
do $$
begin
    if exists (
        select 1
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'mentors'
          and column_name = 'phone'
    ) and exists (
        select 1
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'mentors'
          and column_name = 'email'
    ) then
        execute $sql$
            insert into public.mentor_contacts (mentor_id, phone, email, allow_contact_share)
            select
                m.id,
                coalesce(m.phone, ''),
                coalesce(m.email, ''),
                false
            from public.mentors m
            on conflict (mentor_id) do update
            set
                phone = case
                    when btrim(public.mentor_contacts.phone) = '' then excluded.phone
                    else public.mentor_contacts.phone
                end,
                email = case
                    when btrim(public.mentor_contacts.email) = '' then excluded.email
                    else public.mentor_contacts.email
                end,
                updated_at = now()
        $sql$;
    elsif exists (
        select 1
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'mentors'
          and column_name = 'phone'
    ) then
        execute $sql$
            insert into public.mentor_contacts (mentor_id, phone, allow_contact_share)
            select m.id, coalesce(m.phone, ''), false
            from public.mentors m
            on conflict (mentor_id) do update
            set
                phone = case
                    when btrim(public.mentor_contacts.phone) = '' then excluded.phone
                    else public.mentor_contacts.phone
                end,
                updated_at = now()
        $sql$;
    elsif exists (
        select 1
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'mentors'
          and column_name = 'email'
    ) then
        execute $sql$
            insert into public.mentor_contacts (mentor_id, email, allow_contact_share)
            select m.id, coalesce(m.email, ''), false
            from public.mentors m
            on conflict (mentor_id) do update
            set
                email = case
                    when btrim(public.mentor_contacts.email) = '' then excluded.email
                    else public.mentor_contacts.email
                end,
                updated_at = now()
        $sql$;
    end if;
end $$;

alter table public.mentors drop column if exists phone;
alter table public.mentors drop column if exists email;

alter table public.mentors enable row level security;
revoke insert, update, delete, truncate on table public.mentors from public, anon, authenticated;
grant select on table public.mentors to anon, authenticated;

drop policy if exists "Mentors readable by everyone" on public.mentors;
create policy "Mentors readable by everyone"
    on public.mentors for select
    to anon, authenticated
    using (true);

-- Explicit safe public view for catalog mentors (no phone/email columns)
create or replace view public.mentors_public
with (security_invoker = true) as
select
    id,
    name,
    role,
    rating,
    experience_years,
    likes_label,
    swaps_label,
    reviews_count,
    avatar_key,
    linkedin_url,
    description,
    achievements,
    category_tags
from public.mentors;

revoke all on table public.mentors_public from public, anon, authenticated;
grant select on table public.mentors_public to anon, authenticated;

-- Lock down private contact table completely; access only via service role or get_mentor_contact() RPC
alter table public.mentor_contacts enable row level security;
revoke all on table public.mentor_contacts from public, anon, authenticated;

-- 3. COURSES CATALOG (Public Read, Admin Managed #67)
create table if not exists public.courses (
    id text primary key,
    title text not null,
    instructor text not null,
    students_label text not null default '',
    duration_label text not null,
    thumbnail_key text not null default 'course_ux_designer',
    category text not null,
    summary text not null,
    lessons jsonb not null default '[]'::jsonb,
    is_published boolean not null default true,
    updated_at timestamptz not null default now()
);

alter table public.courses add column if not exists is_published boolean not null default true;
alter table public.courses add column if not exists updated_at timestamptz not null default now();

alter table public.courses enable row level security;

drop policy if exists "Courses readable by everyone" on public.courses;
drop policy if exists "Courses readable by anon" on public.courses;
drop policy if exists "Courses readable by authenticated" on public.courses;
drop policy if exists "Admins insert courses" on public.courses;
drop policy if exists "Admins update courses" on public.courses;
drop policy if exists "Admins delete courses" on public.courses;

create policy "Courses readable by anon"
    on public.courses for select
    to anon
    using (is_published = true);

create policy "Courses readable by authenticated"
    on public.courses for select
    to authenticated
    using (is_published = true or public.is_current_user_admin());

create policy "Admins insert courses"
    on public.courses for insert
    to authenticated
    with check (public.is_current_user_admin());

create policy "Admins update courses"
    on public.courses for update
    to authenticated
    using (public.is_current_user_admin())
    with check (public.is_current_user_admin());

create policy "Admins delete courses"
    on public.courses for delete
    to authenticated
    using (public.is_current_user_admin());

grant select on table public.courses to anon, authenticated;
grant insert, update, delete on table public.courses to authenticated;

-- 4. COMMUNITIES & MEMBERSHIPS
create table if not exists public.communities (
    id text primary key,
    name text not null,
    category text not null,
    description text not null,
    member_count_label text not null default '10+',
    badge_count_label text,
    created_by uuid references auth.users(id) on delete set null,
    created_at timestamptz not null default now()
);

create index if not exists idx_communities_created_by on public.communities (created_by);

alter table public.communities enable row level security;

drop policy if exists "Communities readable by everyone" on public.communities;
create policy "Communities readable by everyone"
    on public.communities for select
    to anon, authenticated
    using (true);

drop policy if exists "Authenticated users can create communities" on public.communities;
create policy "Authenticated users can create communities"
    on public.communities for insert
    to authenticated
    with check ((select auth.uid()) = created_by);

create table if not exists public.community_members (
    community_id text not null references public.communities(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    status text not null default 'joined',
    created_at timestamptz not null default now(),
    primary key (community_id, user_id)
);

create index if not exists idx_community_members_user_id on public.community_members (user_id);

alter table public.community_members enable row level security;

drop policy if exists "Users manage own community memberships" on public.community_members;
create policy "Users manage own community memberships"
    on public.community_members for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- 5. SWAP REQUESTS (Bidirectional peer-to-peer realtime swap requests)
create table if not exists public.swap_requests (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    sender_id uuid references auth.users(id) on delete cascade,
    recipient_id uuid references auth.users(id) on delete cascade,
    mentor_id text not null,
    sender_name text not null default '',
    recipient_name text not null default '',
    teach_skill text not null default '',
    learn_skill text not null default '',
    proposed_time text not null default '',
    mode text not null default '',
    message text not null default '',
    is_sent_by_me boolean not null default true,
    status text not null default 'PENDING',
    note text not null default 'Skill swap request',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.swap_requests add column if not exists sender_id uuid references auth.users(id) on delete cascade;
alter table public.swap_requests add column if not exists recipient_id uuid references auth.users(id) on delete cascade;
alter table public.swap_requests add column if not exists sender_name text not null default '';
alter table public.swap_requests add column if not exists recipient_name text not null default '';
alter table public.swap_requests add column if not exists teach_skill text not null default '';
alter table public.swap_requests add column if not exists learn_skill text not null default '';
alter table public.swap_requests add column if not exists proposed_time text not null default '';
alter table public.swap_requests add column if not exists mode text not null default '';
alter table public.swap_requests add column if not exists message text not null default '';
alter table public.swap_requests add column if not exists updated_at timestamptz not null default now();

-- Backfill sender_id, recipient_id, and structured proposal fields for existing rows
do $$
begin
    update public.swap_requests
    set sender_id = user_id
    where sender_id is null;

    update public.swap_requests s
    set recipient_id = u.id
    from auth.users u
    where s.recipient_id is null
      and s.mentor_id is not null
      and s.mentor_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
      and u.id = s.mentor_id::uuid
      and u.id <> coalesce(s.sender_id, s.user_id);

    update public.swap_requests
    set
        teach_skill = case
            when btrim(teach_skill) = '' then btrim(split_part(split_part(split_part(note, '|', 1), '•', 1), '↔', 1))
            else teach_skill
        end,
        learn_skill = case
            when btrim(learn_skill) = '' then btrim(split_part(split_part(split_part(note, '|', 1), '•', 1), '↔', 2))
            else learn_skill
        end,
        proposed_time = case
            when btrim(proposed_time) = '' then btrim(split_part(split_part(note, '|', 1), '•', 2))
            else proposed_time
        end,
        mode = case
            when btrim(mode) = '' then btrim(split_part(split_part(note, '|', 1), '•', 3))
            else mode
        end,
        message = case
            when btrim(message) = '' and position('|' in note) > 0 then btrim(substr(note, position('|' in note) + 1))
            else message
        end
    where note like '%↔%'
      and (
          btrim(teach_skill) = ''
          or btrim(learn_skill) = ''
          or btrim(proposed_time) = ''
          or btrim(mode) = ''
          or (btrim(message) = '' and position('|' in note) > 0)
      );
end $$;

do $$
begin
    -- Remove any legacy self-swap rows before enforcing the self-request check constraint
    delete from public.swap_requests
    where (recipient_id is not null and (recipient_id = user_id or recipient_id = sender_id))
       or lower(btrim(mentor_id)) = lower(user_id::text)
       or (sender_id is not null and lower(btrim(mentor_id)) = lower(sender_id::text));

    -- Deduplicate legacy pending/seen requests to the same sender+target, keeping the latest
    with ranked_sender_target as (
        select
            id,
            row_number() over (
                partition by coalesce(sender_id, user_id), lower(btrim(mentor_id))
                order by updated_at desc, created_at desc, id desc
            ) as rn
        from public.swap_requests
        where status in ('PENDING', 'SEEN')
    )
    delete from public.swap_requests sr
    using ranked_sender_target r
    where sr.id = r.id
      and r.rn > 1;

    -- Deduplicate legacy pending/seen requests for the same unordered peer pair, keeping the latest
    with ranked_pair as (
        select
            id,
            row_number() over (
                partition by least(coalesce(sender_id, user_id), recipient_id),
                             greatest(coalesce(sender_id, user_id), recipient_id)
                order by updated_at desc, created_at desc, id desc
            ) as rn
        from public.swap_requests
        where recipient_id is not null
          and status in ('PENDING', 'SEEN')
    )
    delete from public.swap_requests sr
    using ranked_pair r
    where sr.id = r.id
      and r.rn > 1;

    if not exists (
        select 1 from pg_constraint
        where conname = 'swap_requests_status_check'
          and conrelid = 'public.swap_requests'::regclass
    ) then
        alter table public.swap_requests
            add constraint swap_requests_status_check
            check (status in ('PENDING', 'SEEN', 'ACCEPTED', 'DECLINED'));
    end if;

    if not exists (
        select 1 from pg_constraint
        where conname = 'swap_requests_no_self_request'
          and conrelid = 'public.swap_requests'::regclass
    ) then
        alter table public.swap_requests
            add constraint swap_requests_no_self_request
            check (
                (recipient_id is null or (recipient_id <> user_id and (sender_id is null or recipient_id <> sender_id)))
                and lower(btrim(mentor_id)) <> lower(user_id::text)
                and (sender_id is null or lower(btrim(mentor_id)) <> lower(sender_id::text))
            );
    end if;
end $$;

create or replace function public.enforce_swap_request_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if tg_op = 'INSERT' then
        if new.sender_id is null then
            new.sender_id := new.user_id;
        end if;
        if new.user_id is null then
            new.user_id := new.sender_id;
        end if;
        if new.sender_id is distinct from new.user_id then
            raise exception 'sender_id must match user_id';
        end if;
        if (new.recipient_id is not null and (new.recipient_id = new.user_id or new.recipient_id = new.sender_id))
           or lower(btrim(new.mentor_id)) = lower(new.user_id::text) then
            raise exception 'You cannot send a swap request to yourself';
        end if;
        new.updated_at := now();
        return new;
    end if;

    -- On UPDATE, authenticated callers may only transition status (and updated_at)
    if (select auth.uid()) is not null then
        if new.id is distinct from old.id
           or new.user_id is distinct from old.user_id
           or new.sender_id is distinct from old.sender_id
           or new.recipient_id is distinct from old.recipient_id
           or new.mentor_id is distinct from old.mentor_id
           or new.sender_name is distinct from old.sender_name
           or new.recipient_name is distinct from old.recipient_name
           or new.teach_skill is distinct from old.teach_skill
           or new.learn_skill is distinct from old.learn_skill
           or new.proposed_time is distinct from old.proposed_time
           or new.mode is distinct from old.mode
           or new.message is distinct from old.message
           or new.is_sent_by_me is distinct from old.is_sent_by_me
           or new.note is distinct from old.note
           or new.created_at is distinct from old.created_at then
            raise exception 'Only swap status can be updated';
        end if;
    end if;
    new.updated_at := now();
    return new;
end;
$$;

revoke execute on function public.enforce_swap_request_invariants() from public, anon, authenticated;

drop trigger if exists trg_swap_requests_invariants on public.swap_requests;
create trigger trg_swap_requests_invariants
    before insert or update on public.swap_requests
    for each row execute procedure public.enforce_swap_request_invariants();

create index if not exists idx_swap_requests_user_id on public.swap_requests (user_id);
create index if not exists idx_swap_requests_sender_id on public.swap_requests (sender_id);
create index if not exists idx_swap_requests_recipient_id on public.swap_requests (recipient_id);
create index if not exists idx_swap_requests_updated_at on public.swap_requests (updated_at desc);

-- Prevent duplicate pending/seen requests to the same target (including non-UUID catalog mentors)
create unique index if not exists idx_swap_requests_unique_pending_sender_target
    on public.swap_requests (coalesce(sender_id, user_id), lower(btrim(mentor_id)))
    where status in ('PENDING', 'SEEN');

-- Prevent simultaneous opposite pending/seen requests between the same pair of users
create unique index if not exists idx_swap_requests_unique_pending_pair
    on public.swap_requests (
        least(coalesce(sender_id, user_id), recipient_id),
        greatest(coalesce(sender_id, user_id), recipient_id)
    )
    where recipient_id is not null and status in ('PENDING', 'SEEN');

alter table public.swap_requests enable row level security;

drop policy if exists "Users manage own swap requests" on public.swap_requests;
drop policy if exists "Participants can view swap requests" on public.swap_requests;
create policy "Participants can view swap requests"
    on public.swap_requests for select
    to authenticated
    using (
        (select auth.uid()) = sender_id
        or (select auth.uid()) = user_id
        or (select auth.uid()) = recipient_id
    );

drop policy if exists "Senders can create swap requests" on public.swap_requests;
create policy "Senders can create swap requests"
    on public.swap_requests for insert
    to authenticated
    with check (
        (select auth.uid()) = user_id
        and (sender_id is null or (select auth.uid()) = sender_id)
        and (recipient_id is null or recipient_id <> (select auth.uid()))
        and lower(btrim(mentor_id)) <> lower((select auth.uid())::text)
        and status in ('PENDING', 'SEEN')
    );

drop policy if exists "Participants can update swap requests" on public.swap_requests;
drop policy if exists "Recipients can respond to swap requests" on public.swap_requests;
create policy "Recipients can respond to swap requests"
    on public.swap_requests for update
    to authenticated
    using (
        (select auth.uid()) = recipient_id
        and status in ('PENDING', 'SEEN')
    )
    with check (
        (select auth.uid()) = recipient_id
        and status in ('ACCEPTED', 'DECLINED', 'SEEN')
    );

drop policy if exists "Participants can delete swap requests" on public.swap_requests;
drop policy if exists "Senders can withdraw pending swap requests" on public.swap_requests;
create policy "Senders can withdraw pending swap requests"
    on public.swap_requests for delete
    to authenticated
    using (
        (
            (select auth.uid()) = sender_id
            or (select auth.uid()) = user_id
        )
        and status in ('PENDING', 'SEEN')
    );

-- Controlled mentor contact access: requires authenticated caller AND either
-- explicit consent (allow_contact_share = true) or an accepted swap with the mentor.
-- Rejects colluding-account spoofing by requiring recipient_id IS NULL for catalog
-- mentor IDs (which only backend/service role can accept) or recipient_id = mentor_id.
create or replace function public.get_mentor_contact(p_mentor_id text)
returns table (
    mentor_id text,
    phone text,
    email text
)
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_target_id text := btrim(coalesce(p_mentor_id, ''));
begin
    if v_uid is null or v_target_id = '' then
        return;
    end if;

    return query
    select
        mc.mentor_id,
        mc.phone,
        mc.email
    from public.mentor_contacts mc
    where lower(mc.mentor_id) = lower(v_target_id)
      and (
          mc.allow_contact_share = true
          or exists (
              select 1
              from public.swap_requests sr
              where sr.status = 'ACCEPTED'
                and (
                    (
                        (sr.sender_id = v_uid or sr.user_id = v_uid)
                        and (
                            (sr.recipient_id is null and lower(btrim(sr.mentor_id)) = lower(mc.mentor_id))
                            or (sr.recipient_id is not null and lower(sr.recipient_id::text) = lower(mc.mentor_id))
                        )
                    )
                    or (
                        sr.recipient_id = v_uid
                        and lower(coalesce(sr.sender_id, sr.user_id)::text) = lower(mc.mentor_id)
                    )
                )
          )
      )
    limit 1;
end;
$$;

revoke execute on function public.get_mentor_contact(text) from public, anon;
grant execute on function public.get_mentor_contact(text) to authenticated;

-- 6. CHAT THREADS & MESSAGES (Bidirectional peer-to-peer realtime chat)
create table if not exists public.chat_threads (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    peer_id uuid references auth.users(id) on delete cascade,
    mentor_id text,
    title text not null,
    creator_name text not null default '',
    peer_name text not null default '',
    subtitle_preview text not null default '',
    time_label text not null default '',
    avatar_key text not null default 'avatar_robbie',
    is_online boolean not null default true,
    has_unread boolean not null default false,
    user_unread boolean not null default false,
    peer_unread boolean not null default false,
    updated_at timestamptz not null default now()
);

alter table public.chat_threads add column if not exists peer_id uuid references auth.users(id) on delete cascade;
alter table public.chat_threads add column if not exists creator_name text not null default '';
alter table public.chat_threads add column if not exists peer_name text not null default '';
alter table public.chat_threads add column if not exists user_unread boolean not null default false;
alter table public.chat_threads add column if not exists peer_unread boolean not null default false;

-- Backfill peer_id for existing threads whose mentor_id is a valid auth.users UUID
do $$
begin
    update public.chat_threads t
    set peer_id = u.id
    from auth.users u
    where t.peer_id is null
      and t.mentor_id is not null
      and t.mentor_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
      and u.id = t.mentor_id::uuid
      and u.id <> t.user_id;

    update public.chat_threads
    set user_unread = has_unread
    where user_unread = false and has_unread = true;

    update public.chat_threads
    set peer_name = title
    where btrim(peer_name) = '' and btrim(title) <> '';
end $$;

do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conname = 'chat_threads_distinct_participants'
          and conrelid = 'public.chat_threads'::regclass
    ) then
        alter table public.chat_threads
            add constraint chat_threads_distinct_participants
            check (peer_id is null or peer_id <> user_id);
    end if;
end $$;

create or replace function public.enforce_chat_thread_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if tg_op = 'INSERT' then
        if new.peer_id is not null and new.peer_id = new.user_id then
            raise exception 'peer_id must differ from user_id';
        end if;
        new.updated_at := now();
        return new;
    end if;

    -- On UPDATE, authenticated callers cannot alter thread identity or participant membership
    if (select auth.uid()) is not null then
        if new.id is distinct from old.id
           or new.user_id is distinct from old.user_id
           or new.peer_id is distinct from old.peer_id
           or new.mentor_id is distinct from old.mentor_id then
            raise exception 'Chat thread participants cannot be changed';
        end if;
    end if;

    if new.subtitle_preview is distinct from old.subtitle_preview
       or new.time_label is distinct from old.time_label then
        new.updated_at := now();
    else
        new.updated_at := old.updated_at;
    end if;
    return new;
end;
$$;

revoke execute on function public.enforce_chat_thread_invariants() from public, anon, authenticated;

drop trigger if exists trg_chat_threads_invariants on public.chat_threads;
create trigger trg_chat_threads_invariants
    before insert or update on public.chat_threads
    for each row execute procedure public.enforce_chat_thread_invariants();

create index if not exists idx_chat_threads_user_id on public.chat_threads (user_id);
create index if not exists idx_chat_threads_peer_id on public.chat_threads (peer_id);
create index if not exists idx_chat_threads_updated_at on public.chat_threads (updated_at desc);

alter table public.chat_threads enable row level security;

drop policy if exists "Users manage own chat threads" on public.chat_threads;
drop policy if exists "Participants can view chat threads" on public.chat_threads;
create policy "Participants can view chat threads"
    on public.chat_threads for select
    to authenticated
    using ((select auth.uid()) = user_id or (select auth.uid()) = peer_id);

drop policy if exists "Participants can create chat threads" on public.chat_threads;
create policy "Participants can create chat threads"
    on public.chat_threads for insert
    to authenticated
    with check (
        (select auth.uid()) = user_id
        and (peer_id is null or peer_id <> (select auth.uid()))
    );

drop policy if exists "Participants can update chat threads" on public.chat_threads;
create policy "Participants can update chat threads"
    on public.chat_threads for update
    to authenticated
    using ((select auth.uid()) = user_id or (select auth.uid()) = peer_id)
    with check ((select auth.uid()) = user_id or (select auth.uid()) = peer_id);

drop policy if exists "Participants can delete chat threads" on public.chat_threads;
create policy "Participants can delete chat threads"
    on public.chat_threads for delete
    to authenticated
    using ((select auth.uid()) = user_id or (select auth.uid()) = peer_id);

create table if not exists public.chat_messages (
    id text primary key,
    thread_id text not null references public.chat_threads(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    sender_id uuid references auth.users(id) on delete set null,
    recipient_id uuid references auth.users(id) on delete set null,
    sender_name text not null default '',
    sender_is_me boolean not null,
    body text not null,
    timestamp_label text not null,
    is_welcome_banner boolean not null default false,
    schedule_invite_state text,
    created_at timestamptz not null default now()
);

alter table public.chat_messages add column if not exists sender_id uuid references auth.users(id) on delete set null;
alter table public.chat_messages add column if not exists recipient_id uuid references auth.users(id) on delete set null;
alter table public.chat_messages add column if not exists sender_name text not null default '';
alter table public.chat_messages add column if not exists schedule_invite_accepted_by uuid references auth.users(id) on delete set null;
alter table public.chat_messages add column if not exists schedule_invite_accepted_at timestamptz;
alter table public.chat_messages add column if not exists scheduled_class_id text;
alter table public.chat_messages add column if not exists schedule_month_name text;
alter table public.chat_messages add column if not exists schedule_day_of_month int;
alter table public.chat_messages add column if not exists schedule_year int;
alter table public.chat_messages add column if not exists schedule_timing_label text;
alter table public.chat_messages add column if not exists schedule_total_days int;
alter table public.chat_messages add column if not exists schedule_gap_days int;
alter table public.chat_messages add column if not exists schedule_note text;
alter table public.chat_messages add column if not exists schedule_topic text;

-- Backfill sender_id / recipient_id on existing rows and sanitize legacy invite states
do $$
begin
    update public.chat_messages
    set sender_id = user_id
    where sender_id is null;

    update public.chat_messages m
    set recipient_id = case
        when m.sender_id = t.user_id then t.peer_id
        when m.sender_id = t.peer_id then t.user_id
        else null
    end
    from public.chat_threads t
    where m.thread_id = t.id
      and m.recipient_id is null
      and t.peer_id is not null;

    -- Backfill actor/timestamp on legacy ACCEPTED invites only when a distinct recipient exists
    update public.chat_messages
    set
        schedule_invite_accepted_by = recipient_id,
        schedule_invite_accepted_at = coalesce(schedule_invite_accepted_at, created_at, now())
    where schedule_invite_state = 'ACCEPTED'
      and schedule_invite_accepted_by is null
      and recipient_id is not null
      and recipient_id <> coalesce(sender_id, user_id);

    -- Reset any unattributable or self-accepted legacy invite rows back to PENDING_TAP
    update public.chat_messages
    set
        schedule_invite_state = 'PENDING_TAP',
        schedule_invite_accepted_by = null,
        schedule_invite_accepted_at = null,
        scheduled_class_id = null
    where schedule_invite_state = 'ACCEPTED'
      and (
          schedule_invite_accepted_by is null
          or schedule_invite_accepted_at is null
          or schedule_invite_accepted_by = coalesce(sender_id, user_id)
      );

    -- Clear stray acceptance metadata on non-accepted rows
    update public.chat_messages
    set
        schedule_invite_accepted_by = null,
        schedule_invite_accepted_at = null,
        scheduled_class_id = null
    where coalesce(schedule_invite_state, '') <> 'ACCEPTED'
      and (
          schedule_invite_accepted_by is not null
          or schedule_invite_accepted_at is not null
          or scheduled_class_id is not null
      );

    if not exists (
        select 1 from pg_constraint
        where conname = 'chat_messages_schedule_invite_state_check'
          and conrelid = 'public.chat_messages'::regclass
    ) then
        alter table public.chat_messages
            add constraint chat_messages_schedule_invite_state_check
            check (schedule_invite_state is null or schedule_invite_state in ('PENDING_TAP', 'ACCEPTED'));
    end if;

    if not exists (
        select 1 from pg_constraint
        where conname = 'chat_messages_schedule_invite_accept_consistency'
          and conrelid = 'public.chat_messages'::regclass
    ) then
        alter table public.chat_messages
            add constraint chat_messages_schedule_invite_accept_consistency
            check (
                (
                    schedule_invite_state = 'ACCEPTED'
                    and schedule_invite_accepted_by is not null
                    and schedule_invite_accepted_at is not null
                    and schedule_invite_accepted_by <> coalesce(sender_id, user_id)
                )
                or (
                    coalesce(schedule_invite_state, '') <> 'ACCEPTED'
                    and schedule_invite_accepted_by is null
                    and schedule_invite_accepted_at is null
                )
            );
    end if;
end $$;

create or replace function public.enforce_chat_message_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
    v_thread_user_id uuid;
    v_thread_peer_id uuid;
begin
    if tg_op = 'INSERT' then
        if new.sender_id is null then
            new.sender_id := new.user_id;
        end if;
        if new.user_id is null then
            new.user_id := new.sender_id;
        end if;
        if new.sender_id is distinct from new.user_id then
            raise exception 'sender_id must match user_id';
        end if;

        select t.user_id, t.peer_id
          into v_thread_user_id, v_thread_peer_id
        from public.chat_threads t
        where t.id = new.thread_id;

        if not found then
            raise exception 'Chat thread not found';
        end if;

        if v_thread_peer_id is not null then
            if new.sender_id = v_thread_user_id then
                new.recipient_id := v_thread_peer_id;
            elsif new.sender_id = v_thread_peer_id then
                new.recipient_id := v_thread_user_id;
            else
                raise exception 'Only thread participants can send messages';
            end if;
        else
            if new.sender_id is distinct from v_thread_user_id then
                raise exception 'Only thread participants can send messages';
            end if;
            new.recipient_id := null;
        end if;

        if current_user in ('anon', 'authenticated') then
            if char_length(coalesce(new.body, '')) > 1000 then
                raise exception 'Message must be 1000 characters or fewer';
            end if;
            if new.schedule_invite_state is not null and new.schedule_invite_state <> 'PENDING_TAP' then
                raise exception 'Schedule invites must start as PENDING_TAP';
            end if;
            if new.schedule_invite_accepted_by is not null
               or new.schedule_invite_accepted_at is not null
               or new.scheduled_class_id is not null then
                raise exception 'Schedule invite acceptance fields are backend controlled';
            end if;
            if new.schedule_invite_state = 'PENDING_TAP' and new.recipient_id is null then
                raise exception 'Schedule invites require a distinct recipient';
            end if;
        end if;
        return new;
    end if;

    -- On UPDATE, direct client updates are blocked; invite acceptance must go through accept_schedule_invite()
    if current_user in ('anon', 'authenticated') then
        raise exception 'Chat messages and schedule invite acceptance can only be updated via accept_schedule_invite';
    end if;
    return new;
end;
$$;

revoke execute on function public.enforce_chat_message_invariants() from public, anon, authenticated;

drop trigger if exists trg_chat_messages_invariants on public.chat_messages;
create trigger trg_chat_messages_invariants
    before insert or update on public.chat_messages
    for each row execute procedure public.enforce_chat_message_invariants();

create index if not exists idx_chat_messages_thread_id on public.chat_messages (thread_id);
create index if not exists idx_chat_messages_user_id on public.chat_messages (user_id);
create index if not exists idx_chat_messages_sender_id on public.chat_messages (sender_id);
create index if not exists idx_chat_messages_recipient_id on public.chat_messages (recipient_id);
create index if not exists idx_chat_messages_thread_created on public.chat_messages (thread_id, created_at asc);

alter table public.chat_messages enable row level security;

drop policy if exists "Users manage own chat messages" on public.chat_messages;
drop policy if exists "Participants can view chat messages" on public.chat_messages;
create policy "Participants can view chat messages"
    on public.chat_messages for select
    to authenticated
    using (
        exists (
            select 1 from public.chat_threads t
            where t.id = thread_id
              and ((select auth.uid()) = t.user_id or (select auth.uid()) = t.peer_id)
        )
    );

drop policy if exists "Participants can insert chat messages" on public.chat_messages;
create policy "Participants can insert chat messages"
    on public.chat_messages for insert
    to authenticated
    with check (
        (select auth.uid()) = user_id
        and (sender_id is null or (select auth.uid()) = sender_id)
        and (
            schedule_invite_state is null
            or (
                schedule_invite_state = 'PENDING_TAP'
                and schedule_invite_accepted_by is null
                and schedule_invite_accepted_at is null
                and scheduled_class_id is null
            )
        )
        and exists (
            select 1 from public.chat_threads t
            where t.id = thread_id
              and ((select auth.uid()) = t.user_id or (select auth.uid()) = t.peer_id)
        )
    );

drop policy if exists "Participants can update chat messages" on public.chat_messages;
revoke update on table public.chat_messages from public, anon, authenticated;

drop policy if exists "Participants can delete chat messages" on public.chat_messages;
create policy "Participants can delete chat messages"
    on public.chat_messages for delete
    to authenticated
    using (
        ((select auth.uid()) = user_id or (select auth.uid()) = sender_id)
        and coalesce(schedule_invite_state, '') <> 'ACCEPTED'
        and exists (
            select 1 from public.chat_threads t
            where t.id = thread_id
              and ((select auth.uid()) = t.user_id or (select auth.uid()) = t.peer_id)
        )
    );

-- 6b. DEVICE PUSH TOKENS (for background FCM / APNs push delivery)
create table if not exists public.device_tokens (
    user_id uuid not null references auth.users(id) on delete cascade,
    token text not null,
    platform text not null default 'android',
    updated_at timestamptz not null default now(),
    primary key (user_id, token)
);

create index if not exists idx_device_tokens_user_id on public.device_tokens (user_id);

alter table public.device_tokens enable row level security;

drop policy if exists "Users manage own device tokens" on public.device_tokens;
create policy "Users manage own device tokens"
    on public.device_tokens for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- 7. SCHEDULED CLASSES
create table if not exists public.scheduled_classes (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    partner_id uuid references auth.users(id) on delete set null,
    month_name text not null,
    day_of_month int not null,
    year int not null,
    class_date date,
    timing_label text not null,
    total_days int not null default 30,
    gap_days int not null default 1,
    note text not null default '',
    partner_name text not null,
    topic text not null,
    status text not null default 'scheduled',
    completed_at timestamptz,
    created_at timestamptz not null default now()
);

alter table public.scheduled_classes add column if not exists partner_id uuid references auth.users(id) on delete set null;
alter table public.scheduled_classes add column if not exists class_date date;
alter table public.scheduled_classes add column if not exists status text not null default 'scheduled';
alter table public.scheduled_classes add column if not exists completed_at timestamptz;
alter table public.scheduled_classes add column if not exists source_invite_message_id text references public.chat_messages(id) on delete set null;

-- Helper: derive a real Gregorian date from (year, month_name, day_of_month) safely
create or replace function public.parse_scheduled_class_date(
    p_year int,
    p_month_name text,
    p_day int
)
returns date
language plpgsql
immutable
set search_path = ''
as $$
declare
    v_month int;
    v_clean text := lower(btrim(coalesce(p_month_name, '')));
begin
    if p_year is null or p_year < 1900 or p_year > 2200 or p_day is null or p_day < 1 or p_day > 31 then
        return null;
    end if;
    v_month := case left(v_clean, 3)
        when 'jan' then 1
        when 'feb' then 2
        when 'mar' then 3
        when 'apr' then 4
        when 'may' then 5
        when 'jun' then 6
        when 'jul' then 7
        when 'aug' then 8
        when 'sep' then 9
        when 'oct' then 10
        when 'nov' then 11
        when 'dec' then 12
        else null
    end;
    if v_month is null then
        return null;
    end if;
    return make_date(p_year, v_month, p_day);
exception when others then
    return null;
end;
$$;

revoke execute on function public.parse_scheduled_class_date(int, text, int) from public, anon, authenticated;

update public.scheduled_classes
set class_date = public.parse_scheduled_class_date(year, month_name, day_of_month)
where class_date is null;

-- Backfill status and completed_at consistency for existing rows before adding constraints
update public.scheduled_classes
set status = 'completed',
    completed_at = coalesce(completed_at, now())
where completed_at is not null
   or lower(btrim(coalesce(status, ''))) = 'completed';

update public.scheduled_classes
set status = case
    when lower(btrim(coalesce(status, ''))) in ('cancelled', 'canceled') then 'cancelled'
    else 'scheduled'
end
where status is null
   or status not in ('scheduled', 'completed', 'cancelled');

do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conname = 'scheduled_classes_distinct_partner'
          and conrelid = 'public.scheduled_classes'::regclass
    ) then
        alter table public.scheduled_classes
            add constraint scheduled_classes_distinct_partner
            check (partner_id is null or partner_id <> user_id);
    end if;

    if not exists (
        select 1 from pg_constraint
        where conname = 'scheduled_classes_status_check'
          and conrelid = 'public.scheduled_classes'::regclass
    ) then
        alter table public.scheduled_classes
            add constraint scheduled_classes_status_check
            check (status in ('scheduled', 'rescheduled', 'completed', 'cancelled', 'no_show'));
    end if;

    if not exists (
        select 1 from pg_constraint
        where conname = 'scheduled_classes_completed_consistency_check'
          and conrelid = 'public.scheduled_classes'::regclass
    ) then
        alter table public.scheduled_classes
            add constraint scheduled_classes_completed_consistency_check
            check (
                (status = 'completed' and completed_at is not null)
                or (status <> 'completed' and completed_at is null)
            );
    end if;
end $$;

create or replace function public.enforce_scheduled_class_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
    v_month int;
    v_clean text;
    v_parsed_date date;
    v_needs_parse boolean := false;
begin
    if tg_op = 'INSERT' then
        if new.partner_id is not null and new.partner_id = new.user_id then
            raise exception 'partner_id must differ from user_id';
        end if;
        if new.class_date is null then
            v_needs_parse := true;
        else
            new.year := extract(year from new.class_date)::int;
            new.day_of_month := extract(day from new.class_date)::int;
            new.month_name := to_char(new.class_date, 'FMMonth');
        end if;
    else
        if new.class_date is distinct from old.class_date and new.class_date is not null then
            new.year := extract(year from new.class_date)::int;
            new.day_of_month := extract(day from new.class_date)::int;
            new.month_name := to_char(new.class_date, 'FMMonth');
        elsif new.class_date is null
           or new.year is distinct from old.year
           or new.month_name is distinct from old.month_name
           or new.day_of_month is distinct from old.day_of_month then
            v_needs_parse := true;
        end if;
    end if;

    if v_needs_parse then
        -- Inline Gregorian parsing so invoker triggers work even though
        -- public.parse_scheduled_class_date is revoked from anon/authenticated.
        v_parsed_date := null;
        if new.year is not null and new.year between 1900 and 2200
           and new.day_of_month is not null and new.day_of_month between 1 and 31 then
            v_clean := lower(btrim(coalesce(new.month_name, '')));
            v_month := case left(v_clean, 3)
                when 'jan' then 1
                when 'feb' then 2
                when 'mar' then 3
                when 'apr' then 4
                when 'may' then 5
                when 'jun' then 6
                when 'jul' then 7
                when 'aug' then 8
                when 'sep' then 9
                when 'oct' then 10
                when 'nov' then 11
                when 'dec' then 12
                else null
            end;
            if v_month is not null then
                begin
                    v_parsed_date := make_date(new.year, v_month, new.day_of_month);
                exception when others then
                    v_parsed_date := null;
                end;
            end if;
        end if;
        new.class_date := v_parsed_date;
    end if;

    if tg_op = 'INSERT' then
        if current_user in ('anon', 'authenticated') then
            if new.class_date is null then
                raise exception 'Scheduled class date is required and must be valid';
            end if;
            if new.class_date < current_date then
                raise exception 'Scheduled class date cannot be in the past';
            end if;
            new.status := 'scheduled';
            new.completed_at := null;
        end if;
        return new;
    end if;

    if current_user in ('anon', 'authenticated') then
        if new.id is distinct from old.id
           or new.user_id is distinct from old.user_id
           or new.partner_id is distinct from old.partner_id
           or new.status is distinct from old.status
           or new.completed_at is distinct from old.completed_at then
            raise exception 'Scheduled class ownership and status cannot be modified directly';
        end if;
        if new.class_date is distinct from old.class_date and (new.class_date is null or new.class_date < current_date) then
            raise exception 'Scheduled class date cannot be in the past';
        end if;
    end if;
    return new;
end;
$$;

revoke execute on function public.enforce_scheduled_class_invariants() from public, anon, authenticated;

drop trigger if exists trg_scheduled_classes_invariants on public.scheduled_classes;
create trigger trg_scheduled_classes_invariants
    before insert or update on public.scheduled_classes
    for each row execute procedure public.enforce_scheduled_class_invariants();

create index if not exists idx_scheduled_classes_user_id on public.scheduled_classes (user_id);
create index if not exists idx_scheduled_classes_partner_id on public.scheduled_classes (partner_id);
create index if not exists idx_scheduled_classes_class_date on public.scheduled_classes (class_date);
create index if not exists idx_scheduled_classes_user_status on public.scheduled_classes (user_id, status);
create index if not exists idx_scheduled_classes_partner_status on public.scheduled_classes (partner_id, status);
create unique index if not exists idx_scheduled_classes_unique_source_invite
    on public.scheduled_classes (source_invite_message_id)
    where source_invite_message_id is not null;

-- Trusted RPC: Accept a schedule invite strictly as the real recipient.
-- Updates the shared invite message with actor ID & timestamp and atomically
-- creates a single shared scheduled_classes row visible to both participants.
create or replace function public.accept_schedule_invite(
    p_message_id text,
    p_month_name text default null,
    p_day_of_month int default null,
    p_year int default null,
    p_timing_label text default null,
    p_total_days int default null,
    p_gap_days int default null,
    p_note text default null,
    p_partner_name text default null,
    p_topic text default null
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_msg_id text := btrim(coalesce(p_message_id, ''));
    v_msg public.chat_messages%rowtype;
    v_thread public.chat_threads%rowtype;
    v_class public.scheduled_classes%rowtype;
    v_sender_id uuid;
    v_expected_recipient uuid;
    v_accepted_at timestamptz;
    v_class_id text;
    v_month_name text;
    v_day int;
    v_year int;
    v_class_date date;
    v_timing text;
    v_total_days int;
    v_gap_days int;
    v_note text;
    v_topic text;
    v_partner_name text;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_msg_id = '' then
        raise exception 'Invite message ID is required';
    end if;

    select *
      into v_msg
    from public.chat_messages
    where id = v_clean_msg_id
    for update;

    if not found then
        raise exception 'Schedule invite not found';
    end if;

    select *
      into v_thread
    from public.chat_threads
    where id = v_msg.thread_id;

    if not found then
        raise exception 'Chat thread not found';
    end if;

    if v_uid is distinct from v_thread.user_id and v_uid is distinct from v_thread.peer_id then
        raise exception 'Only thread participants can access this schedule invite';
    end if;

    if v_msg.schedule_invite_state is null then
        raise exception 'Message is not a schedule invite';
    end if;

    v_sender_id := coalesce(v_msg.sender_id, v_msg.user_id);
    if v_sender_id = v_uid then
        raise exception 'Invite sender cannot accept their own schedule invite';
    end if;

    if v_thread.peer_id is null then
        raise exception 'Schedule invite requires a distinct recipient';
    end if;

    v_expected_recipient := case
        when v_sender_id = v_thread.user_id then v_thread.peer_id
        when v_sender_id = v_thread.peer_id then v_thread.user_id
        else null
    end;

    if v_expected_recipient is null or v_uid is distinct from v_expected_recipient then
        raise exception 'Only the invite recipient can accept this schedule invite';
    end if;

    if v_msg.recipient_id is not null and v_msg.recipient_id is distinct from v_uid then
        raise exception 'Only the invite recipient can accept this schedule invite';
    end if;

    if v_msg.schedule_invite_state = 'ACCEPTED' then
        select *
          into v_class
        from public.scheduled_classes sc
        where sc.id = coalesce(v_msg.scheduled_class_id, 'sched_inv_' || v_msg.id)
           or sc.source_invite_message_id = v_msg.id
        limit 1;

        return jsonb_build_object(
            'accepted', true,
            'already_accepted', true,
            'message_id', v_msg.id,
            'thread_id', v_msg.thread_id,
            'schedule_invite_state', 'ACCEPTED',
            'accepted_by', v_msg.schedule_invite_accepted_by,
            'accepted_at', v_msg.schedule_invite_accepted_at,
            'scheduled_class_id', coalesce(v_class.id, v_msg.scheduled_class_id),
            'scheduled_class', case when v_class.id is not null then to_jsonb(v_class) else null end
        );
    end if;

    if v_msg.schedule_invite_state <> 'PENDING_TAP' then
        raise exception 'Schedule invite is no longer pending';
    end if;

    v_accepted_at := now();
    v_class_id := coalesce(nullif(btrim(v_msg.scheduled_class_id), ''), 'sched_inv_' || v_msg.id);
    v_month_name := coalesce(
        nullif(btrim(v_msg.schedule_month_name), ''),
        nullif(btrim(p_month_name), ''),
        to_char(v_accepted_at at time zone 'UTC', 'FMMonth')
    );
    v_day := greatest(1, least(31, coalesce(
        v_msg.schedule_day_of_month,
        p_day_of_month,
        extract(day from v_accepted_at at time zone 'UTC')::int
    )));
    v_year := greatest(2020, least(2100, coalesce(
        v_msg.schedule_year,
        p_year,
        extract(year from v_accepted_at at time zone 'UTC')::int
    )));
    v_class_date := public.parse_scheduled_class_date(v_year, v_month_name, v_day);
    v_timing := left(coalesce(
        nullif(btrim(v_msg.schedule_timing_label), ''),
        nullif(btrim(p_timing_label), ''),
        '4:00 - 6:00 pm'
    ), 100);
    v_total_days := greatest(1, least(365, coalesce(v_msg.schedule_total_days, p_total_days, 1)));
    v_gap_days := greatest(0, least(30, coalesce(v_msg.schedule_gap_days, p_gap_days, 0)));
    v_note := left(coalesce(
        nullif(btrim(v_msg.schedule_note), ''),
        nullif(btrim(p_note), ''),
        ''
    ), 500);
    v_topic := left(coalesce(
        nullif(btrim(v_msg.schedule_topic), ''),
        nullif(btrim(p_topic), ''),
        'SkillCircle 1-on-1 Session'
    ), 140);
    v_partner_name := left(coalesce(
        nullif(btrim(case when v_sender_id = v_thread.user_id then v_thread.peer_name else v_thread.creator_name end), ''),
        nullif(btrim(p_partner_name), ''),
        nullif(btrim(v_thread.title), ''),
        'SkillCircle Partner'
    ), 140);

    insert into public.scheduled_classes (
        id,
        user_id,
        partner_id,
        month_name,
        day_of_month,
        year,
        class_date,
        timing_label,
        total_days,
        gap_days,
        note,
        partner_name,
        topic,
        status,
        completed_at,
        source_invite_message_id
    )
    values (
        v_class_id,
        v_sender_id,
        v_uid,
        v_month_name,
        v_day,
        v_year,
        v_class_date,
        v_timing,
        v_total_days,
        v_gap_days,
        v_note,
        v_partner_name,
        v_topic,
        'scheduled',
        null,
        v_msg.id
    )
    on conflict do nothing;

    select *
      into v_class
    from public.scheduled_classes sc
    where sc.id = v_class_id
       or sc.source_invite_message_id = v_msg.id
    limit 1;

    update public.chat_messages
    set
        schedule_invite_state = 'ACCEPTED',
        schedule_invite_accepted_by = v_uid,
        schedule_invite_accepted_at = v_accepted_at,
        scheduled_class_id = v_class.id
    where id = v_msg.id;

    update public.chat_threads
    set
        subtitle_preview = 'Class schedule accepted!',
        time_label = to_char(v_accepted_at at time zone 'UTC', 'HH24:MI'),
        user_unread = case when v_uid = v_thread.user_id then false else true end,
        peer_unread = case when v_uid = v_thread.peer_id then false else true end,
        has_unread = true
    where id = v_thread.id;

    if v_sender_id is not null and v_sender_id <> v_uid then
        perform public.create_notification_internal(
            v_sender_id,
            'clock',
            'Class schedule accepted: ' || v_topic,
            v_day::text || ' ' || v_month_name || ' · ' || v_timing,
            v_class.id
        );
    end if;

    return jsonb_build_object(
        'accepted', true,
        'already_accepted', false,
        'message_id', v_msg.id,
        'thread_id', v_msg.thread_id,
        'schedule_invite_state', 'ACCEPTED',
        'accepted_by', v_uid,
        'accepted_at', v_accepted_at,
        'scheduled_class_id', v_class.id,
        'scheduled_class', to_jsonb(v_class)
    );
end;
$$;

revoke execute on function public.accept_schedule_invite(text, text, int, int, text, int, int, text, text, text) from public, anon;
grant execute on function public.accept_schedule_invite(text, text, int, int, text, int, int, text, text, text) to authenticated;

alter table public.scheduled_classes enable row level security;

drop policy if exists "Users manage own scheduled classes" on public.scheduled_classes;
drop policy if exists "Participants can view scheduled classes" on public.scheduled_classes;
create policy "Participants can view scheduled classes"
    on public.scheduled_classes for select
    to authenticated
    using ((select auth.uid()) = user_id or (select auth.uid()) = partner_id);

drop policy if exists "Users can create own scheduled classes" on public.scheduled_classes;
create policy "Users can create own scheduled classes"
    on public.scheduled_classes for insert
    to authenticated
    with check (
        (select auth.uid()) = user_id
        and (partner_id is null or partner_id <> (select auth.uid()))
        and status = 'scheduled'
        and completed_at is null
    );

drop policy if exists "Users can update own pending scheduled classes" on public.scheduled_classes;
create policy "Users can update own pending scheduled classes"
    on public.scheduled_classes for update
    to authenticated
    using ((select auth.uid()) = user_id and status = 'scheduled' and completed_at is null)
    with check ((select auth.uid()) = user_id and status = 'scheduled' and completed_at is null);

drop policy if exists "Users can delete own pending scheduled classes" on public.scheduled_classes;
create policy "Users can delete own pending scheduled classes"
    on public.scheduled_classes for delete
    to authenticated
    using ((select auth.uid()) = user_id and status = 'scheduled' and completed_at is null);

-- 8. BOOKMARKS
create table if not exists public.bookmarks (
    user_id uuid not null references auth.users(id) on delete cascade,
    item_type text not null,
    item_id text not null,
    created_at timestamptz not null default now(),
    primary key (user_id, item_type, item_id)
);

create index if not exists idx_bookmarks_user_id on public.bookmarks (user_id);

alter table public.bookmarks enable row level security;

drop policy if exists "Users manage own bookmarks" on public.bookmarks;
create policy "Users manage own bookmarks"
    on public.bookmarks for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- 9. HISTORY LOGS (Append-only non-credit activity logs for clients; credit rows are server-only)
create table if not exists public.history_logs (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    title text not null,
    subtitle text not null,
    date_label text not null,
    status_label text not null,
    created_at timestamptz not null default now()
);

create index if not exists idx_history_logs_user_id on public.history_logs (user_id);

create or replace function public.enforce_history_log_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if current_user in ('anon', 'authenticated') then
        if tg_op in ('UPDATE', 'DELETE') then
            raise exception 'History logs cannot be modified or deleted by clients';
        end if;
        if lower(btrim(coalesce(new.status_label, ''))) in (
            'earned', 'completed', 'taught', 'spent', 'learned',
            'refill', 'refilled', 'refund', 'refunded', 'credit'
        ) then
            raise exception 'Credit history entries can only be created by trusted backend logic';
        end if;
    end if;
    return case when tg_op = 'DELETE' then old else new end;
end;
$$;

revoke execute on function public.enforce_history_log_invariants() from public, anon, authenticated;

drop trigger if exists trg_history_logs_invariants on public.history_logs;
create trigger trg_history_logs_invariants
    before insert or update or delete on public.history_logs
    for each row execute procedure public.enforce_history_log_invariants();

alter table public.history_logs enable row level security;

drop policy if exists "Users manage own history logs" on public.history_logs;
drop policy if exists "Users can view own history logs" on public.history_logs;
create policy "Users can view own history logs"
    on public.history_logs for select
    to authenticated
    using ((select auth.uid()) = user_id);

drop policy if exists "Users can insert own non-credit history logs" on public.history_logs;
create policy "Users can insert own non-credit history logs"
    on public.history_logs for insert
    to authenticated
    with check (
        (select auth.uid()) = user_id
        and lower(btrim(status_label)) not in (
            'earned', 'completed', 'taught', 'spent', 'learned',
            'refill', 'refilled', 'refund', 'refunded', 'credit'
        )
    );

revoke update, delete, truncate on table public.history_logs from anon, authenticated;
grant select, insert on table public.history_logs to authenticated;

-- 9b. TRUSTED TIME CREDIT LEDGER, WEEKLY REFILLS, CLASS COMPLETIONS & WORKSHOPS
create table if not exists public.credit_ledger (
    id text primary key default gen_random_uuid()::text,
    user_id uuid not null references auth.users(id) on delete cascade,
    entry_type text not null,
    amount int not null,
    idempotency_key text not null,
    reference_id text not null default '',
    title text not null,
    subtitle text not null default '',
    date_label text not null default '',
    created_at timestamptz not null default now(),
    constraint credit_ledger_entry_type_check check (
        entry_type in ('STARTER', 'WEEKLY_REFILL', 'CLASS_COMPLETED', 'WORKSHOP_JOINED', 'WORKSHOP_REFUND')
    ),
    constraint credit_ledger_amount_sign_check check (
        (entry_type = 'STARTER' and amount = 5)
        or (entry_type = 'WEEKLY_REFILL' and amount between 1 and 5)
        or (entry_type = 'CLASS_COMPLETED' and amount = 1)
        or (entry_type = 'WORKSHOP_JOINED' and amount <= -1)
        or (entry_type = 'WORKSHOP_REFUND' and amount >= 1)
    ),
    constraint credit_ledger_user_idempotency_unique unique (user_id, idempotency_key)
);

create index if not exists idx_credit_ledger_user_created on public.credit_ledger (user_id, created_at desc);

-- Guarantee at most one CLASS_COMPLETED credit event per (class_id, user_id)
create unique index if not exists idx_credit_ledger_unique_class_completion
    on public.credit_ledger (user_id, reference_id)
    where entry_type = 'CLASS_COMPLETED';

alter table public.credit_ledger enable row level security;

drop policy if exists "Users can view own credit ledger" on public.credit_ledger;
create policy "Users can view own credit ledger"
    on public.credit_ledger for select
    to authenticated
    using ((select auth.uid()) = user_id);

revoke all on table public.credit_ledger from public, anon;
revoke insert, update, delete, truncate on table public.credit_ledger from authenticated;
grant select on table public.credit_ledger to authenticated;

create table if not exists public.credit_refills (
    user_id uuid not null references auth.users(id) on delete cascade,
    week_start date not null,
    amount int not null check (amount between 0 and 5),
    created_at timestamptz not null default now(),
    primary key (user_id, week_start)
);

alter table public.credit_refills enable row level security;

drop policy if exists "Users can view own credit refills" on public.credit_refills;
create policy "Users can view own credit refills"
    on public.credit_refills for select
    to authenticated
    using ((select auth.uid()) = user_id);

revoke all on table public.credit_refills from public, anon;
revoke insert, update, delete, truncate on table public.credit_refills from authenticated;
grant select on table public.credit_refills to authenticated;

create table if not exists public.class_completions (
    class_id text not null,
    user_id uuid not null references auth.users(id) on delete cascade,
    partner_user_id uuid references auth.users(id) on delete set null,
    stars int not null default 5 check (stars between 1 and 5),
    tags text[] not null default '{}',
    review text not null default '',
    idempotency_key text not null,
    confirmed_at timestamptz not null default now(),
    primary key (class_id, user_id),
    constraint class_completions_user_idempotency_unique unique (user_id, idempotency_key)
);

create index if not exists idx_class_completions_user_id on public.class_completions (user_id);

alter table public.class_completions enable row level security;

drop policy if exists "Participants can view class completions" on public.class_completions;
create policy "Participants can view class completions"
    on public.class_completions for select
    to authenticated
    using ((select auth.uid()) = user_id or (select auth.uid()) = partner_user_id);

revoke all on table public.class_completions from public, anon;
revoke insert, update, delete, truncate on table public.class_completions from authenticated;
grant select on table public.class_completions to authenticated;

create table if not exists public.workshop_registrations (
    workshop_id text not null,
    user_id uuid not null references auth.users(id) on delete cascade,
    status text not null check (status in ('JOINED', 'LEFT')),
    join_count int not null default 1 check (join_count >= 1),
    updated_at timestamptz not null default now(),
    primary key (workshop_id, user_id)
);

alter table public.workshop_registrations enable row level security;

drop policy if exists "Users can view own workshop registrations" on public.workshop_registrations;
create policy "Users can view own workshop registrations"
    on public.workshop_registrations for select
    to authenticated
    using ((select auth.uid()) = user_id);

revoke all on table public.workshop_registrations from public, anon;
revoke insert, update, delete, truncate on table public.workshop_registrations from authenticated;
grant select on table public.workshop_registrations to authenticated;

-- Internal helpers (never callable directly by clients)
create or replace function public.ensure_starter_credits_internal(p_user_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.credit_ledger (
        id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
    )
    values (
        'starter_' || p_user_id::text,
        p_user_id,
        'STARTER',
        5,
        'starter:' || p_user_id::text,
        'starter',
        'Starter credits',
        'Welcome to SkillCircle',
        'Welcome'
    )
    on conflict (user_id, idempotency_key) do nothing;
end;
$$;

revoke execute on function public.ensure_starter_credits_internal(uuid) from public, anon, authenticated;

create or replace function public.wallet_summary_json_internal(
    p_user_id uuid,
    p_applied boolean,
    p_duplicate boolean,
    p_amount_added int,
    p_awaiting_partner boolean default false,
    p_week_start date default null,
    p_next_refill_at timestamptz default null
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_earned int;
    v_spent int;
    v_balance int;
begin
    select
        coalesce(sum(case when amount > 0 then amount else 0 end), 0)::int,
        coalesce(sum(case when amount < 0 then -amount else 0 end), 0)::int,
        greatest(0, coalesce(sum(amount), 0))::int
      into v_earned, v_spent, v_balance
    from public.credit_ledger
    where user_id = p_user_id;

    return jsonb_build_object(
        'applied', p_applied,
        'duplicate', p_duplicate,
        'amount_added', p_amount_added,
        'awaiting_partner_confirmation', p_awaiting_partner,
        'earned', v_earned,
        'spent', v_spent,
        'balance', v_balance,
        'week_start', p_week_start,
        'next_refill_at', p_next_refill_at
    );
end;
$$;

revoke execute on function public.wallet_summary_json_internal(uuid, boolean, boolean, int, boolean, date, timestamptz) from public, anon, authenticated;

-- Grant starter credits once on signup
create or replace function public.handle_new_user_credits()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    perform public.ensure_starter_credits_internal(new.id);
    return new;
end;
$$;

revoke execute on function public.handle_new_user_credits() from public, anon, authenticated;

drop trigger if exists on_auth_user_created_credits on auth.users;
create trigger on_auth_user_created_credits
    after insert on auth.users
    for each row execute procedure public.handle_new_user_credits();

-- Idempotent backfill of starter credits for existing accounts
insert into public.credit_ledger (
    id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
)
select
    'starter_' || u.id::text,
    u.id,
    'STARTER',
    5,
    'starter:' || u.id::text,
    'starter',
    'Starter credits',
    'Welcome to SkillCircle',
    'Welcome'
from auth.users u
on conflict (user_id, idempotency_key) do nothing;

-- Trusted RPC: Server-controlled Sunday weekly refill (strictly once per UTC Sunday week per user)
create or replace function public.claim_weekly_credit_refill()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_utc_now timestamp;
    v_week_start date;
    v_next_refill_at timestamptz;
    v_balance int;
    v_refill_amount int;
    v_inserted_amount int;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;

    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_uid::text));
    perform public.ensure_starter_credits_internal(v_uid);

    v_utc_now := timezone('utc', now());
    v_week_start := v_utc_now::date - extract(dow from v_utc_now)::int;
    v_next_refill_at := ((v_week_start + 7)::timestamp at time zone 'UTC');

    select greatest(0, coalesce(sum(amount), 0))::int
      into v_balance
    from public.credit_ledger
    where user_id = v_uid;

    v_refill_amount := greatest(0, 5 - v_balance);

    insert into public.credit_refills (user_id, week_start, amount)
    values (v_uid, v_week_start, v_refill_amount)
    on conflict (user_id, week_start) do nothing
    returning amount into v_inserted_amount;

    if not found then
        return public.wallet_summary_json_internal(
            v_uid, false, true, 0, false, v_week_start, v_next_refill_at
        );
    end if;

    if v_refill_amount > 0 then
        insert into public.credit_ledger (
            id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
        )
        values (
            'refill_' || replace(v_week_start::text, '-', '') || '_' || left(v_uid::text, 8),
            v_uid,
            'WEEKLY_REFILL',
            v_refill_amount,
            'weekly_refill:' || v_week_start::text || ':' || v_uid::text,
            v_week_start::text,
            'Sunday credits refill',
            'Weekly Sunday allowance',
            'Sunday'
        )
        on conflict (user_id, idempotency_key) do nothing;

        insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
        values (
            'refill_' || replace(v_week_start::text, '-', '') || '_' || left(v_uid::text, 8),
            v_uid,
            'Sunday credits refill (+' || v_refill_amount::text || ')',
            'Weekly Sunday allowance',
            'Sunday',
            'Earned'
        )
        on conflict (id) do nothing;
    end if;

    return public.wallet_summary_json_internal(
        v_uid, (v_refill_amount > 0), false, v_refill_amount, false, v_week_start, v_next_refill_at
    );
end;
$$;

revoke execute on function public.claim_weekly_credit_refill() from public, anon;
grant execute on function public.claim_weekly_credit_refill() to authenticated;

-- Internal helper: atomically finalize a peer class completion and credit both participants once.
create or replace function public.finalize_peer_class_completion_internal(
    p_class_id text,
    p_caller_id uuid,
    p_is_timeout boolean default false,
    p_stars int default 5,
    p_tags text[] default '{}'
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_class public.scheduled_classes%rowtype;
    v_other uuid;
    v_first_lock text;
    v_second_lock text;
    v_tag_summary text;
    v_caller_rows int := 0;
    v_subtitle text;
begin
    select *
      into v_class
    from public.scheduled_classes
    where id = p_class_id
    for update;

    if not found or v_class.partner_id is null then
        return false;
    end if;
    if v_class.status not in ('scheduled', 'rescheduled') or v_class.completed_at is not null then
        return false;
    end if;

    v_first_lock := least(v_class.user_id::text, v_class.partner_id::text);
    v_second_lock := greatest(v_class.user_id::text, v_class.partner_id::text);
    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_first_lock));
    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_second_lock));

    update public.scheduled_classes
    set status = 'completed',
        completed_at = coalesce(completed_at, now())
    where id = v_class.id
      and status in ('scheduled', 'rescheduled');

    if not found then
        return false;
    end if;

    perform public.ensure_starter_credits_internal(v_class.user_id);
    perform public.ensure_starter_credits_internal(v_class.partner_id);

    v_subtitle := case
        when p_is_timeout then 'Auto-confirmed after 48h timeout'
        else 'Mutual confirmation'
    end;
    v_tag_summary := case
        when p_is_timeout then 'Auto-confirmed after 48h'
        when coalesce(array_length(p_tags, 1), 0) = 0 then p_stars::text || '★'
        else p_stars::text || '★ · ' || array_to_string(p_tags, ', ')
    end;

    insert into public.credit_ledger (
        id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
    )
    values (
        'cls_' || v_class.id || '_' || left(v_class.user_id::text, 8),
        v_class.user_id,
        'CLASS_COMPLETED',
        1,
        'class_complete:' || v_class.id || ':' || v_class.user_id::text,
        v_class.id,
        'Completed: ' || v_class.topic,
        v_class.partner_name || ' · ' || v_subtitle,
        'Just now'
    )
    on conflict do nothing;

    if p_caller_id = v_class.user_id then
        get diagnostics v_caller_rows = row_count;
    end if;

    insert into public.credit_ledger (
        id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
    )
    values (
        'cls_' || v_class.id || '_' || left(v_class.partner_id::text, 8),
        v_class.partner_id,
        'CLASS_COMPLETED',
        1,
        'class_complete:' || v_class.id || ':' || v_class.partner_id::text,
        v_class.id,
        'Completed: ' || v_class.topic,
        v_subtitle,
        'Just now'
    )
    on conflict do nothing;

    if p_caller_id = v_class.partner_id then
        get diagnostics v_caller_rows = row_count;
    end if;

    insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
    values
        (
            'hist_cls_' || v_class.id || '_' || left(v_class.user_id::text, 8),
            v_class.user_id,
            'Completed: ' || v_class.topic,
            v_class.partner_name || ' · ' || v_tag_summary,
            'Just now',
            'Earned'
        ),
        (
            'hist_cls_' || v_class.id || '_' || left(v_class.partner_id::text, 8),
            v_class.partner_id,
            'Completed: ' || v_class.topic,
            case when p_is_timeout then 'Auto-confirmed after 48h' else 'Confirmed session' end,
            'Just now',
            'Earned'
        )
    on conflict (id) do nothing;

    if p_is_timeout then
        perform public.create_notification_internal(
            v_class.user_id,
            'clock',
            'Class auto-completed: ' || coalesce(nullif(btrim(v_class.topic), ''), 'Session'),
            '48h confirmation window ended · +1 credit added',
            v_class.id
        );
        perform public.create_notification_internal(
            v_class.partner_id,
            'clock',
            'Class auto-completed: ' || coalesce(nullif(btrim(v_class.topic), ''), 'Session'),
            '48h confirmation window ended · +1 credit added',
            v_class.id
        );
    else
        v_other := case when p_caller_id = v_class.user_id then v_class.partner_id else v_class.user_id end;
        if v_other is not null and v_other <> p_caller_id then
            perform public.create_notification_internal(
                v_other,
                'star',
                'Class completed: ' || coalesce(nullif(btrim(v_class.topic), ''), 'Session'),
                'Both sides confirmed · +1 credit added',
                v_class.id
            );
        end if;
    end if;

    return (v_caller_rows > 0) or p_is_timeout;
end;
$$;

revoke execute on function public.finalize_peer_class_completion_internal(text, uuid, boolean, int, text[]) from public, anon, authenticated;

-- Trusted RPC: Confirm class completion and mint credit atomically in the same transaction
-- as updating scheduled_classes.status = 'completed' (idempotent per (class_id, user_id))
create or replace function public.confirm_class_completion(
    p_class_id text,
    p_stars int default 5,
    p_tags text[] default '{}',
    p_review text default '',
    p_idempotency_key text default null
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_class_id text := btrim(coalesce(p_class_id, ''));
    v_class public.scheduled_classes%rowtype;
    v_key text;
    v_inserted_class text;
    v_partner_confirmed boolean := false;
    v_first_confirmed_at timestamptz;
    v_timeout_at timestamptz;
    v_other uuid;
    v_tag_summary text;
    v_reviewer_name text;
    v_caller_rows int := 0;
    v_caller_credited boolean := false;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_class_id = '' then
        raise exception 'Class ID is required';
    end if;
    if p_stars < 1 or p_stars > 5 then
        raise exception 'Rating stars must be between 1 and 5';
    end if;

    select *
      into v_class
    from public.scheduled_classes
    where id = v_clean_class_id
      and (user_id = v_uid or partner_id = v_uid)
    for update;

    if not found then
        raise exception 'Scheduled class not found for user';
    end if;

    if v_class.status = 'cancelled' then
        raise exception 'Cancelled classes cannot be completed';
    end if;

    if v_class.status = 'no_show' then
        raise exception 'No-show classes cannot be completed';
    end if;

    if v_class.status = 'completed' or v_class.completed_at is not null then
        return public.wallet_summary_json_internal(v_uid, false, true, 0, false)
            || jsonb_build_object('class_status', 'completed');
    end if;

    v_key := 'class_complete:' || v_class.id || ':' || v_uid::text;
    v_other := case when v_uid = v_class.user_id then v_class.partner_id else v_class.user_id end;

    insert into public.class_completions (
        class_id, user_id, partner_user_id, stars, tags, review, idempotency_key
    )
    values (
        v_class.id,
        v_uid,
        v_other,
        p_stars,
        coalesce(p_tags, '{}'),
        left(btrim(coalesce(p_review, '')), 600),
        v_key
    )
    on conflict (class_id, user_id) do nothing
    returning class_id into v_inserted_class;

    -- Persist review row for peer sessions so the reviewee sees real rating, tags, and review text (#60)
    if v_inserted_class is not null and v_other is not null and v_other <> v_uid then
        select coalesce(
            nullif(btrim(p.first_name || ' ' || p.last_name), ''),
            nullif(btrim(p.username), ''),
            'SkillCircle Member'
        )
          into v_reviewer_name
        from public.profiles p
        where p.id = v_uid;

        insert into public.reviews (
            id, session_id, reviewer_id, reviewee_id, reviewer_name, stars, tags, review_text
        )
        values (
            'rev_' || v_class.id || '_' || left(v_uid::text, 8),
            v_class.id,
            v_uid,
            v_other,
            coalesce(v_reviewer_name, 'SkillCircle Member'),
            p_stars,
            to_jsonb(coalesce(p_tags, '{}'::text[])),
            left(btrim(coalesce(p_review, '')), 600)
        )
        on conflict (session_id, reviewer_id) do nothing;
    end if;

    if v_inserted_class is null then
        if v_class.partner_id is not null and v_class.status in ('scheduled', 'rescheduled') then
            select min(cc.confirmed_at)
              into v_first_confirmed_at
            from public.class_completions cc
            where cc.class_id = v_class.id;

            if v_first_confirmed_at is not null and v_first_confirmed_at <= now() - interval '48 hours' then
                v_caller_credited := public.finalize_peer_class_completion_internal(
                    v_class.id, v_uid, true, p_stars, coalesce(p_tags, '{}')
                );
                return public.wallet_summary_json_internal(
                    v_uid,
                    v_caller_credited,
                    not v_caller_credited,
                    case when v_caller_credited then 1 else 0 end,
                    false
                ) || jsonb_build_object('class_status', 'completed');
            end if;

            v_timeout_at := coalesce(v_first_confirmed_at, now()) + interval '48 hours';
            return public.wallet_summary_json_internal(v_uid, false, true, 0, true)
                || jsonb_build_object(
                    'class_status', v_class.status,
                    'confirmation_timeout_at', to_char(v_timeout_at at time zone 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')
                );
        end if;

        return public.wallet_summary_json_internal(v_uid, false, true, 0, false)
            || jsonb_build_object('class_status', v_class.status);
    end if;

    -- Peer-to-peer scheduled classes require confirmation from BOTH participants (or 48h timeout)
    if v_class.partner_id is not null then
        select exists (
            select 1
            from public.class_completions cc
            where cc.class_id = v_class.id
              and cc.user_id = v_other
        ) into v_partner_confirmed;

        if not v_partner_confirmed then
            v_timeout_at := now() + interval '48 hours';
            if v_other is not null and v_other <> v_uid then
                perform public.create_notification_internal(
                    v_other,
                    'clock',
                    'Completion pending: ' || coalesce(nullif(btrim(v_class.topic), ''), 'Session'),
                    'Your partner confirmed completion. Confirm within 48h or report a no-show.',
                    v_class.id
                );
            end if;
            return public.wallet_summary_json_internal(v_uid, false, false, 0, true)
                || jsonb_build_object(
                    'class_status', v_class.status,
                    'confirmation_timeout_at', to_char(v_timeout_at at time zone 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')
                );
        end if;

        v_caller_credited := public.finalize_peer_class_completion_internal(
            v_class.id, v_uid, false, p_stars, coalesce(p_tags, '{}')
        );

        return public.wallet_summary_json_internal(
            v_uid,
            v_caller_credited,
            not v_caller_credited,
            case when v_caller_credited then 1 else 0 end,
            false
        ) || jsonb_build_object('class_status', 'completed');
    end if;

    -- Catalog / solo scheduled class confirmed via trusted backend function with idempotency key
    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_uid::text));

    update public.scheduled_classes
    set status = 'completed',
        completed_at = coalesce(completed_at, now())
    where id = v_class.id
      and status in ('scheduled', 'rescheduled');

    if not found then
        return public.wallet_summary_json_internal(v_uid, false, true, 0, false)
            || jsonb_build_object('class_status', 'completed');
    end if;

    perform public.ensure_starter_credits_internal(v_uid);

    v_tag_summary := case
        when coalesce(array_length(p_tags, 1), 0) = 0 then p_stars::text || '★'
        else p_stars::text || '★ · ' || array_to_string(p_tags, ', ')
    end;

    insert into public.credit_ledger (
        id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
    )
    values (
        'cls_' || v_class.id || '_' || left(v_uid::text, 8),
        v_uid,
        'CLASS_COMPLETED',
        1,
        v_key,
        v_class.id,
        'Completed: ' || v_class.topic,
        v_class.partner_name || ' · ' || v_tag_summary,
        'Just now'
    )
    on conflict do nothing;

    get diagnostics v_caller_rows = row_count;
    v_caller_credited := (v_caller_rows > 0);

    insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
    values (
        'hist_cls_' || v_class.id || '_' || left(v_uid::text, 8),
        v_uid,
        'Completed: ' || v_class.topic,
        v_class.partner_name || ' · ' || v_tag_summary,
        'Just now',
        'Earned'
    )
    on conflict (id) do nothing;

    return public.wallet_summary_json_internal(
        v_uid,
        v_caller_credited,
        not v_caller_credited,
        case when v_caller_credited then 1 else 0 end,
        false
    ) || jsonb_build_object('class_status', 'completed');
end;
$$;

revoke execute on function public.confirm_class_completion(text, int, text[], text, text) from public, anon;
grant execute on function public.confirm_class_completion(text, int, text[], text, text) to authenticated;

-- Trusted RPC: Cancel a scheduled class with optional reason (completed/no-show classes cannot be cancelled)
drop function if exists public.cancel_scheduled_class(text);
create or replace function public.cancel_scheduled_class(
    p_class_id text,
    p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_class_id text := btrim(coalesce(p_class_id, ''));
    v_reason text := left(btrim(coalesce(p_reason, '')), 300);
    v_class public.scheduled_classes%rowtype;
    v_other uuid;
    v_body text;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_class_id = '' then
        raise exception 'Class ID is required';
    end if;

    select *
      into v_class
    from public.scheduled_classes
    where id = v_clean_class_id
      and (user_id = v_uid or partner_id = v_uid)
    for update;

    if not found then
        raise exception 'Scheduled class not found for user';
    end if;

    if v_class.status = 'completed' or v_class.completed_at is not null then
        raise exception 'Completed classes cannot be cancelled';
    end if;

    if v_class.status = 'no_show' then
        raise exception 'No-show classes cannot be cancelled';
    end if;

    if v_class.status = 'cancelled' then
        return jsonb_build_object(
            'id', v_class.id,
            'status', 'cancelled',
            'changed', false,
            'cancel_reason', coalesce(v_class.cancel_reason, '')
        );
    end if;

    update public.scheduled_classes
    set status = 'cancelled',
        cancel_reason = v_reason,
        cancelled_by = v_uid
    where id = v_class.id
      and status in ('scheduled', 'rescheduled');

    if not found then
        return jsonb_build_object(
            'id', v_class.id,
            'status', v_class.status,
            'changed', false,
            'cancel_reason', coalesce(v_class.cancel_reason, '')
        );
    end if;

    delete from public.class_completions where class_id = v_class.id;

    v_body := v_class.day_of_month::text || ' ' || v_class.month_name || ' · ' || v_class.timing_label;
    if v_reason <> '' then
        v_body := v_body || ' · Reason: ' || v_reason;
    end if;

    v_other := case when v_class.user_id = v_uid then v_class.partner_id else v_class.user_id end;
    if v_other is not null and v_other <> v_uid then
        perform public.create_notification_internal(
            v_other,
            'clock',
            'Class cancelled: ' || coalesce(nullif(btrim(v_class.topic), ''), 'Session'),
            v_body,
            v_class.id
        );
    end if;

    return jsonb_build_object(
        'id', v_class.id,
        'status', 'cancelled',
        'changed', true,
        'cancel_reason', v_reason
    );
end;
$$;

revoke execute on function public.cancel_scheduled_class(text, text) from public, anon;
grant execute on function public.cancel_scheduled_class(text, text) to authenticated;

-- Trusted RPC: Join a workshop (-1 time credit, atomic balance check, idempotent)
create or replace function public.join_workshop_credit(
    p_workshop_id text,
    p_title text default 'Workshop',
    p_subtitle text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_id text := btrim(coalesce(p_workshop_id, ''));
    v_reg public.workshop_registrations%rowtype;
    v_has_reg boolean := false;
    v_balance int;
    v_seq int;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_id = '' then
        raise exception 'Workshop ID is required';
    end if;

    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_uid::text));
    perform public.ensure_starter_credits_internal(v_uid);

    select *
      into v_reg
    from public.workshop_registrations
    where workshop_id = v_clean_id
      and user_id = v_uid
    for update;
    v_has_reg := found;

    if v_has_reg and v_reg.status = 'JOINED' then
        return public.wallet_summary_json_internal(v_uid, false, true, 0, false);
    end if;

    select greatest(0, coalesce(sum(amount), 0))::int
      into v_balance
    from public.credit_ledger
    where user_id = v_uid;

    if v_balance < 1 then
        raise exception 'Insufficient time credits';
    end if;

    if v_has_reg then
        v_seq := v_reg.join_count + 1;
        update public.workshop_registrations
        set status = 'JOINED', join_count = v_seq, updated_at = now()
        where workshop_id = v_clean_id and user_id = v_uid;
    else
        v_seq := 1;
        insert into public.workshop_registrations (workshop_id, user_id, status, join_count)
        values (v_clean_id, v_uid, 'JOINED', v_seq);
    end if;

    insert into public.credit_ledger (
        id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
    )
    values (
        'ws_join_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_seq::text,
        v_uid,
        'WORKSHOP_JOINED',
        -1,
        'workshop_join:' || v_clean_id || ':' || v_uid::text || ':' || v_seq::text,
        v_clean_id,
        left(coalesce(nullif(btrim(p_title), ''), 'Workshop'), 140),
        left(btrim(coalesce(p_subtitle, '')), 200),
        'Just now'
    )
    on conflict (user_id, idempotency_key) do nothing;

    insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
    values (
        'hist_ws_join_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_seq::text,
        v_uid,
        left(coalesce(nullif(btrim(p_title), ''), 'Workshop'), 140),
        left(btrim(coalesce(p_subtitle, '')), 200),
        'Just now',
        'Spent'
    )
    on conflict (id) do nothing;

    return public.wallet_summary_json_internal(v_uid, true, false, -1, false);
end;
$$;

revoke execute on function public.join_workshop_credit(text, text, text) from public, anon;
grant execute on function public.join_workshop_credit(text, text, text) to authenticated;

-- Trusted RPC: Leave a joined workshop (+1 refund ledger entry, idempotent)
create or replace function public.leave_workshop_credit(
    p_workshop_id text,
    p_title text default 'Workshop'
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_id text := btrim(coalesce(p_workshop_id, ''));
    v_reg public.workshop_registrations%rowtype;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_id = '' then
        raise exception 'Workshop ID is required';
    end if;

    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_uid::text));
    perform public.ensure_starter_credits_internal(v_uid);

    select *
      into v_reg
    from public.workshop_registrations
    where workshop_id = v_clean_id
      and user_id = v_uid
    for update;

    if not found or v_reg.status <> 'JOINED' then
        return public.wallet_summary_json_internal(v_uid, false, true, 0, false);
    end if;

    update public.workshop_registrations
    set status = 'LEFT', updated_at = now()
    where workshop_id = v_clean_id and user_id = v_uid;

    insert into public.credit_ledger (
        id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
    )
    values (
        'ws_refund_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_reg.join_count::text,
        v_uid,
        'WORKSHOP_REFUND',
        1,
        'workshop_refund:' || v_clean_id || ':' || v_uid::text || ':' || v_reg.join_count::text,
        v_clean_id,
        'Refund: ' || left(coalesce(nullif(btrim(p_title), ''), 'Workshop'), 130),
        'Workshop registration cancelled',
        'Just now'
    )
    on conflict (user_id, idempotency_key) do nothing;

    insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
    values (
        'hist_ws_refund_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_reg.join_count::text,
        v_uid,
        'Refund: ' || left(coalesce(nullif(btrim(p_title), ''), 'Workshop'), 130),
        'Workshop registration cancelled',
        'Just now',
        'Refunded'
    )
    on conflict (id) do nothing;

    return public.wallet_summary_json_internal(v_uid, true, false, 1, false);
end;
$$;

revoke execute on function public.leave_workshop_credit(text, text) from public, anon;
grant execute on function public.leave_workshop_credit(text, text) to authenticated;

-- 9c. BACKEND-CONTROLLED PROFILE STATS (swaps_count, likes_count, rating)
-- Recalculated exclusively by SECURITY DEFINER triggers; never client writable.
create or replace function public.recalculate_profile_stats_internal(p_user_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_accepted_swaps int := 0;
    v_completed_classes int := 0;
    v_likes int := 0;
    v_avg_rating double precision := 0;
begin
    if p_user_id is null then
        return;
    end if;

    select count(*)::int
      into v_accepted_swaps
    from public.swap_requests sr
    where sr.status = 'ACCEPTED'
      and (sr.sender_id = p_user_id or sr.user_id = p_user_id or sr.recipient_id = p_user_id);

    select count(*)::int
      into v_completed_classes
    from public.scheduled_classes sc
    where sc.status = 'completed'
      and (sc.user_id = p_user_id or sc.partner_id = p_user_id);

    select count(*)::int
      into v_likes
    from public.bookmarks b
    where b.item_type = 'mentor'
      and b.item_id = p_user_id::text
      and b.user_id <> p_user_id;

    select coalesce(round(avg(r.stars)::numeric, 1)::double precision, 0)
      into v_avg_rating
    from public.reviews r
    where r.reviewee_id = p_user_id;

    update public.profiles
    set
        swaps_count = greatest(0, v_accepted_swaps + v_completed_classes),
        likes_count = greatest(0, v_likes),
        rating = least(5, greatest(0, v_avg_rating))
    where id = p_user_id;
end;
$$;

revoke execute on function public.recalculate_profile_stats_internal(uuid) from public, anon, authenticated;

create or replace function public.sync_profile_swaps_from_swap_request()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid;
begin
    if tg_op = 'INSERT' then
        if new.status <> 'ACCEPTED' then
            return new;
        end if;
        for v_uid in
            select distinct uid
            from unnest(array[new.user_id, new.sender_id, new.recipient_id]) as uid
            where uid is not null
            order by uid
        loop
            perform public.recalculate_profile_stats_internal(v_uid);
        end loop;
        return new;
    elsif tg_op = 'UPDATE' then
        if old.status is not distinct from new.status
           or (old.status <> 'ACCEPTED' and new.status <> 'ACCEPTED') then
            return new;
        end if;
        for v_uid in
            select distinct uid
            from unnest(array[old.user_id, old.sender_id, old.recipient_id, new.user_id, new.sender_id, new.recipient_id]) as uid
            where uid is not null
            order by uid
        loop
            perform public.recalculate_profile_stats_internal(v_uid);
        end loop;
        return new;
    else
        if old.status <> 'ACCEPTED' then
            return old;
        end if;
        for v_uid in
            select distinct uid
            from unnest(array[old.user_id, old.sender_id, old.recipient_id]) as uid
            where uid is not null
            order by uid
        loop
            perform public.recalculate_profile_stats_internal(v_uid);
        end loop;
        return old;
    end if;
end;
$$;

revoke execute on function public.sync_profile_swaps_from_swap_request() from public, anon, authenticated;

drop trigger if exists trg_swap_requests_sync_profile_stats on public.swap_requests;
create trigger trg_swap_requests_sync_profile_stats
    after insert or update of status or delete on public.swap_requests
    for each row execute procedure public.sync_profile_swaps_from_swap_request();

create or replace function public.sync_profile_swaps_from_scheduled_class()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid;
begin
    if tg_op = 'UPDATE' then
        if old.status is not distinct from new.status
           or (old.status <> 'completed' and new.status <> 'completed') then
            return new;
        end if;
        for v_uid in
            select distinct uid
            from unnest(array[old.user_id, old.partner_id, new.user_id, new.partner_id]) as uid
            where uid is not null
            order by uid
        loop
            perform public.recalculate_profile_stats_internal(v_uid);
        end loop;
        return new;
    else
        if old.status <> 'completed' then
            return old;
        end if;
        for v_uid in
            select distinct uid
            from unnest(array[old.user_id, old.partner_id]) as uid
            where uid is not null
            order by uid
        loop
            perform public.recalculate_profile_stats_internal(v_uid);
        end loop;
        return old;
    end if;
end;
$$;

revoke execute on function public.sync_profile_swaps_from_scheduled_class() from public, anon, authenticated;

drop trigger if exists trg_scheduled_classes_sync_profile_stats on public.scheduled_classes;
create trigger trg_scheduled_classes_sync_profile_stats
    after update of status or delete on public.scheduled_classes
    for each row execute procedure public.sync_profile_swaps_from_scheduled_class();

create or replace function public.sync_profile_likes_from_bookmarks()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_target_text text;
    v_target_ids text[];
begin
    v_target_ids := array[]::text[];
    if tg_op in ('INSERT', 'UPDATE') and new.item_type = 'mentor' then
        v_target_ids := array_append(v_target_ids, new.item_id);
    end if;
    if tg_op in ('UPDATE', 'DELETE') and old.item_type = 'mentor' then
        v_target_ids := array_append(v_target_ids, old.item_id);
    end if;

    for v_target_text in
        select distinct val
        from unnest(v_target_ids) as val
        where val is not null
          and val ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        order by val
    loop
        perform public.recalculate_profile_stats_internal(v_target_text::uuid);
    end loop;

    return case when tg_op = 'DELETE' then old else new end;
end;
$$;

revoke execute on function public.sync_profile_likes_from_bookmarks() from public, anon, authenticated;

drop trigger if exists trg_bookmarks_sync_profile_likes on public.bookmarks;
create trigger trg_bookmarks_sync_profile_likes
    after insert or update or delete on public.bookmarks
    for each row execute procedure public.sync_profile_likes_from_bookmarks();

create or replace function public.sync_profile_rating_from_class_completions()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid;
    v_user_ids uuid[];
begin
    v_user_ids := array[]::uuid[];
    if tg_op in ('INSERT', 'UPDATE') and new.partner_user_id is not null then
        v_user_ids := array_append(v_user_ids, new.partner_user_id);
    end if;
    if tg_op in ('UPDATE', 'DELETE') and old.partner_user_id is not null then
        v_user_ids := array_append(v_user_ids, old.partner_user_id);
    end if;

    for v_uid in
        select distinct uid
        from unnest(v_user_ids) as uid
        where uid is not null
        order by uid
    loop
        perform public.recalculate_profile_stats_internal(v_uid);
    end loop;
    return case when tg_op = 'DELETE' then old else new end;
end;
$$;

revoke execute on function public.sync_profile_rating_from_class_completions() from public, anon, authenticated;

-- Superseded by trg_reviews_sync_rating on public.reviews (#60)
drop trigger if exists trg_class_completions_sync_profile_rating on public.class_completions;

-- 10. STORAGE BUCKET FOR PROFILE AVATARS
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'avatars',
    'avatars',
    true,
    2097152, -- 2 MB
    array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update set
    public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "Public read access for avatars" on storage.objects;
create policy "Public read access for avatars"
    on storage.objects for select
    to anon, authenticated
    using (bucket_id = 'avatars');

drop policy if exists "Users can upload own avatars" on storage.objects;
create policy "Users can upload own avatars"
    on storage.objects for insert
    to authenticated
    with check (
        bucket_id = 'avatars'
        and (storage.foldername(name))[1] = (select auth.uid())::text
        and lower(storage.extension(name)) in ('jpg', 'jpeg', 'png', 'webp')
        and (
            coalesce(metadata ->> 'mimetype', '') = ''
            or lower(metadata ->> 'mimetype') in ('image/jpeg', 'image/png', 'image/webp')
        )
        and (
            coalesce(metadata ->> 'size', '') = ''
            or (
                (metadata ->> 'size') ~ '^[0-9]+$'
                and (metadata ->> 'size')::bigint <= 2097152
            )
        )
    );

drop policy if exists "Users can update own avatars" on storage.objects;
create policy "Users can update own avatars"
    on storage.objects for update
    to authenticated
    using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text)
    with check (
        bucket_id = 'avatars'
        and (storage.foldername(name))[1] = (select auth.uid())::text
        and lower(storage.extension(name)) in ('jpg', 'jpeg', 'png', 'webp')
        and (
            coalesce(metadata ->> 'mimetype', '') = ''
            or lower(metadata ->> 'mimetype') in ('image/jpeg', 'image/png', 'image/webp')
        )
        and (
            coalesce(metadata ->> 'size', '') = ''
            or (
                (metadata ->> 'size') ~ '^[0-9]+$'
                and (metadata ->> 'size')::bigint <= 2097152
            )
        )
    );

drop policy if exists "Users can delete own avatars" on storage.objects;
create policy "Users can delete own avatars"
    on storage.objects for delete
    to authenticated
    using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

-- 11. REALTIME PUBLICATION
alter table public.chat_threads replica identity full;
alter table public.chat_messages replica identity full;
alter table public.swap_requests replica identity full;
alter table public.scheduled_classes replica identity full;

do $$
begin
    alter publication supabase_realtime add table public.chat_threads;
exception when duplicate_object then null;
end $$;

do $$
begin
    alter publication supabase_realtime add table public.chat_messages;
exception when duplicate_object then null;
end $$;

do $$
begin
    alter publication supabase_realtime add table public.swap_requests;
exception when duplicate_object then null;
end $$;

do $$
begin
    alter publication supabase_realtime add table public.scheduled_classes;
exception when duplicate_object then null;
end $$;

-- 12. SEED MENTORS, COURSES & COMMUNITIES
insert into public.mentors (id, name, role, rating, experience_years, likes_label, swaps_label, reviews_count, avatar_key, linkedin_url, description, achievements, category_tags)
values
('james_smith', 'James Smith', 'Musician', 4.6, 5, '5K+', '60+', 128, 'avatar_james', 'https://www.linkedin.com/feed/', 'Highly skilled musician with over 5 years in composing and producing across genres.', '["Released two successful albums", "Best Original Soundtrack at XYZ Film Festival", "Collaborated with renowned artists"]'::jsonb, '["Musician","Producer","Guitar","Audio"]'::jsonb),
('robbie_harrison', 'Robbie Harrison', 'Musician', 4.8, 8, '3K+', '65+', 146, 'avatar_robbie', 'https://www.linkedin.com/feed/', 'Passionate musician with over 8 years of composing and producing experience.', '["Released two successful albums", "Awarded Best Original Soundtrack", "Collaborated with renowned artists"]'::jsonb, '["Musician","Acoustic","Songwriting","Vocals"]'::jsonb),
('elvin_bond', 'Elvin Bond', 'Musician', 4.5, 4, '4K+', '50+', 151, 'avatar_elvin', 'https://www.linkedin.com/feed/', 'Session guitarist and live sound engineer specializing in acoustic arrangements.', '["Performed 120+ live acoustic sets", "Mentored 45+ guitarists", "Published ear-training workbook"]'::jsonb, '["Musician","Guitar","Mixing"]'::jsonb),
('neha_mayumi', 'Neha Mayumi', 'Musician', 4.9, 6, '7K+', '70+', 228, 'avatar_neha', 'https://www.linkedin.com/feed/', 'Classical pianist and electronic music composer blending orchestral harmony with synth production.', '["Featured composer at Indie Sound Showcase", "Coached 80+ piano students", "Scored 4 short documentaries"]'::jsonb, '["Musician","Piano","Synth","Composition"]'::jsonb),
('jessamine_mumtaz', 'Jessamine Mumtaz', 'Designer', 4.7, 4, '258', '23', 19, 'avatar_jessamine', 'https://www.linkedin.com/feed/', 'Product and brand graphic designer crafting cohesive design systems and mobile prototypes.', '["Led UI/UX redesign for 3 consumer apps", "Speaker at Community Design Jam", "Published 15+ Figma UI kits"]'::jsonb, '["Graphic Designer","Designer","Figma","UI/UX"]'::jsonb),
('marcus_vance', 'Marcus Vance', 'Stock Trader', 4.6, 5, '500+', '41', 200, 'avatar_marcus', 'https://www.linkedin.com/feed/', 'Quantitative market analyst teaching risk management and financial modeling.', '["Conducted 60+ peer workshops", "Built backtesting workbooks", "Top-rated finance mentor"]'::jsonb, '["Stock Trader","Finance","Coder"]'::jsonb),
('aria_lin', 'Aria Lin', 'Coder', 4.9, 7, '6K+', '82+', 194, 'avatar_designer_7', 'https://www.linkedin.com/feed/', 'Mobile software architect teaching clean architecture and modern UI design.', '["Shipped 6 consumer mobile apps", "Mentored 50+ mobile developers", "Author of mobile architecture guides"]'::jsonb, '["Coder","Mobile","Architecture","UI/UX"]'::jsonb),
('devon_cross', 'Devon Cross', 'Fitness Coach', 4.8, 6, '3.4K', '48+', 112, 'avatar_designer_6', 'https://www.linkedin.com/feed/', 'Certified strength & mobility coach helping creators build sustainable posture and endurance.', '["NASM Certified Personal Trainer", "Designed desk-recovery programs", "5 marathons completed"]'::jsonb, '["Fitness Coach","Mobility","Strength"]'::jsonb),
('maya_santos', 'Maya Santos', 'Dancer', 4.8, 5, '4.2K', '54+', 134, 'avatar_designer_8', 'https://www.linkedin.com/feed/', 'Contemporary choreographer and hip-hop instructor teaching rhythm and movement.', '["Lead choreographer at Urban Fusion", "Taught 200+ dance swaps", "National showcase finalist"]'::jsonb, '["Dancer","Choreography","Rhythm"]'::jsonb)
on conflict (id) do nothing;

insert into public.mentor_contacts (mentor_id, phone, email, allow_contact_share)
values
('james_smith', '030-29843-74598', 'james.smith@skillcircle.app', false),
('robbie_harrison', '030-29843-74598', 'robbie.harrison@skillcircle.app', false),
('elvin_bond', '041-88210-19204', 'elvin.bond@skillcircle.app', false),
('neha_mayumi', '022-48120-93411', 'neha.mayumi@skillcircle.app', false),
('jessamine_mumtaz', '055-31209-44108', 'jessamine.mumtaz@skillcircle.app', false),
('marcus_vance', '031-90412-55821', 'marcus.vance@skillcircle.app', false),
('aria_lin', '044-77123-88201', 'aria.lin@skillcircle.app', false),
('devon_cross', '029-44109-66712', 'devon.cross@skillcircle.app', false),
('maya_santos', '019-55201-77102', 'maya.santos@skillcircle.app', false)
on conflict (mentor_id) do nothing;

insert into public.courses (id, title, instructor, students_label, duration_label, thumbnail_key, category, summary, lessons)
values
('ux_design_figma', 'Learn UI/UX Design , Figma and Prototyping', 'Brad Frost', '21,390 students', '10 h 26m', 'course_ux_designer', 'Design', 'Master atomic design principles, responsive auto-layout grids, component libraries, and interactive mobile prototyping in Figma.', '["1. Foundations of Atomic Design Systems","2. Wireframing Mobile Flows & Hierarchy","3. Auto-Layout & Reusable Component Variants","4. Micro-Interactions & Clickable Prototypes"]'::jsonb),
('music_production_basics', 'Acoustic Composition & Studio Mixing Essentials', 'Robbie Harrison', '14,820 students', '6 h 45m', 'article_books', 'Music', 'Learn chord voicings, multi-track acoustic recording, EQ balancing, and mastering tracks.', '["1. Building Emotional Chord Progressions","2. Clean Vocal & Guitar Mic Placement","3. Mixing Depth, Compression & Reverb"]'::jsonb),
('kmp_mobile_craft', 'Modern Mobile UI Architecture & Craft', 'Aria Lin', '11,540 students', '8 h 15m', 'article_internships', 'Coding', 'Design responsive mobile interfaces, clean state management flows, and intuitive gesture interactions step by step.', '["1. Scalable Mobile App Architecture","2. Adaptive Layouts & Touch Gestures","3. Packaging, Polishing & Shipping"]'::jsonb)
on conflict (id) do nothing;

insert into public.communities (id, name, category, description, member_count_label, badge_count_label)
values
('graphic_era', 'Graphic Era', 'GRAPHIC DESIGNER', 'Unleash your creativity and join our vibrant community of graphic designers, where ideas ignite and talents flourish', '80+', '50+'),
('design_connect', 'DesignConnect', 'GRAPHIC DESIGNER', 'Unleash your artistic genius within a thriving community of graphic designers, where inspiration flows and collaborations thrive', '120+', null),
('pixel_pulse', 'PixelPulse', 'GRAPHIC DESIGNER', 'Unleash your artistic genius within a thriving community of graphic designers, where inspiration flows and collaborations thrive', '95+', '50+'),
('chord_craft', 'ChordCraft Circle', 'MUSICIAN', 'Connect with session musicians, songwriters, and audio producers to trade arrangement feedback and live jam sessions', '140+', '80+'),
('sound_forge', 'SoundForge', 'MUSICIAN', 'Weekly melody swaps, vocal production critiques, and collaborative acoustic recordings across genres', '65+', null),
('core_vibe', 'CoreVibe Athletics', 'FITNESS COACH', 'Swap personalized mobility routines, strength programming, and mindful recovery habits with certified coaches', '70+', '40+'),
('rhythm_pulse', 'RhythmPulse Studio', 'DANCER', 'Share choreography breakdowns, footwork drills, and rhythm workshops in an encouraging peer studio', '90+', '50+'),
('kotlin_guild', 'CodeCraft Guild', 'CODER', 'Trade mobile UI craft, backend APIs, system design, and code review sessions with fellow builders', '210+', '99+')
on conflict (id) do nothing;

-- ============================================================================
-- 13. FEATURE & HARDENING MIGRATIONS (Issues #31, #33, #34, #40, #55, #57–#71)
-- ============================================================================

-- 13a. Profile contact visibility, availability preferences & account deletion (#55, #57, #69)
alter table public.profiles add column if not exists preferred_swap_mode text not null default 'Both';
alter table public.profiles add column if not exists free_days int[] not null default '{0,2,4,5}';
alter table public.profiles add column if not exists contact_visibility text not null default 'accepted_swaps';

do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conname = 'profiles_contact_visibility_check'
          and conrelid = 'public.profiles'::regclass
    ) then
        alter table public.profiles
            add constraint profiles_contact_visibility_check
            check (contact_visibility in ('accepted_swaps', 'nobody', 'everyone'));
    end if;
    if not exists (
        select 1 from pg_constraint
        where conname = 'profiles_text_lengths_check'
          and conrelid = 'public.profiles'::regclass
    ) then
        alter table public.profiles
            add constraint profiles_text_lengths_check
            check (
                char_length(description) <= 500
                and char_length(location) <= 100
                and char_length(skill_owned) <= 500
                and char_length(achievements) <= 500
            );
    end if;
    if not exists (
        select 1 from pg_constraint
        where conname = 'communities_length_check'
          and conrelid = 'public.communities'::regclass
    ) then
        alter table public.communities
            add constraint communities_length_check
            check (char_length(btrim(name)) between 3 and 60 and char_length(description) <= 400)
            not valid;
    end if;
    if not exists (
        select 1 from pg_constraint
        where conname = 'swap_requests_message_length_check'
          and conrelid = 'public.swap_requests'::regclass
    ) then
        alter table public.swap_requests
            add constraint swap_requests_message_length_check
            check (char_length(message) <= 500 and char_length(note) <= 1000)
            not valid;
    end if;
end $$;

create unique index if not exists idx_communities_name_unique
    on public.communities (lower(btrim(name)));

create or replace function public.enforce_profile_input_validation()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
    v_handle text;
    v_email text;
    v_local text;
    v_domain text;
    v_phone text;
    v_phone_digits int;
    v_link text;
    v_dob date;
    v_age int;
    v_check_dob boolean;
begin
    if current_user not in ('anon', 'authenticated') then
        return new;
    end if;

    if char_length(coalesce(new.first_name, '')) > 50 then
        raise exception 'First name must be 50 characters or fewer';
    end if;
    if char_length(coalesce(new.last_name, '')) > 50 then
        raise exception 'Last name must be 50 characters or fewer';
    end if;
    if char_length(coalesce(new.location, '')) > 100 then
        raise exception 'Location must be 100 characters or fewer';
    end if;
    if char_length(coalesce(new.description, '')) > 500 then
        raise exception 'Bio must be 500 characters or fewer';
    end if;
    if char_length(coalesce(new.skill_owned, '')) > 500 then
        raise exception 'Teach skills must be 500 characters or fewer';
    end if;
    if char_length(coalesce(new.achievements, '')) > 500 then
        raise exception 'Learning skills must be 500 characters or fewer';
    end if;

    v_handle := lower(ltrim(btrim(coalesce(new.username, '')), '@'));
    if v_handle <> '' then
        if char_length(v_handle) < 3 or char_length(v_handle) > 24 then
            raise exception 'Username must be 3-24 characters';
        end if;
        if v_handle !~ '^[a-z0-9_.]+$' then
            raise exception 'Username can only contain letters, numbers, underscores, and dots';
        end if;
        if v_handle = any (array[
            'admin', 'administrator', 'root', 'system', 'support', 'help',
            'skillcircle', 'official', 'moderator', 'mod', 'staff', 'api',
            'auth', 'login', 'signup', 'settings', 'profile', 'null', 'undefined'
        ]) then
            raise exception 'That username is reserved. Please choose another.';
        end if;
        if left(v_handle, 1) = '.' or right(v_handle, 1) = '.' or position('..' in v_handle) > 0 then
            raise exception 'Username cannot start/end with a dot or contain consecutive dots';
        end if;
        new.username := v_handle;
    end if;

    v_email := btrim(coalesce(new.email, ''));
    if v_email <> '' then
        if char_length(v_email) > 254
           or v_email !~ '^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$' then
            raise exception 'Enter a valid email address';
        end if;
        v_local := split_part(v_email, '@', 1);
        v_domain := split_part(v_email, '@', 2);
        if left(v_local, 1) = '.' or right(v_local, 1) = '.' or position('..' in v_local) > 0
           or v_domain ~ '(^\.|\.$|\.\.|^-|-$|\.-|-\.)' then
            raise exception 'Enter a valid email address';
        end if;
    end if;

    v_phone := btrim(coalesce(new.phone, ''));
    if v_phone <> '' then
        if v_phone !~ '^\+?[0-9\s\-()]{7,20}$' then
            raise exception 'Enter a valid phone number (7-15 digits)';
        end if;
        v_phone_digits := char_length(regexp_replace(v_phone, '[^0-9]', '', 'g'));
        if v_phone_digits < 7 or v_phone_digits > 15 then
            raise exception 'Enter a valid phone number (7-15 digits)';
        end if;
    end if;

    v_link := btrim(coalesce(new.work_link, ''));
    if v_link <> '' then
        if char_length(v_link) > 250 or v_link !~* '^https?://[^\s/$.?#].[^\s]*$' then
            raise exception 'Enter a valid link starting with https:// or http://';
        end if;
    end if;

    v_check_dob := (tg_op = 'INSERT')
        or (new.dob_year is distinct from old.dob_year)
        or (new.dob_month is distinct from old.dob_month)
        or (new.dob_day is distinct from old.dob_day);
    if v_check_dob then
        if new.dob_month is null or new.dob_month < 0 or new.dob_month > 11 then
            raise exception 'Please choose a valid date of birth';
        end if;
        begin
            v_dob := make_date(new.dob_year, new.dob_month + 1, new.dob_day);
        exception when others then
            raise exception 'Please choose a valid date of birth';
        end;
        if v_dob > current_date then
            raise exception 'Date of birth cannot be in the future';
        end if;
        v_age := extract(year from age(current_date, v_dob))::int;
        if v_age < 13 then
            raise exception 'You must be at least 13 years old to use SkillCircle';
        end if;
        if v_age > 100 then
            raise exception 'Please enter a valid date of birth';
        end if;
    end if;

    return new;
end;
$$;

revoke execute on function public.enforce_profile_input_validation() from public, anon, authenticated;

drop trigger if exists trg_profiles_input_validation on public.profiles;
create trigger trg_profiles_input_validation
    before insert or update on public.profiles
    for each row execute procedure public.enforce_profile_input_validation();

grant insert (preferred_swap_mode, free_days, contact_visibility)
    on table public.profiles to authenticated;
grant update (preferred_swap_mode, free_days, contact_visibility)
    on table public.profiles to authenticated;

-- User availability table (#57)
create table if not exists public.user_availability (
    user_id uuid not null references auth.users(id) on delete cascade,
    day_of_week int not null check (day_of_week between 0 and 6),
    start_hour int not null default 17 check (start_hour between 0 and 23),
    end_hour int not null default 19 check (end_hour between 1 and 24 and end_hour > start_hour),
    mode text not null default 'Both' check (mode in ('Online', 'In person', 'Both')),
    updated_at timestamptz not null default now(),
    primary key (user_id, day_of_week)
);

alter table public.user_availability enable row level security;
drop policy if exists "Availability readable by authenticated users" on public.user_availability;
create policy "Availability readable by authenticated users"
    on public.user_availability for select
    to authenticated
    using (true);
drop policy if exists "Users manage own availability" on public.user_availability;
create policy "Users manage own availability"
    on public.user_availability for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- 13b. Persistent Notifications (#34, #70)
create table if not exists public.notifications (
    id text primary key,
    recipient_id uuid not null references auth.users(id) on delete cascade,
    type text not null default 'info',
    title text not null,
    body text not null default '',
    related_id text,
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists idx_notifications_recipient_created
    on public.notifications (recipient_id, created_at desc);

alter table public.notifications enable row level security;
drop policy if exists "Users read own notifications" on public.notifications;
create policy "Users read own notifications"
    on public.notifications for select
    to authenticated
    using ((select auth.uid()) = recipient_id);
drop policy if exists "Users update own notifications" on public.notifications;
create policy "Users update own notifications"
    on public.notifications for update
    to authenticated
    using ((select auth.uid()) = recipient_id)
    with check ((select auth.uid()) = recipient_id);
drop policy if exists "Users delete own notifications" on public.notifications;
create policy "Users delete own notifications"
    on public.notifications for delete
    to authenticated
    using ((select auth.uid()) = recipient_id);

-- Only read state (is_read) may be updated by authenticated callers (#34).
create or replace function public.enforce_notification_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if current_user in ('anon', 'authenticated') then
        if new.id is distinct from old.id
           or new.recipient_id is distinct from old.recipient_id
           or new.type is distinct from old.type
           or new.title is distinct from old.title
           or new.body is distinct from old.body
           or new.related_id is distinct from old.related_id
           or new.created_at is distinct from old.created_at then
            raise exception 'Only notification read state can be updated';
        end if;
    end if;
    return new;
end;
$$;

revoke execute on function public.enforce_notification_invariants() from public, anon, authenticated;

drop trigger if exists trg_notifications_invariants on public.notifications;
create trigger trg_notifications_invariants
    before update on public.notifications
    for each row execute procedure public.enforce_notification_invariants();

create or replace function public.mark_all_notifications_read()
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_count int := 0;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    update public.notifications
    set is_read = true
    where recipient_id = v_uid and is_read = false;
    get diagnostics v_count = row_count;
    return v_count;
end;
$$;

revoke execute on function public.mark_all_notifications_read() from public, anon;
grant execute on function public.mark_all_notifications_read() to authenticated;

create or replace function public.create_notification_internal(
    p_recipient_id uuid,
    p_type text,
    p_title text,
    p_body text,
    p_related_id text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
    if p_recipient_id is null then
        return;
    end if;
    insert into public.notifications (id, recipient_id, type, title, body, related_id)
    values (
        'ntf_' || p_type || '_' || gen_random_uuid()::text,
        p_recipient_id,
        left(coalesce(nullif(btrim(p_type), ''), 'info'), 40),
        left(coalesce(nullif(btrim(p_title), ''), 'SkillCircle update'), 140),
        left(btrim(coalesce(p_body, '')), 400),
        p_related_id
    );
end;
$$;

revoke execute on function public.create_notification_internal(uuid, text, text, text, text) from public, anon, authenticated;

-- Trigger: swap request received / accepted / declined / counter-proposed
create or replace function public.notify_on_swap_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if tg_op = 'INSERT' and new.recipient_id is not null and new.recipient_id <> new.user_id then
        perform public.create_notification_internal(
            new.recipient_id,
            'swap',
            'New swap request from ' || coalesce(nullif(btrim(new.sender_name), ''), 'a member'),
            coalesce(nullif(btrim(new.learn_skill), ''), 'Skill swap') || ' · ' || coalesce(nullif(btrim(new.proposed_time), ''), 'Flexible time'),
            new.id
        );
    elsif tg_op = 'UPDATE' and (
        new.status is distinct from old.status
        or (new.status = 'COUNTER_PROPOSED' and (
            new.counter_proposed_time is distinct from old.counter_proposed_time
            or new.counter_proposed_start_at is distinct from old.counter_proposed_start_at
        ))
    ) then
        if new.status = 'ACCEPTED' and new.user_id is not null and new.user_id is distinct from new.recipient_id then
            perform public.create_notification_internal(
                new.user_id,
                'accept',
                coalesce(nullif(btrim(new.recipient_name), ''), 'Your partner') || ' accepted your swap',
                coalesce(nullif(btrim(new.learn_skill), ''), 'Skill swap request accepted'),
                new.id
            );
        elsif new.status = 'DECLINED' and new.user_id is not null and new.user_id is distinct from new.recipient_id then
            perform public.create_notification_internal(
                new.user_id,
                'swap',
                'Swap request declined',
                coalesce(nullif(btrim(new.recipient_name), ''), 'Your partner') || ' declined your request',
                new.id
            );
        elsif new.status = 'COUNTER_PROPOSED' then
            if (select auth.uid()) = new.user_id and new.recipient_id is not null and new.recipient_id <> new.user_id then
                perform public.create_notification_internal(
                    new.recipient_id,
                    'swap',
                    'New time proposed for swap',
                    coalesce(nullif(btrim(new.sender_name), ''), 'Your partner') || ' proposed another time',
                    new.id
                );
            elsif new.user_id is not null and new.user_id is distinct from new.recipient_id then
                perform public.create_notification_internal(
                    new.user_id,
                    'swap',
                    'New time proposed for swap',
                    coalesce(nullif(btrim(new.recipient_name), ''), 'Your partner') || ' proposed another time',
                    new.id
                );
            end if;
        end if;
    end if;
    return new;
end;
$$;

drop trigger if exists trg_notify_swap_change on public.swap_requests;
create trigger trg_notify_swap_change
    after insert or update on public.swap_requests
    for each row execute procedure public.notify_on_swap_change();

-- Trigger: chat message notification for recipient only
create or replace function public.notify_on_chat_message()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if not coalesce(new.is_welcome_banner, false)
       and new.recipient_id is not null
       and new.recipient_id <> coalesce(new.sender_id, new.user_id) then
        perform public.create_notification_internal(
            new.recipient_id,
            'message',
            coalesce(nullif(btrim(new.sender_name), ''), 'New message'),
            left(
                coalesce(
                    nullif(btrim(new.body), ''),
                    case
                        when new.schedule_invite_state is not null then 'Sent a class schedule invite'
                        else 'Sent a message'
                    end
                ),
                180
            ),
            new.thread_id
        );
    end if;
    return new;
end;
$$;

drop trigger if exists trg_notify_chat_message on public.chat_messages;
create trigger trg_notify_chat_message
    after insert on public.chat_messages
    for each row execute procedure public.notify_on_chat_message();

-- Trigger: credit ledger events create notification rows
create or replace function public.notify_on_credit_ledger()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if new.entry_type in ('CLASS_COMPLETED', 'WEEKLY_REFILL', 'WORKSHOP_REFUND') and new.amount > 0 then
        perform public.create_notification_internal(
            new.user_id,
            'wallet',
            'You received +' || new.amount::text || ' time credit' || case when new.amount > 1 then 's' else '' end,
            coalesce(nullif(btrim(new.title), ''), 'Time credit update'),
            new.reference_id
        );
    end if;
    return new;
end;
$$;

drop trigger if exists trg_notify_credit_ledger on public.credit_ledger;
create trigger trg_notify_credit_ledger
    after insert on public.credit_ledger
    for each row execute procedure public.notify_on_credit_ledger();

-- Trigger: scheduled class inserted directly with a distinct partner (invite accept notifies sender in accept_schedule_invite)
create or replace function public.notify_on_scheduled_class_insert()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if new.source_invite_message_id is null
       and new.partner_id is not null
       and new.partner_id <> new.user_id then
        perform public.create_notification_internal(
            new.partner_id,
            'clock',
            'New class scheduled: ' || coalesce(nullif(btrim(new.topic), ''), 'Session'),
            new.day_of_month::text || ' ' || new.month_name || ' · ' || new.timing_label,
            new.id
        );
    end if;
    return new;
end;
$$;

drop trigger if exists trg_notify_scheduled_class_insert on public.scheduled_classes;
create trigger trg_notify_scheduled_class_insert
    after insert on public.scheduled_classes
    for each row execute procedure public.notify_on_scheduled_class_insert();

-- 13c. Structured swap expiry & counter-propose (#31, #58)
alter table public.swap_requests add column if not exists proposed_start_at timestamptz;
alter table public.swap_requests add column if not exists expires_at timestamptz default (now() + interval '72 hours');
alter table public.swap_requests add column if not exists counter_proposed_time text not null default '';
alter table public.swap_requests add column if not exists counter_proposed_start_at timestamptz;
alter table public.swap_requests add column if not exists counter_message text not null default '';
alter table public.swap_requests add column if not exists counter_proposed_by uuid references auth.users(id) on delete set null;

do $$
begin
    update public.swap_requests
    set counter_proposed_by = recipient_id
    where status = 'COUNTER_PROPOSED'
      and counter_proposed_by is null
      and recipient_id is not null;
end $$;

-- Enforce future proposed_start_at and protect timestamp/counter-proposal columns (#31, #58)
create or replace function public.enforce_swap_request_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if tg_op = 'INSERT' then
        if new.sender_id is null then
            new.sender_id := new.user_id;
        end if;
        if new.user_id is null then
            new.user_id := new.sender_id;
        end if;
        if new.sender_id is distinct from new.user_id then
            raise exception 'sender_id must match user_id';
        end if;
        if (new.recipient_id is not null and (new.recipient_id = new.user_id or new.recipient_id = new.sender_id))
           or lower(btrim(new.mentor_id)) = lower(new.user_id::text) then
            raise exception 'You cannot send a swap request to yourself';
        end if;
        if new.proposed_start_at is not null and new.proposed_start_at <= now() then
            raise exception 'Proposed swap time must be in the future';
        end if;
        if new.expires_at is null then
            new.expires_at := now() + interval '72 hours';
        end if;
        new.updated_at := now();
        return new;
    end if;

    -- On direct UPDATE, authenticated/anon callers may only transition status (and updated_at).
    -- Security definer RPCs (counter_propose_swap, expire_stale_swap_requests) execute as owner.
    if current_user in ('anon', 'authenticated') then
        if new.id is distinct from old.id
           or new.user_id is distinct from old.user_id
           or new.sender_id is distinct from old.sender_id
           or new.recipient_id is distinct from old.recipient_id
           or new.mentor_id is distinct from old.mentor_id
           or new.sender_name is distinct from old.sender_name
           or new.recipient_name is distinct from old.recipient_name
           or new.teach_skill is distinct from old.teach_skill
           or new.learn_skill is distinct from old.learn_skill
           or new.proposed_time is distinct from old.proposed_time
           or new.proposed_start_at is distinct from old.proposed_start_at
           or new.expires_at is distinct from old.expires_at
           or new.counter_proposed_time is distinct from old.counter_proposed_time
           or new.counter_proposed_start_at is distinct from old.counter_proposed_start_at
           or new.counter_message is distinct from old.counter_message
           or new.counter_proposed_by is distinct from old.counter_proposed_by
           or new.mode is distinct from old.mode
           or new.message is distinct from old.message
           or new.is_sent_by_me is distinct from old.is_sent_by_me
           or new.note is distinct from old.note
           or new.created_at is distinct from old.created_at then
            raise exception 'Only swap status can be updated';
        end if;
    end if;
    new.updated_at := now();
    return new;
end;
$$;

revoke execute on function public.enforce_swap_request_invariants() from public, anon, authenticated;

do $$
begin
    alter table public.swap_requests drop constraint if exists swap_requests_status_check;
    alter table public.swap_requests
        add constraint swap_requests_status_check
        check (status in ('PENDING', 'SEEN', 'ACCEPTED', 'DECLINED', 'COUNTER_PROPOSED', 'EXPIRED'));
exception when others then null;
end $$;

-- Keep active counter-proposals guarded against duplicate swap requests (#58)
drop index if exists public.idx_swap_requests_unique_pending_sender_target;
create unique index if not exists idx_swap_requests_unique_pending_sender_target
    on public.swap_requests (coalesce(sender_id, user_id), lower(btrim(mentor_id)))
    where status in ('PENDING', 'SEEN', 'COUNTER_PROPOSED');

drop index if exists public.idx_swap_requests_unique_pending_pair;
create unique index if not exists idx_swap_requests_unique_pending_pair
    on public.swap_requests (
        least(coalesce(sender_id, user_id), recipient_id),
        greatest(coalesce(sender_id, user_id), recipient_id)
    )
    where recipient_id is not null and status in ('PENDING', 'SEEN', 'COUNTER_PROPOSED');

-- Allow sender to accept/decline recipient counter-proposals, and recipient to respond to pending/counter-back (#58)
drop policy if exists "Recipients can respond to swap requests" on public.swap_requests;
create policy "Recipients can respond to swap requests"
    on public.swap_requests for update
    to authenticated
    using (
        (
            (select auth.uid()) = recipient_id
            and status in ('PENDING', 'SEEN')
        )
        or (
            status = 'COUNTER_PROPOSED'
            and coalesce(counter_proposed_by, recipient_id) is distinct from (select auth.uid())
            and (
                (select auth.uid()) = sender_id
                or (select auth.uid()) = user_id
                or (select auth.uid()) = recipient_id
            )
        )
    )
    with check (
        status in ('ACCEPTED', 'DECLINED', 'SEEN')
        and (
            (select auth.uid()) = recipient_id
            or (select auth.uid()) = sender_id
            or (select auth.uid()) = user_id
        )
    );

drop policy if exists "Senders can withdraw pending swap requests" on public.swap_requests;
create policy "Senders can withdraw pending swap requests"
    on public.swap_requests for delete
    to authenticated
    using (
        (
            (select auth.uid()) = sender_id
            or (select auth.uid()) = user_id
        )
        and status in ('PENDING', 'SEEN', 'COUNTER_PROPOSED')
    );

-- Notify both sender and recipient on counter-proposal, response to counter, and expiry (#58)
create or replace function public.notify_on_swap_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_actor uuid := (select auth.uid());
    v_target uuid;
    v_actor_name text;
begin
    if tg_op = 'INSERT' and new.recipient_id is not null and new.recipient_id <> new.user_id then
        perform public.create_notification_internal(
            new.recipient_id,
            'swap',
            'New swap request from ' || coalesce(nullif(btrim(new.sender_name), ''), 'a member'),
            coalesce(nullif(btrim(new.learn_skill), ''), 'Skill swap') || ' · ' || coalesce(nullif(btrim(new.proposed_time), ''), 'Flexible time'),
            new.id
        );
    elsif tg_op = 'UPDATE' and (
        new.status is distinct from old.status
        or (new.status = 'COUNTER_PROPOSED' and (
            new.counter_proposed_time is distinct from old.counter_proposed_time
            or new.counter_proposed_start_at is distinct from old.counter_proposed_start_at
        ))
    ) then
        if new.status = 'ACCEPTED' then
            if v_actor is not null and v_actor = new.user_id and new.recipient_id is not null and new.recipient_id <> new.user_id then
                v_target := new.recipient_id;
                v_actor_name := coalesce(nullif(btrim(new.sender_name), ''), 'Your partner');
            elsif new.user_id is not null and new.user_id is distinct from new.recipient_id then
                v_target := new.user_id;
                v_actor_name := coalesce(nullif(btrim(new.recipient_name), ''), 'Your partner');
            end if;
            if v_target is not null then
                perform public.create_notification_internal(
                    v_target,
                    'accept',
                    v_actor_name || ' accepted your swap',
                    coalesce(nullif(btrim(new.learn_skill), ''), 'Skill swap request accepted'),
                    new.id
                );
            end if;
        elsif new.status = 'DECLINED' then
            if v_actor is not null and v_actor = new.user_id and new.recipient_id is not null and new.recipient_id <> new.user_id then
                v_target := new.recipient_id;
                v_actor_name := coalesce(nullif(btrim(new.sender_name), ''), 'Your partner');
            elsif new.user_id is not null and new.user_id is distinct from new.recipient_id then
                v_target := new.user_id;
                v_actor_name := coalesce(nullif(btrim(new.recipient_name), ''), 'Your partner');
            end if;
            if v_target is not null then
                perform public.create_notification_internal(
                    v_target,
                    'swap',
                    'Swap request declined',
                    v_actor_name || ' declined your swap request',
                    new.id
                );
            end if;
        elsif new.status = 'COUNTER_PROPOSED' then
            if coalesce(new.counter_proposed_by, v_actor) = new.user_id
               and new.recipient_id is not null and new.recipient_id <> new.user_id then
                perform public.create_notification_internal(
                    new.recipient_id,
                    'swap',
                    'New time proposed for swap',
                    coalesce(nullif(btrim(new.sender_name), ''), 'Your partner') || ' proposed ' || coalesce(nullif(btrim(new.counter_proposed_time), ''), 'another time'),
                    new.id
                );
            elsif new.user_id is not null and new.user_id is distinct from new.recipient_id then
                perform public.create_notification_internal(
                    new.user_id,
                    'swap',
                    'New time proposed for swap',
                    coalesce(nullif(btrim(new.recipient_name), ''), 'Your partner') || ' proposed ' || coalesce(nullif(btrim(new.counter_proposed_time), ''), 'another time'),
                    new.id
                );
            end if;
        elsif new.status = 'EXPIRED' and old.status in ('PENDING', 'SEEN', 'COUNTER_PROPOSED') then
            if new.user_id is not null then
                perform public.create_notification_internal(
                    new.user_id,
                    'swap',
                    'Swap request expired',
                    'Your pending swap request expired without a response',
                    new.id
                );
            end if;
            if new.recipient_id is not null and new.recipient_id is distinct from new.user_id then
                perform public.create_notification_internal(
                    new.recipient_id,
                    'swap',
                    'Swap request expired',
                    'A swap request expired without a response',
                    new.id
                );
            end if;
        end if;
    end if;
    return new;
end;
$$;

create or replace function public.expire_stale_swap_requests()
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_count int := 0;
begin
    update public.swap_requests
    set status = 'EXPIRED', updated_at = now()
    where status in ('PENDING', 'SEEN', 'COUNTER_PROPOSED')
      and expires_at is not null
      and expires_at <= now();
    get diagnostics v_count = row_count;
    return v_count;
end;
$$;

revoke execute on function public.expire_stale_swap_requests() from public, anon;
grant execute on function public.expire_stale_swap_requests() to authenticated;

create or replace function public.counter_propose_swap(
    p_swap_id text,
    p_counter_time text,
    p_counter_start_at timestamptz default null,
    p_counter_message text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_row public.swap_requests%rowtype;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if coalesce(btrim(p_counter_time), '') = '' and p_counter_start_at is null then
        raise exception 'Counter-proposed time is required';
    end if;
    if p_counter_start_at is not null and p_counter_start_at <= now() then
        raise exception 'Counter-proposed time must be in the future';
    end if;

    select * into v_row from public.swap_requests where id = p_swap_id for update;
    if not found then
        raise exception 'Swap request not found';
    end if;
    if v_row.recipient_id is distinct from v_uid
       and v_row.user_id is distinct from v_uid
       and v_row.sender_id is distinct from v_uid then
        raise exception 'Not a participant of this swap';
    end if;
    if v_row.status not in ('PENDING', 'SEEN', 'COUNTER_PROPOSED') then
        raise exception 'Only active swap requests can be counter-proposed';
    end if;
    if v_row.expires_at is not null and v_row.expires_at <= now() then
        raise exception 'This swap request has expired';
    end if;
    if v_row.status in ('PENDING', 'SEEN') and v_row.recipient_id is distinct from v_uid then
        raise exception 'Only the recipient can counter-propose a pending swap request';
    end if;
    if v_row.status = 'COUNTER_PROPOSED'
       and coalesce(v_row.counter_proposed_by, v_row.recipient_id) = v_uid then
        raise exception 'Waiting for the other participant to respond to your counter-proposal';
    end if;

    update public.swap_requests
    set status = 'COUNTER_PROPOSED',
        counter_proposed_time = left(btrim(coalesce(p_counter_time, '')), 120),
        counter_proposed_start_at = p_counter_start_at,
        counter_message = left(btrim(coalesce(p_counter_message, '')), 500),
        counter_proposed_by = v_uid,
        expires_at = now() + interval '72 hours',
        updated_at = now()
    where id = p_swap_id
    returning * into v_row;

    return jsonb_build_object(
        'id', v_row.id,
        'status', v_row.status,
        'counter_proposed_time', v_row.counter_proposed_time,
        'counter_proposed_start_at', v_row.counter_proposed_start_at,
        'counter_message', v_row.counter_message,
        'counter_proposed_by', v_row.counter_proposed_by,
        'expires_at', v_row.expires_at
    );
end;
$$;

revoke execute on function public.counter_propose_swap(text, text, timestamptz, text) from public, anon;
grant execute on function public.counter_propose_swap(text, text, timestamptz, text) to authenticated;

-- 13d. Session lifecycle: reschedule, cancel with reason, no-show, 48h timeout completion (#59)
alter table public.scheduled_classes add column if not exists reschedule_reason text not null default '';
alter table public.scheduled_classes add column if not exists cancel_reason text not null default '';
alter table public.scheduled_classes add column if not exists rescheduled_by uuid references auth.users(id) on delete set null;
alter table public.scheduled_classes add column if not exists cancelled_by uuid references auth.users(id) on delete set null;
alter table public.scheduled_classes add column if not exists no_show_reason text not null default '';
alter table public.scheduled_classes add column if not exists no_show_reported_by uuid references auth.users(id) on delete set null;

do $$
begin
    alter table public.scheduled_classes drop constraint if exists scheduled_classes_status_check;
    alter table public.scheduled_classes
        add constraint scheduled_classes_status_check
        check (status in ('scheduled', 'rescheduled', 'completed', 'cancelled', 'no_show'));
exception when others then null;
end $$;

create or replace function public.request_reschedule_class(
    p_class_id text,
    p_month_name text,
    p_day_of_month int,
    p_year int,
    p_timing_label text,
    p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_cls public.scheduled_classes%rowtype;
    v_other uuid;
    v_target_date date;
    v_reason text := left(btrim(coalesce(p_reason, '')), 300);
    v_timing text := btrim(coalesce(p_timing_label, ''));
    v_body text;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_timing = '' then
        raise exception 'Please choose a time slot';
    end if;
    v_target_date := public.parse_scheduled_class_date(p_year, p_month_name, p_day_of_month);
    if v_target_date is null then
        raise exception 'Please choose a valid class date';
    end if;
    if v_target_date < current_date then
        raise exception 'Class date cannot be in the past';
    end if;
    select * into v_cls from public.scheduled_classes where id = p_class_id for update;
    if not found then
        raise exception 'Class not found';
    end if;
    if v_cls.user_id <> v_uid and v_cls.partner_id is distinct from v_uid then
        raise exception 'Not authorized to reschedule this class';
    end if;
    if v_cls.status in ('completed', 'cancelled', 'no_show') or v_cls.completed_at is not null then
        raise exception 'Completed, cancelled, or no-show classes cannot be rescheduled';
    end if;

    update public.scheduled_classes
    set month_name = p_month_name,
        day_of_month = p_day_of_month,
        year = p_year,
        timing_label = v_timing,
        class_date = v_target_date,
        status = 'rescheduled',
        reschedule_reason = v_reason,
        rescheduled_by = v_uid
    where id = p_class_id
    returning * into v_cls;

    -- Clear any stale pre-reschedule completion confirmation and review so the new session requires fresh feedback
    delete from public.class_completions where class_id = v_cls.id;
    delete from public.reviews where session_id = v_cls.id;

    v_body := p_day_of_month::text || ' ' || p_month_name || ' · ' || v_timing;
    if v_reason <> '' then
        v_body := v_body || ' · Reason: ' || v_reason;
    end if;

    v_other := case when v_cls.user_id = v_uid then v_cls.partner_id else v_cls.user_id end;
    if v_other is not null and v_other <> v_uid then
        perform public.create_notification_internal(
            v_other,
            'clock',
            'Class rescheduled: ' || coalesce(nullif(btrim(v_cls.topic), ''), 'Session'),
            v_body,
            v_cls.id
        );
    end if;

    return jsonb_build_object(
        'id', v_cls.id,
        'status', v_cls.status,
        'reschedule_reason', v_reason
    );
end;
$$;

revoke execute on function public.request_reschedule_class(text, text, int, int, text, text) from public, anon;
grant execute on function public.request_reschedule_class(text, text, int, int, text, text) to authenticated;

create or replace function public.report_no_show_class(
    p_class_id text,
    p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_class_id text := btrim(coalesce(p_class_id, ''));
    v_reason text := left(btrim(coalesce(p_reason, '')), 300);
    v_cls public.scheduled_classes%rowtype;
    v_other uuid;
    v_body text;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_class_id = '' then
        raise exception 'Class ID is required';
    end if;

    select * into v_cls
    from public.scheduled_classes
    where id = v_clean_class_id
      and (user_id = v_uid or partner_id = v_uid)
    for update;

    if not found then
        raise exception 'Scheduled class not found for user';
    end if;
    if v_cls.partner_id is null then
        raise exception 'No-show can only be reported on peer sessions';
    end if;
    if v_cls.status = 'completed' or v_cls.completed_at is not null then
        raise exception 'Completed classes cannot be marked as no-show';
    end if;
    if v_cls.status = 'cancelled' then
        raise exception 'Cancelled classes cannot be marked as no-show';
    end if;
    if v_cls.status = 'no_show' then
        return jsonb_build_object(
            'id', v_cls.id,
            'status', 'no_show',
            'changed', false,
            'no_show_reason', coalesce(v_cls.no_show_reason, '')
        );
    end if;

    update public.scheduled_classes
    set status = 'no_show',
        no_show_reason = v_reason,
        no_show_reported_by = v_uid
    where id = v_cls.id
      and status in ('scheduled', 'rescheduled');

    if not found then
        return jsonb_build_object(
            'id', v_cls.id,
            'status', v_cls.status,
            'changed', false,
            'no_show_reason', coalesce(v_cls.no_show_reason, '')
        );
    end if;

    -- Ensure no pending confirmation or review can linger for a no-show session
    delete from public.class_completions where class_id = v_cls.id;
    delete from public.reviews where session_id = v_cls.id;

    v_body := v_cls.day_of_month::text || ' ' || v_cls.month_name || ' · ' || v_cls.timing_label;
    if v_reason <> '' then
        v_body := v_body || ' · Reason: ' || v_reason;
    end if;

    v_other := case when v_cls.user_id = v_uid then v_cls.partner_id else v_cls.user_id end;
    if v_other is not null and v_other <> v_uid then
        perform public.create_notification_internal(
            v_other,
            'clock',
            'No-show reported: ' || coalesce(nullif(btrim(v_cls.topic), ''), 'Session'),
            v_body,
            v_cls.id
        );
    end if;

    return jsonb_build_object(
        'id', v_cls.id,
        'status', 'no_show',
        'changed', true,
        'no_show_reason', v_reason
    );
end;
$$;

revoke execute on function public.report_no_show_class(text, text) from public, anon;
grant execute on function public.report_no_show_class(text, text) to authenticated;

-- Trusted RPC: Finalize caller's peer sessions whose first confirmation passed the 48h timeout rule
create or replace function public.finalize_timed_out_class_completions()
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_class_id text;
    v_count int := 0;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;

    for v_class_id in
        select sc.id
        from public.scheduled_classes sc
        where (sc.user_id = v_uid or sc.partner_id = v_uid)
          and sc.partner_id is not null
          and sc.status in ('scheduled', 'rescheduled')
          and sc.completed_at is null
          and exists (
              select 1
              from public.class_completions cc
              where cc.class_id = sc.id
              having count(*) = 1
                 and min(cc.confirmed_at) <= now() - interval '48 hours'
          )
        for update of sc skip locked
    loop
        if public.finalize_peer_class_completion_internal(v_class_id, v_uid, true, 5, '{}') then
            v_count := v_count + 1;
        end if;
    end loop;

    return v_count;
end;
$$;

revoke execute on function public.finalize_timed_out_class_completions() from public, anon;
grant execute on function public.finalize_timed_out_class_completions() to authenticated;

-- 13e. Real Reviews table & rating aggregation (#60)
create table if not exists public.reviews (
    id text primary key,
    session_id text not null,
    reviewer_id uuid not null references auth.users(id) on delete cascade,
    reviewee_id uuid not null references auth.users(id) on delete cascade,
    reviewer_name text not null default '',
    stars int not null check (stars between 1 and 5),
    tags jsonb not null default '[]'::jsonb,
    review_text text not null default '' check (char_length(review_text) <= 600),
    created_at timestamptz not null default now(),
    unique (session_id, reviewer_id),
    check (reviewer_id <> reviewee_id)
);

create index if not exists idx_reviews_reviewee_id on public.reviews (reviewee_id, created_at desc);

alter table public.reviews enable row level security;
revoke all on table public.reviews from public, anon;
revoke update, delete, truncate on table public.reviews from authenticated;
grant select, insert on table public.reviews to authenticated;

drop policy if exists "Reviews readable by authenticated users" on public.reviews;
create policy "Reviews readable by authenticated users"
    on public.reviews for select
    to authenticated
    using (true);
drop policy if exists "Session participants can insert own review" on public.reviews;
create policy "Session participants can insert own review"
    on public.reviews for insert
    to authenticated
    with check (
        (select auth.uid()) = reviewer_id
        and reviewer_id <> reviewee_id
        and exists (
            select 1 from public.scheduled_classes sc
            where sc.id = session_id
              and sc.status not in ('cancelled', 'no_show')
              and ((sc.user_id = reviewer_id and sc.partner_id = reviewee_id)
                or (sc.partner_id = reviewer_id and sc.user_id = reviewee_id))
        )
    );

create or replace function public.sync_profile_rating_from_reviews()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_target uuid := case when tg_op = 'DELETE' then old.reviewee_id else new.reviewee_id end;
    v_avg double precision;
begin
    select coalesce(round(avg(stars)::numeric, 1)::double precision, 0)
      into v_avg
    from public.reviews
    where reviewee_id = v_target;

    update public.profiles
    set rating = least(5, greatest(0, v_avg)),
        updated_at = now()
    where id = v_target;
    return case when tg_op = 'DELETE' then old else new end;
end;
$$;

revoke execute on function public.sync_profile_rating_from_reviews() from public, anon, authenticated;

drop trigger if exists trg_reviews_sync_rating on public.reviews;
create trigger trg_reviews_sync_rating
    after insert or update or delete on public.reviews
    for each row execute procedure public.sync_profile_rating_from_reviews();

-- Extend search_members to expose real average rating and review count from public.reviews (#60)
drop function if exists public.search_members(text, int, int);
create or replace function public.search_members(
    search_query text default '',
    page_limit int default 25,
    page_offset int default 0
)
returns table (
    id uuid,
    username text,
    first_name text,
    last_name text,
    occupation text,
    skill_owned text,
    experience_years int,
    location text,
    work_link text,
    description text,
    achievements text,
    avatar_url text,
    swaps_count int,
    likes_count int,
    language text,
    preferred_swap_mode text,
    free_days int[],
    rating double precision,
    reviews_count int
)
language sql
security definer
set search_path = ''
as $$
    select
        p.id,
        p.username,
        p.first_name,
        p.last_name,
        p.occupation,
        p.skill_owned,
        p.experience_years,
        p.location,
        p.work_link,
        p.description,
        p.achievements,
        p.avatar_url,
        p.swaps_count,
        p.likes_count,
        p.language,
        p.preferred_swap_mode,
        p.free_days,
        coalesce(rv.avg_rating, 0)::double precision as rating,
        coalesce(rv.review_count, 0)::int as reviews_count
    from public.profiles p
    left join lateral (
        select
            round(avg(r.stars)::numeric, 1)::double precision as avg_rating,
            count(*)::int as review_count
        from public.reviews r
        where r.reviewee_id = p.id
    ) rv on true
    where (
        btrim(coalesce(search_query, '')) = ''
        or (
            ltrim(btrim(search_query), '@') <> ''
            and lower(p.username) like '%' || public.escape_like_pattern(lower(ltrim(btrim(search_query), '@'))) || '%' escape '\'
        )
        or lower(trim(p.first_name || ' ' || p.last_name)) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
        or lower(p.occupation) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
        or lower(p.skill_owned) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
    )
    and (btrim(p.username) <> '' or btrim(p.first_name) <> '')
    and (
        p.id is distinct from (select auth.uid())
        or (
            btrim(p.username) <> ''
            and lower(p.username) = lower(ltrim(btrim(coalesce(search_query, '')), '@'))
        )
    )
    order by
        case
            when ltrim(btrim(coalesce(search_query, '')), '@') <> ''
                 and lower(p.username) = lower(ltrim(btrim(coalesce(search_query, '')), '@'))
            then 0
            else 1
        end,
        p.updated_at desc,
        p.id asc
    limit least(greatest(coalesce(page_limit, 25), 1), 50)
    offset greatest(coalesce(page_offset, 0), 0);
$$;

revoke execute on function public.search_members(text, int, int) from public, anon;
grant execute on function public.search_members(text, int, int) to authenticated;

-- 13f. Reports & Blocks Moderation Queue (#61)
create table if not exists public.reports (
    id text primary key,
    reporter_id uuid not null references auth.users(id) on delete cascade,
    reported_user_id uuid references auth.users(id) on delete set null,
    reported_name text not null default '',
    reason text not null check (char_length(reason) between 3 and 300),
    details text not null default '' check (char_length(details) <= 1000),
    status text not null default 'open' check (status in ('open', 'reviewed', 'dismissed')),
    resolution_note text not null default '',
    resolved_by uuid references auth.users(id) on delete set null,
    resolved_at timestamptz,
    created_at timestamptz not null default now()
);

create index if not exists idx_reports_status_created on public.reports (status, created_at desc);

alter table public.reports enable row level security;
drop policy if exists "Users insert own reports" on public.reports;
create policy "Users insert own reports"
    on public.reports for insert
    to authenticated
    with check ((select auth.uid()) = reporter_id);
drop policy if exists "Reporters and admins read reports" on public.reports;
create policy "Reporters and admins read reports"
    on public.reports for select
    to authenticated
    using ((select auth.uid()) = reporter_id or public.is_current_user_admin());
drop policy if exists "Admins update reports" on public.reports;
create policy "Admins update reports"
    on public.reports for update
    to authenticated
    using (public.is_current_user_admin())
    with check (public.is_current_user_admin());

create table if not exists public.blocks (
    blocker_id uuid not null references auth.users(id) on delete cascade,
    blocked_user_id uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (blocker_id, blocked_user_id),
    check (blocker_id <> blocked_user_id)
);

alter table public.blocks enable row level security;
drop policy if exists "Users manage own blocks" on public.blocks;
create policy "Users manage own blocks"
    on public.blocks for all
    to authenticated
    using ((select auth.uid()) = blocker_id)
    with check ((select auth.uid()) = blocker_id);

-- 13g. Skill Taxonomy & Structured User Skills (#63)
create table if not exists public.skills (
    id text primary key,
    name text not null unique,
    category text not null,
    created_at timestamptz not null default now()
);

alter table public.skills add column if not exists is_custom boolean not null default false;
alter table public.skills add column if not exists suggested_by uuid references auth.users(id) on delete set null;
alter table public.skills add column if not exists status text not null default 'approved';

do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conname = 'skills_status_check'
          and conrelid = 'public.skills'::regclass
    ) then
        alter table public.skills
            add constraint skills_status_check
            check (status in ('approved', 'pending', 'rejected'));
    end if;
end $$;

create unique index if not exists idx_skills_name_lower_unique
    on public.skills (lower(btrim(name)));

alter table public.skills enable row level security;
revoke insert, update, delete, truncate on table public.skills from public, anon, authenticated;
grant select on table public.skills to anon, authenticated;

drop policy if exists "Skills readable by everyone" on public.skills;
drop policy if exists "Approved skills readable by everyone" on public.skills;
create policy "Approved skills readable by everyone"
    on public.skills for select
    to anon, authenticated
    using (status = 'approved');

drop policy if exists "Users can view own suggested skills" on public.skills;
create policy "Users can view own suggested skills"
    on public.skills for select
    to authenticated
    using ((select auth.uid()) = suggested_by);

drop policy if exists "Admins can view all skills" on public.skills;
create policy "Admins can view all skills"
    on public.skills for select
    to authenticated
    using (public.is_current_user_admin());

create table if not exists public.user_skills (
    user_id uuid not null references auth.users(id) on delete cascade,
    skill_id text not null references public.skills(id) on delete cascade,
    kind text not null check (kind in ('teach', 'want')),
    level text not null default 'Intermediate' check (level in ('Beginner', 'Intermediate', 'Advanced')),
    created_at timestamptz not null default now(),
    primary key (user_id, skill_id, kind)
);

create index if not exists idx_user_skills_skill_kind on public.user_skills (skill_id, kind);
create index if not exists idx_user_skills_user_kind on public.user_skills (user_id, kind);

alter table public.user_skills enable row level security;
revoke all on table public.user_skills from public, anon;
grant select, insert, update, delete on table public.user_skills to authenticated;

drop policy if exists "User skills readable by authenticated users" on public.user_skills;
create policy "User skills readable by authenticated users"
    on public.user_skills for select
    to authenticated
    using (true);
drop policy if exists "Users manage own skills" on public.user_skills;
create policy "Users manage own skills"
    on public.user_skills for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

insert into public.skills (id, name, category) values
('guitar', 'Guitar', 'Music'),
('piano', 'Piano', 'Music'),
('vocals', 'Vocals', 'Music'),
('songwriting', 'Songwriting', 'Music'),
('audio_production', 'Audio Production', 'Music'),
('drums', 'Drums', 'Music'),
('python', 'Python Basics', 'Coding'),
('mobile_ui', 'Mobile UI', 'Coding'),
('web_dev', 'Web Development', 'Coding'),
('kotlin', 'Kotlin', 'Coding'),
('javascript', 'JavaScript', 'Coding'),
('swift', 'Swift', 'Coding'),
('rust', 'Rust', 'Coding'),
('sql', 'SQL', 'Coding'),
('data_science', 'Data Science', 'Coding'),
('figma', 'Figma', 'Design'),
('ui_ux', 'UI/UX Design', 'Design'),
('graphic_design', 'Graphic Design', 'Design'),
('illustration', 'Illustration', 'Design'),
('branding', 'Branding', 'Design'),
('photography', 'Photography', 'Creative'),
('video_editing', 'Video Editing', 'Creative'),
('chess', 'Chess', 'Creative'),
('writing', 'Creative Writing', 'Creative'),
('public_speaking', 'Public Speaking', 'Communication'),
('english', 'Spoken English', 'Languages'),
('hindi', 'Hindi', 'Languages'),
('kannada', 'Kannada', 'Languages'),
('spanish', 'Spanish', 'Languages'),
('french', 'French', 'Languages'),
('german', 'German', 'Languages'),
('japanese', 'Japanese', 'Languages'),
('cooking', 'Home Cooking', 'Cooking'),
('baking', 'Baking', 'Cooking'),
('south_indian_cooking', 'South Indian Cooking', 'Cooking'),
('yoga', 'Yoga & Mobility', 'Fitness'),
('strength_training', 'Strength Training', 'Fitness'),
('running', 'Running', 'Fitness'),
('pilates', 'Pilates', 'Fitness'),
('salsa', 'Salsa', 'Dance'),
('hip_hop_dance', 'Hip Hop Dance', 'Dance'),
('contemporary_dance', 'Contemporary Dance', 'Dance'),
('finance', 'Personal Finance', 'Finance')
on conflict do nothing;

-- 13h. Community Posts, Comments, Member List & Preview (#65)
create table if not exists public.community_posts (
    id text primary key,
    community_id text not null references public.communities(id) on delete cascade,
    author_id uuid not null references auth.users(id) on delete cascade,
    author_name text not null default '',
    body text not null check (char_length(body) between 1 and 1000),
    created_at timestamptz not null default now()
);

do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conname = 'community_posts_body_not_blank_check'
          and conrelid = 'public.community_posts'::regclass
    ) then
        alter table public.community_posts
            add constraint community_posts_body_not_blank_check
            check (char_length(btrim(body)) between 1 and 1000);
    end if;
end $$;

create index if not exists idx_community_posts_community on public.community_posts (community_id, created_at desc);
create index if not exists idx_community_posts_author_id on public.community_posts (author_id);

alter table public.community_posts enable row level security;
revoke all on table public.community_posts from public, anon, authenticated;
grant select, insert, delete on table public.community_posts to authenticated;

drop policy if exists "Community posts readable by authenticated users" on public.community_posts;
drop policy if exists "Community posts readable by members" on public.community_posts;
create policy "Community posts readable by members"
    on public.community_posts for select
    to authenticated
    using (
        exists (
            select 1 from public.community_members cm
            where cm.community_id = community_posts.community_id
              and cm.user_id = (select auth.uid())
              and cm.status = 'joined'
        )
    );

drop policy if exists "Community members can create posts" on public.community_posts;
create policy "Community members can create posts"
    on public.community_posts for insert
    to authenticated
    with check (
        (select auth.uid()) = author_id
        and char_length(btrim(body)) between 1 and 1000
        and exists (
            select 1 from public.community_members cm
            where cm.community_id = community_posts.community_id
              and cm.user_id = (select auth.uid())
              and cm.status = 'joined'
        )
    );

drop policy if exists "Authors or creators can delete community posts" on public.community_posts;
create policy "Authors or creators can delete community posts"
    on public.community_posts for delete
    to authenticated
    using (
        (select auth.uid()) = author_id
        or exists (
            select 1 from public.communities c
            where c.id = community_posts.community_id
              and c.created_by = (select auth.uid())
        )
    );

create table if not exists public.community_post_comments (
    id text primary key,
    post_id text not null references public.community_posts(id) on delete cascade,
    community_id text not null references public.communities(id) on delete cascade,
    author_id uuid not null references auth.users(id) on delete cascade,
    author_name text not null default '',
    body text not null check (char_length(btrim(body)) between 1 and 500),
    created_at timestamptz not null default now()
);

create index if not exists idx_community_post_comments_post on public.community_post_comments (post_id, created_at asc);
create index if not exists idx_community_post_comments_community on public.community_post_comments (community_id, created_at asc);
create index if not exists idx_community_post_comments_author_id on public.community_post_comments (author_id);

create or replace function public.enforce_community_comment_integrity()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_post_community_id text;
begin
    select cp.community_id into v_post_community_id
    from public.community_posts cp
    where cp.id = new.post_id;
    if v_post_community_id is null then
        raise exception 'Parent post not found';
    end if;
    if new.community_id is distinct from v_post_community_id then
        raise exception 'Comment community_id does not match parent post';
    end if;
    return new;
end;
$$;

revoke execute on function public.enforce_community_comment_integrity() from public, anon, authenticated;

drop trigger if exists trg_enforce_community_comment_integrity on public.community_post_comments;
create trigger trg_enforce_community_comment_integrity
    before insert or update on public.community_post_comments
    for each row
    execute function public.enforce_community_comment_integrity();

alter table public.community_post_comments enable row level security;
revoke all on table public.community_post_comments from public, anon, authenticated;
grant select, insert, delete on table public.community_post_comments to authenticated;

drop policy if exists "Community comments readable by members" on public.community_post_comments;
create policy "Community comments readable by members"
    on public.community_post_comments for select
    to authenticated
    using (
        exists (
            select 1 from public.community_members cm
            where cm.community_id = community_post_comments.community_id
              and cm.user_id = (select auth.uid())
              and cm.status = 'joined'
        )
    );

drop policy if exists "Community members can create comments" on public.community_post_comments;
create policy "Community members can create comments"
    on public.community_post_comments for insert
    to authenticated
    with check (
        (select auth.uid()) = author_id
        and char_length(btrim(body)) between 1 and 500
        and exists (
            select 1 from public.community_members cm
            where cm.community_id = community_post_comments.community_id
              and cm.user_id = (select auth.uid())
              and cm.status = 'joined'
        )
        and exists (
            select 1 from public.community_posts cp
            where cp.id = community_post_comments.post_id
              and cp.community_id = community_post_comments.community_id
        )
    );

drop policy if exists "Authors or creators can delete community comments" on public.community_post_comments;
create policy "Authors or creators can delete community comments"
    on public.community_post_comments for delete
    to authenticated
    using (
        (select auth.uid()) = author_id
        or exists (
            select 1 from public.communities c
            where c.id = community_post_comments.community_id
              and c.created_by = (select auth.uid())
        )
    );

create or replace function public.get_community_members(p_community_id text)
returns table (
    user_id uuid,
    username text,
    first_name text,
    last_name text,
    occupation text,
    avatar_url text,
    status text,
    joined_at timestamptz,
    is_creator boolean
)
language sql
stable
security definer
set search_path = ''
as $$
    select
        cm.user_id,
        coalesce(p.username, '') as username,
        coalesce(p.first_name, '') as first_name,
        coalesce(p.last_name, '') as last_name,
        coalesce(p.occupation, '') as occupation,
        coalesce(p.avatar_url, '') as avatar_url,
        cm.status,
        cm.created_at as joined_at,
        (c.created_by is not null and c.created_by = cm.user_id) as is_creator
    from public.community_members cm
    join public.communities c on c.id = cm.community_id
    left join public.profiles p on p.id = cm.user_id
    where cm.community_id = btrim(coalesce(p_community_id, ''))
      and cm.status = 'joined'
      and exists (
          select 1 from public.community_members self_cm
          where self_cm.community_id = cm.community_id
            and self_cm.user_id = (select auth.uid())
            and self_cm.status = 'joined'
      )
    order by is_creator desc, cm.created_at asc, cm.user_id asc;
$$;

revoke execute on function public.get_community_members(text) from public, anon;
grant execute on function public.get_community_members(text) to authenticated;

-- 13i. Real Workshops Backend with Atomic Capacity, Waitlist & Credit Rules (#33, #66)
create table if not exists public.workshops (
    id text primary key,
    title text not null check (char_length(title) between 3 and 80),
    host_id uuid references auth.users(id) on delete set null,
    host_name text not null default '',
    community_id text references public.communities(id) on delete set null,
    date_time_label text not null default '',
    location text not null default '' check (char_length(location) <= 120),
    filled_seats int not null default 0 check (filled_seats >= 0),
    total_seats int not null default 20 check (total_seats between 1 and 500),
    waitlist_count int not null default 0 check (waitlist_count >= 0),
    credit_cost int not null default 1 check (credit_cost between 0 and 5),
    tone_index int not null default 0,
    created_at timestamptz not null default now()
);

alter table public.workshops
    add column if not exists waitlist_count int not null default 0;

-- Allow multi-credit workshop costs and matching refunds in credit_ledger (#33)
alter table public.credit_ledger drop constraint if exists credit_ledger_amount_sign_check;
alter table public.credit_ledger add constraint credit_ledger_amount_sign_check check (
    (entry_type = 'STARTER' and amount = 5)
    or (entry_type = 'WEEKLY_REFILL' and amount between 1 and 5)
    or (entry_type = 'CLASS_COMPLETED' and amount = 1)
    or (entry_type = 'WORKSHOP_JOINED' and amount <= -1)
    or (entry_type = 'WORKSHOP_REFUND' and amount >= 1)
);

-- Ensure workshops can never exceed total_seats or violate credit/location bounds (#33, #66)
update public.workshops
set filled_seats = least(greatest(0, filled_seats), total_seats)
where filled_seats < 0 or filled_seats > total_seats;

update public.workshops
set waitlist_count = greatest(0, waitlist_count)
where waitlist_count < 0;

update public.workshops
set credit_cost = least(greatest(0, credit_cost), 5)
where credit_cost < 0 or credit_cost > 5;

update public.workshops
set location = left(location, 120)
where char_length(location) > 120;

do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conname = 'workshops_filled_le_total_check'
          and conrelid = 'public.workshops'::regclass
    ) then
        alter table public.workshops
            add constraint workshops_filled_le_total_check
            check (filled_seats >= 0 and filled_seats <= total_seats);
    end if;
    if not exists (
        select 1 from pg_constraint
        where conname = 'workshops_waitlist_nonneg_check'
          and conrelid = 'public.workshops'::regclass
    ) then
        alter table public.workshops
            add constraint workshops_waitlist_nonneg_check
            check (waitlist_count >= 0);
    end if;
    if not exists (
        select 1 from pg_constraint
        where conname = 'workshops_credit_cost_range_check'
          and conrelid = 'public.workshops'::regclass
    ) then
        alter table public.workshops
            add constraint workshops_credit_cost_range_check
            check (credit_cost between 0 and 5);
    end if;
    if not exists (
        select 1 from pg_constraint
        where conname = 'workshops_location_length_check'
          and conrelid = 'public.workshops'::regclass
    ) then
        alter table public.workshops
            add constraint workshops_location_length_check
            check (char_length(location) <= 120);
    end if;
end $$;

create index if not exists idx_workshops_community_id on public.workshops (community_id) where community_id is not null;

-- Defined after public.workshops exists so clean-DB schema bootstrap validates the SQL body.
create or replace function public.get_community_preview(p_community_id text)
returns table (
    community_id text,
    member_count int,
    post_count int,
    comment_count int,
    workshop_count int,
    is_member boolean
)
language sql
stable
security definer
set search_path = ''
as $$
    select
        c.id as community_id,
        (
            select count(*)::int
            from public.community_members cm
            where cm.community_id = c.id
              and cm.status = 'joined'
        ) as member_count,
        (
            select count(*)::int
            from public.community_posts cp
            where cp.community_id = c.id
        ) as post_count,
        (
            select count(*)::int
            from public.community_post_comments cc
            where cc.community_id = c.id
        ) as comment_count,
        (
            select count(*)::int
            from public.workshops w
            where w.community_id = c.id
        ) as workshop_count,
        coalesce(
            (
                select exists (
                    select 1
                    from public.community_members cm
                    where cm.community_id = c.id
                      and cm.user_id = (select auth.uid())
                      and cm.status = 'joined'
                )
            ),
            false
        ) as is_member
    from public.communities c
    where c.id = btrim(coalesce(p_community_id, ''));
$$;

grant execute on function public.get_community_preview(text) to anon, authenticated;

alter table public.workshops enable row level security;
revoke update, delete, truncate on table public.workshops from public, anon, authenticated;
grant select on table public.workshops to anon, authenticated;
drop policy if exists "Workshops readable by everyone" on public.workshops;
create policy "Workshops readable by everyone"
    on public.workshops for select
    to anon, authenticated
    using (true);
drop policy if exists "Authenticated users create workshops" on public.workshops;
create policy "Authenticated users create workshops"
    on public.workshops for insert
    to authenticated
    with check (
        (select auth.uid()) = host_id
        and filled_seats = 0
        and waitlist_count = 0
        and credit_cost between 0 and 5
        and (
            community_id is null
            or exists (
                select 1 from public.community_members cm
                where cm.community_id = workshops.community_id
                  and cm.user_id = (select auth.uid())
                  and cm.status = 'joined'
            )
        )
    );

create or replace function public.link_workshop_to_community(
    p_workshop_id text,
    p_community_id text default null
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_ws public.workshops%rowtype;
    v_clean_comm text := nullif(btrim(coalesce(p_community_id, '')), '');
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    select * into v_ws
    from public.workshops
    where id = btrim(coalesce(p_workshop_id, ''))
    for update;
    if not found then
        raise exception 'Workshop not found';
    end if;
    if v_ws.host_id is distinct from v_uid then
        raise exception 'Only the workshop host can link it to a community';
    end if;
    if v_clean_comm is not null then
        if not exists (select 1 from public.communities c where c.id = v_clean_comm) then
            raise exception 'Community not found';
        end if;
        if not exists (
            select 1 from public.community_members cm
            where cm.community_id = v_clean_comm
              and cm.user_id = v_uid
              and cm.status = 'joined'
        ) then
            raise exception 'Join the community before linking a workshop';
        end if;
    end if;
    update public.workshops
       set community_id = v_clean_comm
     where id = v_ws.id;
    return true;
end;
$$;

revoke execute on function public.link_workshop_to_community(text, text) from public, anon;
grant execute on function public.link_workshop_to_community(text, text) to authenticated;

create table if not exists public.workshop_attendees (
    workshop_id text not null references public.workshops(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    status text not null default 'JOINED' check (status in ('JOINED', 'WAITLISTED', 'LEFT')),
    waitlisted_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    primary key (workshop_id, user_id)
);

alter table public.workshop_attendees
    add column if not exists waitlisted_at timestamptz;

create index if not exists idx_workshop_attendees_waitlist
    on public.workshop_attendees (workshop_id, waitlisted_at, created_at)
    where status = 'WAITLISTED';

alter table public.workshop_attendees enable row level security;
revoke all on table public.workshop_attendees from public, anon;
revoke insert, update, delete, truncate on table public.workshop_attendees from authenticated;
grant select on table public.workshop_attendees to authenticated;
drop policy if exists "Users read workshop attendance" on public.workshop_attendees;
create policy "Users read workshop attendance"
    on public.workshop_attendees for select
    to authenticated
    using (
        user_id = (select auth.uid())
        or exists (select 1 from public.workshops w where w.id = workshop_id and w.host_id = (select auth.uid()))
    );

-- Host-only RPC: list joined and waitlisted attendees in deterministic order (#66)
create or replace function public.get_workshop_attendees(p_workshop_id text)
returns table (
    user_id uuid,
    username text,
    first_name text,
    last_name text,
    occupation text,
    avatar_url text,
    status text,
    waitlist_position int,
    updated_at timestamptz
)
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_id text := btrim(coalesce(p_workshop_id, ''));
    v_host_id uuid;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_id = '' then
        raise exception 'Workshop ID is required';
    end if;

    select w.host_id
      into v_host_id
    from public.workshops w
    where w.id = v_clean_id;

    if not found then
        raise exception 'Workshop not found';
    end if;
    if v_host_id is distinct from v_uid then
        raise exception 'Only the workshop host can view attendees';
    end if;

    return query
    select
        wa.user_id,
        coalesce(p.username, '') as username,
        coalesce(p.first_name, '') as first_name,
        coalesce(p.last_name, '') as last_name,
        coalesce(p.occupation, '') as occupation,
        coalesce(p.avatar_url, '') as avatar_url,
        wa.status,
        case
            when wa.status = 'WAITLISTED' then
                row_number() over (
                    partition by wa.status
                    order by coalesce(wa.waitlisted_at, wa.updated_at, wa.created_at) asc,
                             wa.created_at asc,
                             wa.user_id asc
                )::int
            else null
        end as waitlist_position,
        wa.updated_at
    from public.workshop_attendees wa
    left join public.profiles p on p.id = wa.user_id
    where wa.workshop_id = v_clean_id
      and wa.status in ('JOINED', 'WAITLISTED')
    order by
        case when wa.status = 'JOINED' then 0 else 1 end asc,
        coalesce(wa.waitlisted_at, wa.updated_at, wa.created_at) asc,
        wa.created_at asc,
        wa.user_id asc;
end;
$$;

revoke execute on function public.get_workshop_attendees(text) from public, anon;
grant execute on function public.get_workshop_attendees(text) to authenticated;

-- Trusted RPC: join waitlist for a full workshop (#66)
create or replace function public.join_workshop_waitlist(p_workshop_id text)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_id text := btrim(coalesce(p_workshop_id, ''));
    v_ws public.workshops%rowtype;
    v_att public.workshop_attendees%rowtype;
    v_has_att boolean := false;
    v_waitlist_count int := 0;
    v_pos int := null;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_id = '' then
        raise exception 'Workshop ID is required';
    end if;

    select * into v_ws from public.workshops where id = v_clean_id for update;
    if not found then
        raise exception 'Workshop not found';
    end if;

    if v_ws.host_id is not null and v_ws.host_id = v_uid then
        raise exception 'Hosts cannot join the waitlist for their own workshop';
    end if;

    select * into v_att
    from public.workshop_attendees
    where workshop_id = v_clean_id and user_id = v_uid
    for update;
    v_has_att := found;

    if v_has_att and v_att.status = 'JOINED' then
        raise exception 'You have already joined this workshop';
    end if;

    if v_has_att and v_att.status = 'WAITLISTED' then
        select count(*)::int into v_waitlist_count
        from public.workshop_attendees
        where workshop_id = v_clean_id and status = 'WAITLISTED';

        select pos into v_pos
        from (
            select
                wa.user_id,
                row_number() over (
                    order by coalesce(wa.waitlisted_at, wa.updated_at, wa.created_at) asc,
                             wa.created_at asc,
                             wa.user_id asc
                )::int as pos
            from public.workshop_attendees wa
            where wa.workshop_id = v_clean_id and wa.status = 'WAITLISTED'
        ) ranked
        where ranked.user_id = v_uid;

        update public.workshops set waitlist_count = v_waitlist_count where id = v_clean_id;

        return jsonb_build_object(
            'applied', false,
            'duplicate', true,
            'waitlisted', true,
            'filled_seats', v_ws.filled_seats,
            'total_seats', v_ws.total_seats,
            'waitlist_count', v_waitlist_count,
            'waitlist_position', v_pos
        );
    end if;

    if v_ws.filled_seats < v_ws.total_seats then
        raise exception 'Workshop still has open seats. Join directly instead.';
    end if;

    insert into public.workshop_attendees (workshop_id, user_id, status, waitlisted_at, updated_at)
    values (v_clean_id, v_uid, 'WAITLISTED', now(), now())
    on conflict (workshop_id, user_id) do update
    set status = 'WAITLISTED',
        waitlisted_at = now(),
        updated_at = now();

    select count(*)::int into v_waitlist_count
    from public.workshop_attendees
    where workshop_id = v_clean_id and status = 'WAITLISTED';

    update public.workshops set waitlist_count = v_waitlist_count where id = v_clean_id;

    select pos into v_pos
    from (
        select
            wa.user_id,
            row_number() over (
                order by coalesce(wa.waitlisted_at, wa.updated_at, wa.created_at) asc,
                         wa.created_at asc,
                         wa.user_id asc
            )::int as pos
        from public.workshop_attendees wa
        where wa.workshop_id = v_clean_id and wa.status = 'WAITLISTED'
    ) ranked
    where ranked.user_id = v_uid;

    return jsonb_build_object(
        'applied', true,
        'duplicate', false,
        'waitlisted', true,
        'filled_seats', v_ws.filled_seats,
        'total_seats', v_ws.total_seats,
        'waitlist_count', v_waitlist_count,
        'waitlist_position', v_pos
    );
end;
$$;

revoke execute on function public.join_workshop_waitlist(text) from public, anon;
grant execute on function public.join_workshop_waitlist(text) to authenticated;

-- Trusted RPC: leave waitlist for a workshop (#66)
create or replace function public.leave_workshop_waitlist(p_workshop_id text)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_id text := btrim(coalesce(p_workshop_id, ''));
    v_ws public.workshops%rowtype;
    v_att public.workshop_attendees%rowtype;
    v_waitlist_count int := 0;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_id = '' then
        raise exception 'Workshop ID is required';
    end if;

    select * into v_ws from public.workshops where id = v_clean_id for update;
    if not found then
        raise exception 'Workshop not found';
    end if;

    select * into v_att
    from public.workshop_attendees
    where workshop_id = v_clean_id and user_id = v_uid
    for update;

    if not found or v_att.status <> 'WAITLISTED' then
        select count(*)::int into v_waitlist_count
        from public.workshop_attendees
        where workshop_id = v_clean_id and status = 'WAITLISTED';
        update public.workshops set waitlist_count = v_waitlist_count where id = v_clean_id;

        return jsonb_build_object(
            'applied', false,
            'duplicate', true,
            'waitlisted', false,
            'filled_seats', v_ws.filled_seats,
            'total_seats', v_ws.total_seats,
            'waitlist_count', v_waitlist_count,
            'waitlist_position', null
        );
    end if;

    update public.workshop_attendees
    set status = 'LEFT',
        waitlisted_at = null,
        updated_at = now()
    where workshop_id = v_clean_id and user_id = v_uid;

    select count(*)::int into v_waitlist_count
    from public.workshop_attendees
    where workshop_id = v_clean_id and status = 'WAITLISTED';

    update public.workshops set waitlist_count = v_waitlist_count where id = v_clean_id;

    return jsonb_build_object(
        'applied', true,
        'duplicate', false,
        'waitlisted', false,
        'filled_seats', v_ws.filled_seats,
        'total_seats', v_ws.total_seats,
        'waitlist_count', v_waitlist_count,
        'waitlist_position', null
    );
end;
$$;

revoke execute on function public.leave_workshop_waitlist(text) from public, anon;
grant execute on function public.leave_workshop_waitlist(text) to authenticated;

-- Seed default catalog workshops idempotently so seat enforcement applies out of the box
insert into public.workshops (id, title, host_name, date_time_label, location, filled_seats, total_seats, credit_cost, tone_index)
values
    ('ws_photography', 'Basics of Photography', 'by Karthik Hegde', 'Sat, 28 Nov · 11:00 am', 'In person · Tilakwadi', 12, 20, 1, 0),
    ('ws_english', 'Spoken English Circle', 'by Priya Desai', 'Sun, 29 Nov · 6:00 pm', 'Online', 8, 15, 1, 1),
    ('ws_cooking', 'Home Cooking: South Indian', 'by Lakshmi Rao', 'Wed, 2 Dec · 5:00 pm', 'In person · Shahapur', 5, 10, 1, 2)
on conflict (id) do nothing;

-- Strengthen join_workshop_credit to check workshop existence, host guard, seat capacity, and credit balance atomically (#33, #66)
create or replace function public.join_workshop_credit(
    p_workshop_id text,
    p_title text default 'Workshop',
    p_subtitle text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_id text := btrim(coalesce(p_workshop_id, ''));
    v_ws public.workshops%rowtype;
    v_reg public.workshop_registrations%rowtype;
    v_has_reg boolean := false;
    v_balance int;
    v_cost int := 1;
    v_title text;
    v_subtitle text;
    v_seq int;
    v_next_filled int := 0;
    v_waitlist_count int := 0;
    v_summary jsonb;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_id = '' then
        raise exception 'Workshop ID is required';
    end if;

    -- Consistent lock ordering across join & leave prevents deadlocks
    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_uid::text));
    perform public.ensure_starter_credits_internal(v_uid);

    select * into v_ws from public.workshops where id = v_clean_id for update;
    if not found then
        raise exception 'Workshop not found';
    end if;

    if v_ws.host_id is not null and v_ws.host_id = v_uid then
        raise exception 'Hosts cannot join their own workshop';
    end if;

    v_cost := greatest(0, coalesce(v_ws.credit_cost, 1));
    v_title := left(coalesce(nullif(btrim(v_ws.title), ''), nullif(btrim(p_title), ''), 'Workshop'), 140);
    v_subtitle := left(coalesce(nullif(btrim(p_subtitle), ''), nullif(btrim(v_ws.host_name || ' · ' || v_ws.date_time_label), '· '), ''), 200);

    select *
      into v_reg
    from public.workshop_registrations
    where workshop_id = v_clean_id
      and user_id = v_uid
    for update;
    v_has_reg := found;

    if v_has_reg and v_reg.status = 'JOINED' then
        select count(*)::int into v_waitlist_count
        from public.workshop_attendees
        where workshop_id = v_clean_id and status = 'WAITLISTED';

        v_summary := public.wallet_summary_json_internal(v_uid, false, true, 0, false);
        return v_summary || jsonb_build_object(
            'filled_seats', v_ws.filled_seats,
            'total_seats', v_ws.total_seats,
            'waitlisted', false,
            'waitlist_count', v_waitlist_count
        );
    end if;

    -- Block full workshop cleanly before any seat, ledger, or history change
    if v_ws.filled_seats >= v_ws.total_seats then
        raise exception 'Workshop is full. No seats are currently available.';
    end if;

    -- Check balance atomically against server-authoritative credit_cost before claiming a seat
    select greatest(0, coalesce(sum(amount), 0))::int
      into v_balance
    from public.credit_ledger
    where user_id = v_uid;

    if v_cost > 0 and v_balance < v_cost then
        raise exception 'Insufficient time credits';
    end if;

    if v_has_reg then
        v_seq := v_reg.join_count + 1;
        update public.workshop_registrations
        set status = 'JOINED', join_count = v_seq, updated_at = now()
        where workshop_id = v_clean_id and user_id = v_uid;
    else
        v_seq := 1;
        insert into public.workshop_registrations (workshop_id, user_id, status, join_count)
        values (v_clean_id, v_uid, 'JOINED', v_seq);
    end if;

    insert into public.workshop_attendees (workshop_id, user_id, status, waitlisted_at, updated_at)
    values (v_clean_id, v_uid, 'JOINED', null, now())
    on conflict (workshop_id, user_id) do update
    set status = 'JOINED', waitlisted_at = null, updated_at = now();

    select count(*)::int into v_waitlist_count
    from public.workshop_attendees
    where workshop_id = v_clean_id and status = 'WAITLISTED';

    v_next_filled := v_ws.filled_seats + 1;
    update public.workshops
    set filled_seats = v_next_filled,
        waitlist_count = v_waitlist_count
    where id = v_clean_id;

    if v_cost > 0 then
        insert into public.credit_ledger (
            id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
        )
        values (
            'ws_join_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_seq::text,
            v_uid,
            'WORKSHOP_JOINED',
            -v_cost,
            'workshop_join:' || v_clean_id || ':' || v_uid::text || ':' || v_seq::text,
            v_clean_id,
            v_title,
            v_subtitle,
            'Just now'
        )
        on conflict (user_id, idempotency_key) do nothing;

        insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
        values (
            'hist_ws_join_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_seq::text,
            v_uid,
            v_title,
            v_subtitle,
            'Just now',
            'Spent'
        )
        on conflict (id) do nothing;
    end if;

    v_summary := public.wallet_summary_json_internal(v_uid, true, false, -v_cost, false);
    return v_summary || jsonb_build_object(
        'filled_seats', v_next_filled,
        'total_seats', v_ws.total_seats,
        'waitlisted', false,
        'waitlist_count', v_waitlist_count
    );
end;
$$;

revoke execute on function public.join_workshop_credit(text, text, text) from public, anon;
grant execute on function public.join_workshop_credit(text, text, text) to authenticated;

-- Strengthen leave_workshop_credit to restore seat, refund exact credit paid, and notify waitlist (#33, #66)
create or replace function public.leave_workshop_credit(
    p_workshop_id text,
    p_title text default 'Workshop'
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_id text := btrim(coalesce(p_workshop_id, ''));
    v_ws public.workshops%rowtype;
    v_has_ws boolean := false;
    v_reg public.workshop_registrations%rowtype;
    v_refund int := 0;
    v_title text;
    v_next_filled int := null;
    v_total_seats int := null;
    v_waitlist_count int := 0;
    v_notified_count int := 0;
    v_waitlisted record;
    v_summary jsonb;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if v_clean_id = '' then
        raise exception 'Workshop ID is required';
    end if;

    -- Consistent lock ordering across join & leave prevents deadlocks
    perform pg_advisory_xact_lock(hashtext('credit_wallet:' || v_uid::text));
    perform public.ensure_starter_credits_internal(v_uid);

    select * into v_ws from public.workshops where id = v_clean_id for update;
    if found then
        v_has_ws := true;
        v_next_filled := v_ws.filled_seats;
        v_total_seats := v_ws.total_seats;
        v_title := left(coalesce(nullif(btrim(v_ws.title), ''), nullif(btrim(p_title), ''), 'Workshop'), 130);
    else
        v_title := left(coalesce(nullif(btrim(p_title), ''), 'Workshop'), 130);
    end if;

    select *
      into v_reg
    from public.workshop_registrations
    where workshop_id = v_clean_id
      and user_id = v_uid
    for update;

    if not found or v_reg.status <> 'JOINED' then
        v_summary := public.wallet_summary_json_internal(v_uid, false, true, 0, false);
        if v_has_ws then
            select count(*)::int into v_waitlist_count
            from public.workshop_attendees
            where workshop_id = v_clean_id and status = 'WAITLISTED';
            v_summary := v_summary || jsonb_build_object(
                'filled_seats', v_ws.filled_seats,
                'total_seats', v_ws.total_seats,
                'waitlist_count', v_waitlist_count,
                'waitlisted_notified', 0
            );
        end if;
        return v_summary;
    end if;

    -- Refund strictly the credits charged for this join cycle (0 for free workshops)
    select coalesce(abs(amount), 0)::int
      into v_refund
    from public.credit_ledger
    where user_id = v_uid
      and entry_type = 'WORKSHOP_JOINED'
      and idempotency_key = 'workshop_join:' || v_clean_id || ':' || v_uid::text || ':' || v_reg.join_count::text
    limit 1;
    v_refund := coalesce(v_refund, 0);

    update public.workshop_registrations
    set status = 'LEFT', updated_at = now()
    where workshop_id = v_clean_id and user_id = v_uid;

    if v_has_ws then
        v_next_filled := greatest(0, v_ws.filled_seats - 1);
        update public.workshops
        set filled_seats = v_next_filled
        where id = v_clean_id;
        insert into public.workshop_attendees (workshop_id, user_id, status, waitlisted_at, updated_at)
        values (v_clean_id, v_uid, 'LEFT', null, now())
        on conflict (workshop_id, user_id) do update
        set status = 'LEFT', waitlisted_at = null, updated_at = now();

        select count(*)::int into v_waitlist_count
        from public.workshop_attendees
        where workshop_id = v_clean_id and status = 'WAITLISTED';

        update public.workshops
        set waitlist_count = v_waitlist_count
        where id = v_clean_id;

        -- Notify waitlisted users in FIFO order when a seat opens up (#66)
        if v_next_filled < v_ws.total_seats and v_waitlist_count > 0 then
            for v_waitlisted in
                select wa.user_id
                from public.workshop_attendees wa
                where wa.workshop_id = v_clean_id
                  and wa.status = 'WAITLISTED'
                  and wa.user_id <> v_uid
                order by coalesce(wa.waitlisted_at, wa.updated_at, wa.created_at) asc,
                         wa.created_at asc,
                         wa.user_id asc
                limit 50
            loop
                perform public.create_notification_internal(
                    v_waitlisted.user_id,
                    'workshop',
                    'Seat opened: ' || v_ws.title,
                    'A seat just freed up in ' || v_ws.title || '. Open Workshops to claim your spot!',
                    v_ws.id
                );
                v_notified_count := v_notified_count + 1;
            end loop;
        end if;
    end if;

    if v_refund > 0 then
        insert into public.credit_ledger (
            id, user_id, entry_type, amount, idempotency_key, reference_id, title, subtitle, date_label
        )
        values (
            'ws_refund_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_reg.join_count::text,
            v_uid,
            'WORKSHOP_REFUND',
            v_refund,
            'workshop_refund:' || v_clean_id || ':' || v_uid::text || ':' || v_reg.join_count::text,
            v_clean_id,
            'Refund: ' || v_title,
            'Workshop registration cancelled',
            'Just now'
        )
        on conflict (user_id, idempotency_key) do nothing;

        insert into public.history_logs (id, user_id, title, subtitle, date_label, status_label)
        values (
            'hist_ws_refund_' || v_clean_id || '_' || left(v_uid::text, 8) || '_' || v_reg.join_count::text,
            v_uid,
            'Refund: ' || v_title,
            'Workshop registration cancelled',
            'Just now',
            'Refunded'
        )
        on conflict (id) do nothing;
    end if;

    v_summary := public.wallet_summary_json_internal(v_uid, true, false, v_refund, false);
    if v_has_ws then
        v_summary := v_summary || jsonb_build_object(
            'filled_seats', v_next_filled,
            'total_seats', v_total_seats,
            'waitlist_count', v_waitlist_count,
            'waitlisted_notified', v_notified_count
        );
    end if;
    return v_summary;
end;
$$;

revoke execute on function public.leave_workshop_credit(text, text) from public, anon;
grant execute on function public.leave_workshop_credit(text, text) to authenticated;

-- 13j. Articles & Course Progress (#67)
create table if not exists public.articles (
    id text primary key,
    title text not null,
    excerpt text not null,
    full_body text not null,
    author_name text,
    cover_key text not null default 'article_books',
    is_featured boolean not null default false,
    is_published boolean not null default true,
    updated_at timestamptz not null default now()
);

alter table public.articles add column if not exists cover_key text not null default 'article_books';
alter table public.articles add column if not exists is_published boolean not null default true;
alter table public.articles add column if not exists updated_at timestamptz not null default now();

alter table public.articles enable row level security;
drop policy if exists "Articles readable by everyone" on public.articles;
drop policy if exists "Articles readable by anon" on public.articles;
drop policy if exists "Articles readable by authenticated" on public.articles;
drop policy if exists "Admins insert articles" on public.articles;
drop policy if exists "Admins update articles" on public.articles;
drop policy if exists "Admins delete articles" on public.articles;

create policy "Articles readable by anon"
    on public.articles for select
    to anon
    using (is_published = true);

create policy "Articles readable by authenticated"
    on public.articles for select
    to authenticated
    using (is_published = true or public.is_current_user_admin());

create policy "Admins insert articles"
    on public.articles for insert
    to authenticated
    with check (public.is_current_user_admin());

create policy "Admins update articles"
    on public.articles for update
    to authenticated
    using (public.is_current_user_admin())
    with check (public.is_current_user_admin());

create policy "Admins delete articles"
    on public.articles for delete
    to authenticated
    using (public.is_current_user_admin());

grant select on table public.articles to anon, authenticated;
grant insert, update, delete on table public.articles to authenticated;

insert into public.articles (id, title, excerpt, full_body, author_name, cover_key, is_featured, is_published)
values
(
    'skill_swap_guide',
    'How to Run a Great First Skill Swap',
    'Set clear goals, trade real feedback, and keep weekly sessions balanced with time credits.',
    'SkillCircle is built around hands-on peer exchange. Before your first session, write down one concrete outcome you want to learn and one mini-project you can review together.\n\nKeep the first 10 minutes for alignment, spend 35 minutes practicing live, and reserve the final 10 minutes to agree on a small follow-up exercise. After both sides confirm completion, your rating and review help the whole circle find dependable partners.',
    'SkillCircle Editorial',
    'article_books',
    true,
    true
),
(
    'internships_platform',
    'Internships & Portfolio Readiness',
    'Pair academic or internship applications with peer portfolio reviews and mock interviews on SkillCircle.',
    'Undergraduate, postgraduate, and early-career learners can turn strong peer feedback into standout applications. Swap portfolio critiques, resume reviews, and mock interviews with mentors who already work in your target field.\n\nBookmark learning guides in Explore to track your lesson progress while you schedule practical 1-on-1 swaps.',
    'SkillCircle Editorial',
    'article_internships',
    false,
    true
)
on conflict (id) do nothing;

create or replace function public.enforce_content_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.id := btrim(coalesce(new.id, ''));
    if char_length(new.id) < 2 then
        raise exception 'Content id must be at least 2 characters';
    end if;
    new.title := btrim(coalesce(new.title, ''));
    if char_length(new.title) < 2 then
        raise exception 'Title must be at least 2 characters';
    end if;
    new.updated_at := now();
    return new;
end;
$$;

revoke execute on function public.enforce_content_updated_at() from public, anon, authenticated;

drop trigger if exists trg_courses_updated_at on public.courses;
create trigger trg_courses_updated_at
    before insert or update on public.courses
    for each row execute procedure public.enforce_content_updated_at();

drop trigger if exists trg_articles_updated_at on public.articles;
create trigger trg_articles_updated_at
    before insert or update on public.articles
    for each row execute procedure public.enforce_content_updated_at();

create table if not exists public.course_progress (
    user_id uuid not null references auth.users(id) on delete cascade,
    course_id text not null references public.courses(id) on delete cascade,
    enrolled boolean not null default true,
    enrolled_at timestamptz not null default now(),
    completed_lessons int[] not null default '{}',
    updated_at timestamptz not null default now(),
    primary key (user_id, course_id)
);

alter table public.course_progress add column if not exists enrolled boolean not null default true;
alter table public.course_progress add column if not exists enrolled_at timestamptz not null default now();

create or replace function public.enforce_course_progress_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.completed_lessons := coalesce(
        (
            select array_agg(distinct idx order by idx)
            from unnest(coalesce(new.completed_lessons, '{}'::int[])) as t(idx)
            where idx >= 0
        ),
        '{}'::int[]
    );
    if tg_op = 'INSERT' then
        new.enrolled_at := coalesce(new.enrolled_at, now());
    elsif new.enrolled = true and coalesce(old.enrolled, false) = false then
        new.enrolled_at := now();
    else
        new.enrolled_at := coalesce(old.enrolled_at, new.enrolled_at, now());
    end if;
    new.updated_at := now();
    return new;
end;
$$;

revoke execute on function public.enforce_course_progress_invariants() from public, anon, authenticated;

drop trigger if exists trg_course_progress_invariants on public.course_progress;
create trigger trg_course_progress_invariants
    before insert or update on public.course_progress
    for each row execute procedure public.enforce_course_progress_invariants();

alter table public.course_progress enable row level security;
drop policy if exists "Users manage own course progress" on public.course_progress;
create policy "Users manage own course progress"
    on public.course_progress for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

revoke all on table public.course_progress from public, anon;
grant select, insert, update, delete on table public.course_progress to authenticated;

create or replace function public.get_course_enrollment_counts()
returns table (
    course_id text,
    enrolled_count bigint
)
language sql
stable
security definer
set search_path = ''
as $$
    select cp.course_id, count(*)::bigint as enrolled_count
    from public.course_progress cp
    join public.courses c on c.id = cp.course_id
    where cp.enrolled = true
      and c.is_published = true
    group by cp.course_id;
$$;

revoke execute on function public.get_course_enrollment_counts() from public;
grant execute on function public.get_course_enrollment_counts() to anon, authenticated;

-- 13k. Stale device token cleanup (#47, #71)
create or replace function public.cleanup_stale_device_tokens(p_days int default 60)
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_count int := 0;
begin
    delete from public.device_tokens
    where updated_at < now() - make_interval(days => greatest(p_days, 7));
    get diagnostics v_count = row_count;
    return v_count;
end;
$$;

revoke execute on function public.cleanup_stale_device_tokens(int) from public, anon, authenticated;

-- 13l. In-app Account Deletion RPC (#55, #69)
-- Deletes user profile and all user-owned rows from the public schema.
-- Invoked by supabase/functions/delete-account/index.ts, which also removes
-- uploaded objects from the avatars storage bucket and deletes the auth.users row.
create or replace function public.delete_my_account_data()
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    delete from public.device_tokens where user_id = v_uid;
    delete from public.notifications where recipient_id = v_uid;
    delete from public.blocks where blocker_id = v_uid or blocked_user_id = v_uid;
    delete from public.user_availability where user_id = v_uid;
    delete from public.user_skills where user_id = v_uid;
    delete from public.course_progress where user_id = v_uid;
    delete from public.community_post_comments where author_id = v_uid;
    delete from public.community_posts where author_id = v_uid;
    delete from public.community_members where user_id = v_uid;
    delete from public.bookmarks where user_id = v_uid;
    delete from public.history_logs where user_id = v_uid;
    delete from public.credit_ledger where user_id = v_uid;
    delete from public.credit_refills where user_id = v_uid;
    delete from public.class_completions where user_id = v_uid;
    delete from public.workshop_registrations where user_id = v_uid;
    update public.workshops w
       set filled_seats = greatest(0, w.filled_seats - 1)
     where exists (
         select 1 from public.workshop_attendees wa
         where wa.workshop_id = w.id and wa.user_id = v_uid and wa.status = 'JOINED'
     );
    delete from public.workshop_attendees where user_id = v_uid;
    update public.workshops w
       set waitlist_count = (
           select count(*)::int from public.workshop_attendees wa
           where wa.workshop_id = w.id and wa.status = 'WAITLISTED'
       )
     where w.waitlist_count > 0;
    delete from public.reviews where reviewer_id = v_uid or reviewee_id = v_uid;
    delete from public.reports where reporter_id = v_uid;
    update public.reports set reported_user_id = null where reported_user_id = v_uid;
    update public.reports set resolved_by = null where resolved_by = v_uid;
    delete from public.chat_messages where user_id = v_uid;
    delete from public.scheduled_classes where user_id = v_uid or partner_id = v_uid;
    delete from public.swap_requests where user_id = v_uid or sender_id = v_uid or recipient_id = v_uid;
    delete from public.chat_threads where user_id = v_uid or peer_id = v_uid;
    update public.communities set created_by = null where created_by = v_uid;
    update public.workshops set host_id = null where host_id = v_uid;
    delete from public.user_roles where user_id = v_uid;
    delete from public.profiles where id = v_uid;
    return true;
end;
$$;

revoke execute on function public.delete_my_account_data() from public, anon;
grant execute on function public.delete_my_account_data() to authenticated;

-- 13m. Availability time ranges, occupied slot RPC, and double-booking guards (#57)
alter table public.user_availability enable row level security;
revoke all on table public.user_availability from public, anon;
grant select, insert, update, delete on table public.user_availability to authenticated;

drop policy if exists "Availability readable by authenticated users" on public.user_availability;
create policy "Availability readable by authenticated users"
    on public.user_availability for select
    to authenticated
    using (true);

drop policy if exists "Users manage own availability" on public.user_availability;
create policy "Users manage own availability"
    on public.user_availability for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- Mirror Kotlin parseStartTimeMinutes for conflict detection on scheduled_classes.
create or replace function public.parse_timing_start_minutes(raw_timing text)
returns int
language plpgsql
immutable
set search_path = ''
as $$
declare
    v_trimmed text := btrim(coalesce(raw_timing, ''));
    v_start text;
    v_end text := '';
    v_lower_start text;
    v_lower_end text;
    v_has_am boolean;
    v_has_pm boolean;
    v_is_24h boolean;
    v_numeric text;
    v_hour_str text;
    v_min_str text;
    v_hour int;
    v_min int := 0;
    v_use_am boolean;
    v_hour24 int;
begin
    if v_trimmed = '' then
        return null;
    end if;
    if position('-' in v_trimmed) > 0 then
        v_start := btrim(split_part(v_trimmed, '-', 1));
        v_end := btrim(substr(v_trimmed, position('-' in v_trimmed) + 1));
    else
        v_start := v_trimmed;
    end if;
    v_lower_start := lower(v_start);
    v_lower_end := lower(v_end);
    v_has_am := position('am' in v_lower_start) > 0;
    v_has_pm := position('pm' in v_lower_start) > 0;
    v_is_24h := not v_has_am and not v_has_pm
        and position('am' in v_lower_end) = 0
        and position('pm' in v_lower_end) = 0;
    v_numeric := btrim(replace(replace(v_lower_start, 'am', ''), 'pm', ''));
    if position(':' in v_numeric) > 0 then
        v_hour_str := btrim(split_part(v_numeric, ':', 1));
        v_min_str := left(btrim(split_part(v_numeric, ':', 2)), 2);
        if v_min_str ~ '^[0-9]{1,2}$' then
            v_min := least(greatest(v_min_str::int, 0), 59);
        end if;
    else
        v_hour_str := v_numeric;
    end if;
    if v_hour_str !~ '^[0-9]{1,2}$' then
        return null;
    end if;
    v_hour := v_hour_str::int;
    if v_is_24h and v_hour between 0 and 23 then
        return v_hour * 60 + v_min;
    end if;
    v_use_am := v_has_am or (not v_has_pm and position('am' in v_lower_end) > 0 and v_hour < 12);
    if v_use_am then
        v_hour24 := case when v_hour = 12 then 0 else least(greatest(v_hour, 0), 11) end;
    elsif v_hour = 12 then
        v_hour24 := 12;
    elsif v_hour between 1 and 11 then
        v_hour24 := v_hour + 12;
    else
        v_hour24 := least(greatest(v_hour, 0), 23);
    end if;
    return v_hour24 * 60 + v_min;
end;
$$;

revoke execute on function public.parse_timing_start_minutes(text) from public, anon, authenticated;

create index if not exists idx_swap_requests_active_start_at
    on public.swap_requests (proposed_start_at)
    where proposed_start_at is not null and status in ('PENDING', 'SEEN', 'ACCEPTED', 'COUNTER_PROPOSED');

create index if not exists idx_swap_requests_active_counter_start_at
    on public.swap_requests (counter_proposed_start_at)
    where counter_proposed_start_at is not null and status = 'COUNTER_PROPOSED';

-- Prevent double booking the same 1-hour slot on swap_requests (sender, recipient, or mentor target).
-- Uses SECURITY DEFINER so RLS cannot hide another participant's active booking.
create or replace function public.prevent_swap_slot_double_booking()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_sender uuid := coalesce(new.sender_id, new.user_id);
    v_recipient uuid := new.recipient_id;
    v_target_start timestamptz;
    v_conflict_exists boolean := false;
begin
    if new.status not in ('PENDING', 'SEEN', 'ACCEPTED', 'COUNTER_PROPOSED') then
        return new;
    end if;
    v_target_start := case
        when new.status = 'COUNTER_PROPOSED' and new.counter_proposed_start_at is not null
            then new.counter_proposed_start_at
        else new.proposed_start_at
    end;
    if v_target_start is null then
        return new;
    end if;

    select exists (
        select 1
        from public.swap_requests sr
        where sr.id is distinct from new.id
          and sr.status in ('PENDING', 'SEEN', 'ACCEPTED', 'COUNTER_PROPOSED')
          and (
              case
                  when sr.status = 'COUNTER_PROPOSED' and sr.counter_proposed_start_at is not null
                      then sr.counter_proposed_start_at
                  else sr.proposed_start_at
              end
          ) is not null
          and abs(extract(epoch from (
              (case
                  when sr.status = 'COUNTER_PROPOSED' and sr.counter_proposed_start_at is not null
                      then sr.counter_proposed_start_at
                  else sr.proposed_start_at
              end) - v_target_start
          ))) < 3600
          and (
              sr.user_id = v_sender
              or sr.sender_id = v_sender
              or sr.recipient_id = v_sender
              or (
                  v_recipient is not null
                  and (
                      sr.user_id = v_recipient
                      or sr.sender_id = v_recipient
                      or sr.recipient_id = v_recipient
                  )
              )
              or (
                  v_recipient is null
                  and btrim(coalesce(new.mentor_id, '')) <> ''
                  and lower(btrim(sr.mentor_id)) = lower(btrim(new.mentor_id))
              )
          )
    ) into v_conflict_exists;

    if v_conflict_exists then
        raise exception 'That time slot is already booked. Please choose a different time.';
    end if;
    return new;
end;
$$;

revoke execute on function public.prevent_swap_slot_double_booking() from public, anon, authenticated;

drop trigger if exists trg_swap_requests_no_double_booking on public.swap_requests;
create trigger trg_swap_requests_no_double_booking
    before insert or update of proposed_start_at, counter_proposed_start_at, status
    on public.swap_requests
    for each row execute procedure public.prevent_swap_slot_double_booking();

-- Prevent double booking the same 1-hour slot on scheduled_classes for either participant.
-- Uses SECURITY DEFINER so RLS cannot hide a participant's other bookings.
create or replace function public.prevent_class_slot_double_booking()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_target_minutes int;
    v_conflict_exists boolean := false;
begin
    if new.status not in ('scheduled', 'rescheduled') then
        return new;
    end if;
    if tg_op = 'UPDATE'
       and new.class_date is not distinct from old.class_date
       and new.timing_label is not distinct from old.timing_label
       and old.status in ('scheduled', 'rescheduled') then
        return new;
    end if;
    if new.class_date is null then
        return new;
    end if;
    v_target_minutes := public.parse_timing_start_minutes(new.timing_label);
    if v_target_minutes is null then
        return new;
    end if;

    select exists (
        select 1
        from public.scheduled_classes sc
        where sc.id is distinct from new.id
          and sc.status in ('scheduled', 'rescheduled')
          and sc.class_date = new.class_date
          and not (
              new.source_invite_message_id is not null
              and sc.source_invite_message_id = new.source_invite_message_id
          )
          and public.parse_timing_start_minutes(sc.timing_label) is not null
          and abs(public.parse_timing_start_minutes(sc.timing_label) - v_target_minutes) < 60
          and (
              sc.user_id = new.user_id
              or sc.partner_id = new.user_id
              or (
                  new.partner_id is not null
                  and (sc.user_id = new.partner_id or sc.partner_id = new.partner_id)
              )
          )
    ) into v_conflict_exists;

    if v_conflict_exists then
        raise exception 'That time slot is already booked. Please choose a different time.';
    end if;
    return new;
end;
$$;

revoke execute on function public.prevent_class_slot_double_booking() from public, anon, authenticated;

drop trigger if exists trg_scheduled_classes_no_double_booking on public.scheduled_classes;
create trigger trg_scheduled_classes_no_double_booking
    before insert or update of class_date, timing_label, status
    on public.scheduled_classes
    for each row execute procedure public.prevent_class_slot_double_booking();

-- Privacy-safe RPC exposing only occupied slot times (no partner names, skills, or messages).
create or replace function public.get_booked_slots(
    p_user_id uuid,
    p_from timestamptz default now(),
    p_to timestamptz default (now() + interval '21 days')
)
returns table (
    slot_start_at timestamptz,
    slot_date date,
    start_minute int
)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
    if (select auth.uid()) is null then
        raise exception 'Authentication required';
    end if;
    if p_user_id is null then
        return;
    end if;

    return query
    select distinct
        case
            when sr.status = 'COUNTER_PROPOSED' and sr.counter_proposed_start_at is not null
                then sr.counter_proposed_start_at
            else sr.proposed_start_at
        end as slot_start_at,
        null::date as slot_date,
        null::int as start_minute
    from public.swap_requests sr
    where sr.status in ('PENDING', 'SEEN', 'ACCEPTED', 'COUNTER_PROPOSED')
      and (sr.user_id = p_user_id or sr.sender_id = p_user_id or sr.recipient_id = p_user_id)
      and (
          case
              when sr.status = 'COUNTER_PROPOSED' and sr.counter_proposed_start_at is not null
                  then sr.counter_proposed_start_at
              else sr.proposed_start_at
          end
      ) is not null
      and (
          case
              when sr.status = 'COUNTER_PROPOSED' and sr.counter_proposed_start_at is not null
                  then sr.counter_proposed_start_at
              else sr.proposed_start_at
          end
      ) between coalesce(p_from, now()) and coalesce(p_to, now() + interval '21 days')

    union all

    select distinct
        null::timestamptz as slot_start_at,
        sc.class_date as slot_date,
        public.parse_timing_start_minutes(sc.timing_label) as start_minute
    from public.scheduled_classes sc
    where sc.status in ('scheduled', 'rescheduled')
      and (sc.user_id = p_user_id or sc.partner_id = p_user_id)
      and sc.class_date is not null
      and sc.class_date between (coalesce(p_from, now()) at time zone 'UTC')::date - 1
                            and (coalesce(p_to, now() + interval '21 days') at time zone 'UTC')::date + 1
      and public.parse_timing_start_minutes(sc.timing_label) is not null;
end;
$$;

revoke execute on function public.get_booked_slots(uuid, timestamptz, timestamptz) from public, anon;
grant execute on function public.get_booked_slots(uuid, timestamptz, timestamptz) to authenticated;

-- Realtime for notifications
alter table public.notifications replica identity full;
do $$
begin
    alter publication supabase_realtime add table public.notifications;
exception when duplicate_object then null;
end $$;

-- 13n. Hardened Reports, Blocks RLS, Blocked-User Search Exclusion & Blocked-List RPC (#61)
alter table public.reports enable row level security;
revoke all on table public.reports from public, anon;
revoke delete, truncate on table public.reports from authenticated;
grant select, insert, update on table public.reports to authenticated;

drop policy if exists "Users insert own reports" on public.reports;
create policy "Users insert own reports"
    on public.reports for insert
    to authenticated
    with check (
        (select auth.uid()) = reporter_id
        and (reported_user_id is null or reported_user_id <> reporter_id)
        and status = 'open'
        and resolution_note = ''
        and resolved_by is null
        and resolved_at is null
    );

drop policy if exists "Reporters and admins read reports" on public.reports;
create policy "Reporters and admins read reports"
    on public.reports for select
    to authenticated
    using ((select auth.uid()) = reporter_id or public.is_current_user_admin());

drop policy if exists "Admins update reports" on public.reports;
create policy "Admins update reports"
    on public.reports for update
    to authenticated
    using (public.is_current_user_admin())
    with check (public.is_current_user_admin());

create or replace function public.enforce_report_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if tg_op = 'INSERT' then
        new.reason := btrim(coalesce(new.reason, ''));
        new.details := btrim(coalesce(new.details, ''));
        new.reported_name := btrim(coalesce(new.reported_name, ''));
        if char_length(new.reason) < 3 then
            raise exception 'Report reason must be at least 3 characters';
        end if;
        if new.reported_user_id is not null and new.reported_user_id = new.reporter_id then
            raise exception 'Cannot report yourself';
        end if;
        if new.status <> 'open' or new.resolved_by is not null or new.resolved_at is not null then
            raise exception 'New reports must start as open with no resolution metadata';
        end if;
        new.resolution_note := '';
        return new;
    end if;

    if current_user in ('anon', 'authenticated') then
        if new.reporter_id is distinct from old.reporter_id
           or new.reported_user_id is distinct from old.reported_user_id
           or new.reported_name is distinct from old.reported_name
           or new.reason is distinct from old.reason
           or new.details is distinct from old.details
           or new.created_at is distinct from old.created_at then
            raise exception 'Report details are immutable';
        end if;
        if not public.is_current_user_admin() then
            raise exception 'Only admins can update reports';
        end if;
    end if;

    new.resolution_note := btrim(coalesce(new.resolution_note, ''));
    if new.status in ('reviewed', 'dismissed') then
        if old.status = 'open' or new.resolved_at is null then
            new.resolved_at := now();
        end if;
        if current_user = 'authenticated' and (old.status = 'open' or new.resolved_by is null) then
            new.resolved_by := (select auth.uid());
        end if;
    elsif new.status = 'open' then
        new.resolved_by := null;
        new.resolved_at := null;
    end if;
    return new;
end;
$$;

revoke execute on function public.enforce_report_invariants() from public, anon, authenticated;

drop trigger if exists trg_reports_invariants on public.reports;
create trigger trg_reports_invariants
    before insert or update on public.reports
    for each row execute procedure public.enforce_report_invariants();

alter table public.blocks enable row level security;
revoke all on table public.blocks from public, anon;
revoke update, truncate on table public.blocks from authenticated;
grant select, insert, delete on table public.blocks to authenticated;

create index if not exists idx_blocks_blocked_user_id on public.blocks (blocked_user_id);

drop policy if exists "Users manage own blocks" on public.blocks;
drop policy if exists "Users read own blocks" on public.blocks;
create policy "Users read own blocks"
    on public.blocks for select
    to authenticated
    using ((select auth.uid()) = blocker_id);

drop policy if exists "Users insert own blocks" on public.blocks;
create policy "Users insert own blocks"
    on public.blocks for insert
    to authenticated
    with check ((select auth.uid()) = blocker_id and blocker_id <> blocked_user_id);

drop policy if exists "Users delete own blocks" on public.blocks;
create policy "Users delete own blocks"
    on public.blocks for delete
    to authenticated
    using ((select auth.uid()) = blocker_id);

-- Privacy-safe RPC returning only users blocked by the caller (for the block list UI).
create or replace function public.get_my_blocked_users()
returns table (
    blocked_user_id uuid,
    username text,
    first_name text,
    last_name text,
    created_at timestamptz
)
language sql
stable
security definer
set search_path = ''
as $$
    select
        b.blocked_user_id,
        coalesce(p.username, '') as username,
        coalesce(p.first_name, '') as first_name,
        coalesce(p.last_name, '') as last_name,
        b.created_at
    from public.blocks b
    left join public.profiles p on p.id = b.blocked_user_id
    where b.blocker_id = (select auth.uid())
    order by b.created_at desc, b.blocked_user_id asc;
$$;

revoke execute on function public.get_my_blocked_users() from public, anon;
grant execute on function public.get_my_blocked_users() to authenticated;

-- 13k. Skill Taxonomy Helpers, Legacy Text Migration & Structured Search (#63)
create or replace function public.slugify_skill_id(raw_name text)
returns text
language sql
immutable
set search_path = ''
as $$
    select coalesce(
        nullif(
            left(
                trim(both '_' from regexp_replace(lower(btrim(coalesce(raw_name, ''))), '[^a-z0-9]+', '_', 'g')),
                48
            ),
            ''
        ),
        'skill_' || substr(md5(coalesce(raw_name, '')), 1, 10)
    );
$$;

revoke execute on function public.slugify_skill_id(text) from public, anon, authenticated;

create or replace function public.resolve_skill_id_alias(raw_name text)
returns text
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
    v_clean text := lower(btrim(coalesce(raw_name, '')));
    v_id text;
    v_alias text;
begin
    if v_clean = '' then
        return null;
    end if;

    -- 1. Exact case-insensitive match on canonical skill name
    select s.id into v_id
    from public.skills s
    where lower(btrim(s.name)) = v_clean
    limit 1;
    if v_id is not null then
        return v_id;
    end if;

    -- 2. Exact match on canonical skill id
    select s.id into v_id
    from public.skills s
    where lower(s.id) = v_clean
    limit 1;
    if v_id is not null then
        return v_id;
    end if;

    -- 3. Common spelling/shorthand variants
    v_alias := case v_clean
        when 'py' then 'python'
        when 'python' then 'python'
        when 'python programming' then 'python'
        when 'ui/ux' then 'ui_ux'
        when 'ui ux' then 'ui_ux'
        when 'ux' then 'ui_ux'
        when 'ux design' then 'ui_ux'
        when 'ui design' then 'ui_ux'
        when 'web dev' then 'web_dev'
        when 'web' then 'web_dev'
        when 'cooking' then 'cooking'
        when 'culinary' then 'cooking'
        when 'english' then 'english'
        when 'yoga' then 'yoga'
        when 'finance' then 'finance'
        when 'singing' then 'vocals'
        when 'vocal' then 'vocals'
        when 'hip hop' then 'hip_hop_dance'
        when 'contemporary' then 'contemporary_dance'
        when 'strength' then 'strength_training'
        when 'writing' then 'writing'
        when 'south indian' then 'south_indian_cooking'
        when 'audio' then 'audio_production'
        when 'video' then 'video_editing'
        when 'speaking' then 'public_speaking'
        else null
    end;

    if v_alias is not null then
        select s.id into v_id
        from public.skills s
        where s.id = v_alias
        limit 1;
        if v_id is not null then
            return v_id;
        end if;
    end if;

    return null;
end;
$$;

revoke execute on function public.resolve_skill_id_alias(text) from public, anon, authenticated;

create or replace function public.suggest_skill(
    p_name text,
    p_category text default 'Other'
)
returns table (
    id text,
    name text,
    category text,
    is_custom boolean,
    status text
)
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_clean_name text := btrim(coalesce(p_name, ''));
    v_norm_cat text;
    v_existing_id text;
    v_candidate_id text;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if char_length(v_clean_name) < 1 or char_length(v_clean_name) > 60 then
        raise exception 'Skill name must be between 1 and 60 characters';
    end if;

    v_norm_cat := case lower(btrim(coalesce(p_category, '')))
        when 'music' then 'Music'
        when 'coding' then 'Coding'
        when 'design' then 'Design'
        when 'languages' then 'Languages'
        when 'cooking' then 'Cooking'
        when 'fitness' then 'Fitness'
        when 'dance' then 'Dance'
        when 'creative' then 'Creative'
        when 'communication' then 'Communication'
        when 'finance' then 'Finance'
        else 'Other'
    end;

    select s.id into v_existing_id
    from public.skills s
    where lower(btrim(s.name)) = lower(v_clean_name)
    limit 1;

    if v_existing_id is not null then
        return query
            select s.id, s.name, s.category, s.is_custom, s.status
            from public.skills s
            where s.id = v_existing_id;
        return;
    end if;

    v_candidate_id := 'custom_' || public.slugify_skill_id(v_clean_name);
    if exists (
        select 1 from public.skills s
        where s.id = v_candidate_id
          and lower(btrim(s.name)) <> lower(v_clean_name)
    ) then
        v_candidate_id := left(v_candidate_id, 46) || '_' || substr(md5(lower(v_clean_name)), 1, 8);
    end if;

    insert into public.skills (id, name, category, is_custom, suggested_by, status)
    values (v_candidate_id, v_clean_name, v_norm_cat, true, v_uid, 'pending')
    on conflict do nothing;

    return query
        select s.id, s.name, s.category, s.is_custom, s.status
        from public.skills s
        where lower(btrim(s.name)) = lower(v_clean_name)
        limit 1;
end;
$$;

revoke execute on function public.suggest_skill(text, text) from public, anon;
grant execute on function public.suggest_skill(text, text) to authenticated;

create or replace function public.migrate_profile_skills_to_user_skills()
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_prof record;
    v_chunk text;
    v_level_match text;
    v_name text;
    v_level text;
    v_skill_id text;
    v_candidate_id text;
    v_inserted int := 0;
    v_row_count int;
begin
    for v_prof in
        select id, skill_owned, achievements
        from public.profiles
        where btrim(coalesce(skill_owned, '')) <> ''
           or btrim(coalesce(achievements, '')) <> ''
    loop
        -- Migrate teach skills from profiles.skill_owned
        if btrim(coalesce(v_prof.skill_owned, '')) <> '' then
            for v_chunk in
                select btrim(tok)
                from regexp_split_to_table(v_prof.skill_owned, ',') as tok
                where btrim(tok) <> ''
            loop
                v_level_match := (regexp_match(v_chunk, '\(\s*(beginner|intermediate|advanced)\s*\)\s*$', 'i'))[1];
                v_level := case when v_level_match is not null then initcap(lower(v_level_match)) else 'Intermediate' end;
                v_name := left(btrim(regexp_replace(v_chunk, '\(\s*(beginner|intermediate|advanced)\s*\)\s*$', '', 'i')), 60);
                if v_name = '' then
                    continue;
                end if;

                v_skill_id := public.resolve_skill_id_alias(v_name);
                if v_skill_id is null then
                    v_candidate_id := 'custom_' || public.slugify_skill_id(v_name);
                    if exists (
                        select 1 from public.skills s
                        where s.id = v_candidate_id
                          and lower(btrim(s.name)) <> lower(v_name)
                    ) then
                        v_candidate_id := left(v_candidate_id, 46) || '_' || substr(md5(lower(v_name)), 1, 8);
                    end if;
                    insert into public.skills (id, name, category, is_custom, suggested_by, status)
                    values (v_candidate_id, v_name, 'Other', true, v_prof.id, 'pending')
                    on conflict do nothing;
                    select s.id into v_skill_id
                    from public.skills s
                    where lower(btrim(s.name)) = lower(v_name)
                    limit 1;
                end if;

                if v_skill_id is not null then
                    insert into public.user_skills (user_id, skill_id, kind, level)
                    values (v_prof.id, v_skill_id, 'teach', v_level)
                    on conflict (user_id, skill_id, kind) do nothing;
                    get diagnostics v_row_count = row_count;
                    v_inserted := v_inserted + v_row_count;
                end if;
            end loop;
        end if;

        -- Migrate want skills from profiles.achievements
        if btrim(coalesce(v_prof.achievements, '')) <> '' then
            for v_chunk in
                select btrim(tok)
                from regexp_split_to_table(v_prof.achievements, ',') as tok
                where btrim(tok) <> ''
            loop
                v_level_match := (regexp_match(v_chunk, '\(\s*(beginner|intermediate|advanced)\s*\)\s*$', 'i'))[1];
                v_level := case when v_level_match is not null then initcap(lower(v_level_match)) else 'Beginner' end;
                v_name := left(btrim(regexp_replace(v_chunk, '\(\s*(beginner|intermediate|advanced)\s*\)\s*$', '', 'i')), 60);
                if v_name = '' then
                    continue;
                end if;

                v_skill_id := public.resolve_skill_id_alias(v_name);
                if v_skill_id is null then
                    v_candidate_id := 'custom_' || public.slugify_skill_id(v_name);
                    if exists (
                        select 1 from public.skills s
                        where s.id = v_candidate_id
                          and lower(btrim(s.name)) <> lower(v_name)
                    ) then
                        v_candidate_id := left(v_candidate_id, 46) || '_' || substr(md5(lower(v_name)), 1, 8);
                    end if;
                    insert into public.skills (id, name, category, is_custom, suggested_by, status)
                    values (v_candidate_id, v_name, 'Other', true, v_prof.id, 'pending')
                    on conflict do nothing;
                    select s.id into v_skill_id
                    from public.skills s
                    where lower(btrim(s.name)) = lower(v_name)
                    limit 1;
                end if;

                if v_skill_id is not null then
                    insert into public.user_skills (user_id, skill_id, kind, level)
                    values (v_prof.id, v_skill_id, 'want', v_level)
                    on conflict (user_id, skill_id, kind) do nothing;
                    get diagnostics v_row_count = row_count;
                    v_inserted := v_inserted + v_row_count;
                end if;
            end loop;
        end if;
    end loop;

    return v_inserted;
end;
$$;

revoke execute on function public.migrate_profile_skills_to_user_skills() from public, anon, authenticated;

-- Idempotently migrate any existing comma-text profile skills into public.user_skills
select public.migrate_profile_skills_to_user_skills();

-- Update search_members so skill search queries public.user_skills/public.skills (not text parsing),
-- returns structured teach_skills/want_skills JSONB arrays, and excludes blocked users (#61, #63)
drop function if exists public.search_members(text, int, int);
create or replace function public.search_members(
    search_query text default '',
    page_limit int default 25,
    page_offset int default 0
)
returns table (
    id uuid,
    username text,
    first_name text,
    last_name text,
    occupation text,
    skill_owned text,
    experience_years int,
    location text,
    work_link text,
    description text,
    achievements text,
    avatar_url text,
    swaps_count int,
    likes_count int,
    language text,
    preferred_swap_mode text,
    free_days int[],
    rating double precision,
    reviews_count int,
    teach_skills jsonb,
    want_skills jsonb
)
language sql
security definer
set search_path = ''
as $$
    select
        p.id,
        p.username,
        p.first_name,
        p.last_name,
        p.occupation,
        p.skill_owned,
        p.experience_years,
        p.location,
        p.work_link,
        p.description,
        p.achievements,
        p.avatar_url,
        p.swaps_count,
        p.likes_count,
        p.language,
        p.preferred_swap_mode,
        p.free_days,
        coalesce(rv.avg_rating, 0)::double precision as rating,
        coalesce(rv.review_count, 0)::int as reviews_count,
        coalesce(us_teach.items, '[]'::jsonb) as teach_skills,
        coalesce(us_want.items, '[]'::jsonb) as want_skills
    from public.profiles p
    left join lateral (
        select
            round(avg(r.stars)::numeric, 1)::double precision as avg_rating,
            count(*)::int as review_count
        from public.reviews r
        where r.reviewee_id = p.id
    ) rv on true
    left join lateral (
        select jsonb_agg(
            jsonb_build_object(
                'skill_id', s.id,
                'name', s.name,
                'category', s.category,
                'level', us.level
            )
            order by s.category, s.name
        ) as items
        from public.user_skills us
        join public.skills s on s.id = us.skill_id
        where us.user_id = p.id
          and us.kind = 'teach'
    ) us_teach on true
    left join lateral (
        select jsonb_agg(
            jsonb_build_object(
                'skill_id', s.id,
                'name', s.name,
                'category', s.category,
                'level', us.level
            )
            order by s.category, s.name
        ) as items
        from public.user_skills us
        join public.skills s on s.id = us.skill_id
        where us.user_id = p.id
          and us.kind = 'want'
    ) us_want on true
    where (
        btrim(coalesce(search_query, '')) = ''
        or (
            ltrim(btrim(search_query), '@') <> ''
            and lower(p.username) like '%' || public.escape_like_pattern(lower(ltrim(btrim(search_query), '@'))) || '%' escape '\'
        )
        or lower(trim(p.first_name || ' ' || p.last_name)) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
        or lower(p.occupation) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
        or exists (
            select 1
            from public.user_skills us
            join public.skills s on s.id = us.skill_id
            where us.user_id = p.id
              and us.kind = 'teach'
              and (
                  lower(s.name) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
                  or lower(s.category) like '%' || public.escape_like_pattern(lower(btrim(search_query))) || '%' escape '\'
              )
        )
    )
    and (btrim(p.username) <> '' or btrim(p.first_name) <> '')
    and (
        p.id is distinct from (select auth.uid())
        or (
            btrim(p.username) <> ''
            and lower(p.username) = lower(ltrim(btrim(coalesce(search_query, '')), '@'))
        )
    )
    and not exists (
        select 1 from public.blocks b
        where b.blocker_id = (select auth.uid())
          and b.blocked_user_id = p.id
    )
    order by
        case
            when ltrim(btrim(search_query), '@') <> ''
                 and lower(p.username) = lower(ltrim(btrim(coalesce(search_query, '')), '@'))
            then 0
            else 1
        end,
        p.updated_at desc,
        p.id asc
    limit least(greatest(coalesce(page_limit, 25), 1), 50)
    offset greatest(coalesce(page_offset, 0), 0);
$$;

revoke execute on function public.search_members(text, int, int) from public, anon;
grant execute on function public.search_members(text, int, int) to authenticated;

-- 13o. Peer contact visibility enforcement via get_mentor_contact() (#69)
-- Extends get_mentor_contact() to enforce public.profiles.contact_visibility
-- ('accepted_swaps', 'nobody', 'everyone') and blocking for peer user UUIDs,
-- while preserving catalog mentor contact privacy rules (#25, #42).
create or replace function public.get_mentor_contact(p_mentor_id text)
returns table (
    mentor_id text,
    phone text,
    email text
)
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_target_id text := btrim(coalesce(p_mentor_id, ''));
    v_target_uuid uuid;
begin
    if v_uid is null or v_target_id = '' then
        return;
    end if;

    -- 1. Catalog mentor lookup (preserves existing privacy guarantees #25, #42)
    return query
    select
        mc.mentor_id,
        mc.phone,
        mc.email
    from public.mentor_contacts mc
    where lower(mc.mentor_id) = lower(v_target_id)
      and (
          mc.allow_contact_share = true
          or exists (
              select 1
              from public.swap_requests sr
              where sr.status = 'ACCEPTED'
                and (
                    (
                        (sr.sender_id = v_uid or sr.user_id = v_uid)
                        and (
                            (sr.recipient_id is null and lower(btrim(sr.mentor_id)) = lower(mc.mentor_id))
                            or (sr.recipient_id is not null and lower(sr.recipient_id::text) = lower(mc.mentor_id))
                        )
                    )
                    or (
                        sr.recipient_id = v_uid
                        and lower(coalesce(sr.sender_id, sr.user_id)::text) = lower(mc.mentor_id)
                    )
                )
          )
      )
    limit 1;

    if found then
        return;
    end if;

    -- 2. Peer user lookup enforcing profiles.contact_visibility and blocks (#69)
    if v_target_id !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
        return;
    end if;
    v_target_uuid := v_target_id::uuid;

    return query
    select
        p.id::text as mentor_id,
        p.phone,
        p.email
    from public.profiles p
    where p.id = v_target_uuid
      and (
          p.id = v_uid
          or (
              not exists (
                  select 1
                  from public.blocks b
                  where (b.blocker_id = p.id and b.blocked_user_id = v_uid)
                     or (b.blocker_id = v_uid and b.blocked_user_id = p.id)
              )
              and (
                  p.contact_visibility = 'everyone'
                  or (
                      p.contact_visibility = 'accepted_swaps'
                      and exists (
                          select 1
                          from public.swap_requests sr
                          where sr.status = 'ACCEPTED'
                            and (
                                (coalesce(sr.sender_id, sr.user_id) = v_uid and sr.recipient_id = p.id)
                                or (sr.recipient_id = v_uid and coalesce(sr.sender_id, sr.user_id) = p.id)
                            )
                      )
                  )
              )
          )
      )
    limit 1;
end;
$$;

revoke execute on function public.get_mentor_contact(text) from public, anon;
grant execute on function public.get_mentor_contact(text) to authenticated;

-- 13p. Persistent server notifications: class reminders, full credit events, server unread badge RPC (#70)
revoke all on table public.notifications from public, anon;
revoke insert, truncate on table public.notifications from authenticated;
grant select, update, delete on table public.notifications to authenticated;

create index if not exists idx_notifications_recipient_unread
    on public.notifications (recipient_id, created_at desc)
    where is_read = false;

-- Complete credit event notifications across earned, starter, refund, and spent ledger entries.
create or replace function public.notify_on_credit_ledger()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if new.entry_type = 'STARTER' and new.amount > 0 then
        perform public.create_notification_internal(
            new.user_id,
            'wallet',
            'Welcome credits added (+' || new.amount::text || ')',
            coalesce(nullif(btrim(new.title), ''), 'Starter time credits'),
            new.reference_id
        );
    elsif new.entry_type in ('CLASS_COMPLETED', 'WEEKLY_REFILL', 'WORKSHOP_REFUND') and new.amount > 0 then
        perform public.create_notification_internal(
            new.user_id,
            'wallet',
            'You received +' || new.amount::text || ' time credit' || case when new.amount > 1 then 's' else '' end,
            coalesce(nullif(btrim(new.title), ''), 'Time credit update'),
            new.reference_id
        );
    elsif new.entry_type = 'WORKSHOP_JOINED' and new.amount < 0 then
        perform public.create_notification_internal(
            new.user_id,
            'wallet',
            'Spent ' || abs(new.amount)::text || ' time credit' || case when abs(new.amount) > 1 then 's' else '' end,
            coalesce(nullif(btrim(new.title), ''), 'Workshop registration'),
            new.reference_id
        );
    end if;
    return new;
end;
$$;

drop trigger if exists trg_notify_credit_ledger on public.credit_ledger;
create trigger trg_notify_credit_ledger
    after insert on public.credit_ledger
    for each row execute procedure public.notify_on_credit_ledger();

-- Authoritative server-side unread count & single mark-read RPCs scoped to auth.uid().
create or replace function public.get_unread_notification_count()
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_count int := 0;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    select count(*)::int into v_count
    from public.notifications
    where recipient_id = v_uid
      and is_read = false;
    return coalesce(v_count, 0);
end;
$$;

revoke execute on function public.get_unread_notification_count() from public, anon;
grant execute on function public.get_unread_notification_count() to authenticated;

create or replace function public.mark_notification_read(p_notification_id text)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_count int := 0;
begin
    if v_uid is null then
        raise exception 'Authentication required';
    end if;
    if nullif(btrim(coalesce(p_notification_id, '')), '') is null then
        return false;
    end if;
    update public.notifications
    set is_read = true
    where id = btrim(p_notification_id)
      and recipient_id = v_uid
      and is_read = false;
    get diagnostics v_count = row_count;
    return v_count > 0;
end;
$$;

revoke execute on function public.mark_notification_read(text) from public, anon;
grant execute on function public.mark_notification_read(text) to authenticated;

-- Server-side class reminder tracking & idempotent dispatch RPC (#70).
alter table public.scheduled_classes
    add column if not exists reminder_sent_at timestamptz;

create index if not exists idx_scheduled_classes_reminder_pending
    on public.scheduled_classes (class_date)
    where status in ('scheduled', 'rescheduled') and reminder_sent_at is null;

create or replace function public.enforce_scheduled_class_reminder_invariants()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if tg_op = 'INSERT' then
        if current_user in ('anon', 'authenticated') then
            new.reminder_sent_at := null;
        end if;
        return new;
    end if;

    if new.class_date is distinct from old.class_date
       or new.timing_label is distinct from old.timing_label
       or (new.status = 'rescheduled' and old.status is distinct from 'rescheduled') then
        new.reminder_sent_at := null;
    elsif current_user in ('anon', 'authenticated')
          and new.reminder_sent_at is distinct from old.reminder_sent_at then
        raise exception 'Class reminder state is managed by the server';
    end if;
    return new;
end;
$$;

revoke execute on function public.enforce_scheduled_class_reminder_invariants() from public, anon, authenticated;

drop trigger if exists trg_scheduled_classes_reminder_invariants on public.scheduled_classes;
create trigger trg_scheduled_classes_reminder_invariants
    before insert or update on public.scheduled_classes
    for each row execute procedure public.enforce_scheduled_class_reminder_invariants();

create or replace function public.dispatch_due_class_reminders(p_window_minutes int default 60)
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := (select auth.uid());
    v_jwt_role text := coalesce(
        nullif(current_setting('request.jwt.claim.role', true), ''),
        case
            when nullif(current_setting('request.jwt.claims', true), '') is not null
                then (current_setting('request.jwt.claims', true)::jsonb ->> 'role')
            else null
        end,
        ''
    );
    v_window int := greatest(5, least(coalesce(p_window_minutes, 60), 1440));
    v_now timestamptz := now();
    v_row record;
    v_start_at timestamptz;
    v_class_date date;
    v_start_min int;
    v_updated_id text;
    v_count int := 0;
begin
    if v_uid is null and (v_jwt_role = 'anon' or v_jwt_role = 'authenticated') then
        raise exception 'Authentication required';
    end if;

    for v_row in
        select
            sc.id,
            sc.user_id,
            sc.partner_id,
            sc.month_name,
            sc.day_of_month,
            sc.year,
            sc.class_date,
            sc.timing_label,
            sc.topic
        from public.scheduled_classes sc
        where sc.status in ('scheduled', 'rescheduled')
          and sc.reminder_sent_at is null
          and (v_uid is null or sc.user_id = v_uid or sc.partner_id = v_uid)
        for update skip locked
    loop
        v_class_date := coalesce(
            v_row.class_date,
            public.parse_scheduled_class_date(v_row.year, v_row.month_name, v_row.day_of_month)
        );
        v_start_min := public.parse_timing_start_minutes(v_row.timing_label);
        if v_class_date is null or v_start_min is null then
            continue;
        end if;

        v_start_at := (v_class_date::timestamp + make_interval(mins => v_start_min)) at time zone 'UTC';
        if v_start_at >= (v_now - interval '5 minutes')
           and v_start_at <= (v_now + make_interval(mins => v_window)) then
            update public.scheduled_classes
            set reminder_sent_at = v_now
            where id = v_row.id
              and reminder_sent_at is null
            returning id into v_updated_id;

            if v_updated_id is not null then
                perform public.create_notification_internal(
                    v_row.user_id,
                    'class_reminder',
                    'Upcoming class: ' || coalesce(nullif(btrim(v_row.topic), ''), 'SkillCircle session'),
                    v_row.day_of_month::text || ' ' || v_row.month_name || ' · ' || v_row.timing_label,
                    v_row.id
                );
                v_count := v_count + 1;

                if v_row.partner_id is not null and v_row.partner_id <> v_row.user_id then
                    perform public.create_notification_internal(
                        v_row.partner_id,
                        'class_reminder',
                        'Upcoming class: ' || coalesce(nullif(btrim(v_row.topic), ''), 'SkillCircle session'),
                        v_row.day_of_month::text || ' ' || v_row.month_name || ' · ' || v_row.timing_label,
                        v_row.id
                    );
                    v_count := v_count + 1;
                end if;
            end if;
        end if;
    end loop;

    return v_count;
end;
$$;

revoke execute on function public.dispatch_due_class_reminders(int) from public, anon;
grant execute on function public.dispatch_due_class_reminders(int) to authenticated;
