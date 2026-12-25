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
    is_premium boolean not null default false,
    selected_plan_id text not null default 'plan_3m',
    swaps_count int not null default 0,
    likes_count int not null default 0,
    language text not null default 'English',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.profiles add column if not exists username text not null default '';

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
    with check ((select auth.uid()) = id);

drop policy if exists "Users can update own profile" on public.profiles;
create policy "Users can update own profile"
    on public.profiles for update
    to authenticated
    using ((select auth.uid()) = id)
    with check ((select auth.uid()) = id);

-- Public member search by username/name without exposing private email/phone columns
create or replace function public.search_members(search_query text default '')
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
    likes_count int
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
        p.likes_count
    from public.profiles p
    where (
        btrim(coalesce(search_query, '')) = ''
        or lower(p.username) like '%' || lower(ltrim(btrim(search_query), '@')) || '%'
        or lower(trim(p.first_name || ' ' || p.last_name)) like '%' || lower(btrim(search_query)) || '%'
        or lower(p.occupation) like '%' || lower(btrim(search_query)) || '%'
        or lower(p.skill_owned) like '%' || lower(btrim(search_query)) || '%'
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
        case when lower(p.username) = lower(ltrim(btrim(coalesce(search_query, '')), '@')) then 0 else 1 end,
        p.updated_at desc
    limit 25;
$$;

revoke execute on function public.search_members(text) from public;
grant execute on function public.search_members(text) to authenticated;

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

-- 2. MENTORS CATALOG (Public Read)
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
    phone text not null default '',
    email text not null default '',
    linkedin_url text not null default '',
    description text not null default '',
    achievements jsonb not null default '[]'::jsonb,
    category_tags jsonb not null default '[]'::jsonb
);

alter table public.mentors enable row level security;

drop policy if exists "Mentors readable by everyone" on public.mentors;
create policy "Mentors readable by everyone"
    on public.mentors for select
    to anon, authenticated
    using (true);

-- 3. COURSES CATALOG (Public Read)
create table if not exists public.courses (
    id text primary key,
    title text not null,
    instructor text not null,
    students_label text not null,
    duration_label text not null,
    thumbnail_key text not null default 'course_ux_designer',
    category text not null,
    summary text not null,
    lessons jsonb not null default '[]'::jsonb
);

alter table public.courses enable row level security;

drop policy if exists "Courses readable by everyone" on public.courses;
create policy "Courses readable by everyone"
    on public.courses for select
    to anon, authenticated
    using (true);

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
    if not exists (
        select 1 from pg_constraint
        where conname = 'swap_requests_status_check'
          and conrelid = 'public.swap_requests'::regclass
    ) then
        alter table public.swap_requests
            add constraint swap_requests_status_check
            check (status in ('PENDING', 'SEEN', 'ACCEPTED', 'DECLINED'));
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

-- Backfill sender_id / recipient_id on existing rows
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
        return new;
    end if;

    -- On UPDATE, authenticated callers may only update schedule_invite_state
    if (select auth.uid()) is not null then
        if new.id is distinct from old.id
           or new.thread_id is distinct from old.thread_id
           or new.user_id is distinct from old.user_id
           or new.sender_id is distinct from old.sender_id
           or new.recipient_id is distinct from old.recipient_id
           or new.sender_name is distinct from old.sender_name
           or new.sender_is_me is distinct from old.sender_is_me
           or new.body is distinct from old.body
           or new.timestamp_label is distinct from old.timestamp_label
           or new.is_welcome_banner is distinct from old.is_welcome_banner
           or new.created_at is distinct from old.created_at then
            raise exception 'Only schedule_invite_state can be updated';
        end if;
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
        and exists (
            select 1 from public.chat_threads t
            where t.id = thread_id
              and ((select auth.uid()) = t.user_id or (select auth.uid()) = t.peer_id)
        )
    );

drop policy if exists "Participants can update chat messages" on public.chat_messages;
create policy "Participants can update chat messages"
    on public.chat_messages for update
    to authenticated
    using (
        exists (
            select 1 from public.chat_threads t
            where t.id = thread_id
              and ((select auth.uid()) = t.user_id or (select auth.uid()) = t.peer_id)
        )
    )
    with check (
        exists (
            select 1 from public.chat_threads t
            where t.id = thread_id
              and ((select auth.uid()) = t.user_id or (select auth.uid()) = t.peer_id)
        )
    );

drop policy if exists "Participants can delete chat messages" on public.chat_messages;
create policy "Participants can delete chat messages"
    on public.chat_messages for delete
    to authenticated
    using (
        ((select auth.uid()) = user_id or (select auth.uid()) = sender_id)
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
    month_name text not null,
    day_of_month int not null,
    year int not null,
    timing_label text not null,
    total_days int not null default 30,
    gap_days int not null default 1,
    note text not null default '',
    partner_name text not null,
    topic text not null,
    created_at timestamptz not null default now()
);

create index if not exists idx_scheduled_classes_user_id on public.scheduled_classes (user_id);

alter table public.scheduled_classes enable row level security;

drop policy if exists "Users manage own scheduled classes" on public.scheduled_classes;
create policy "Users manage own scheduled classes"
    on public.scheduled_classes for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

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

-- 9. HISTORY LOGS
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

alter table public.history_logs enable row level security;

drop policy if exists "Users manage own history logs" on public.history_logs;
create policy "Users manage own history logs"
    on public.history_logs for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- 10. STORAGE BUCKET FOR PROFILE AVATARS
insert into storage.buckets (id, name, public)
values ('avatars', 'avatars', true)
on conflict (id) do nothing;

drop policy if exists "Public read access for avatars" on storage.objects;
create policy "Public read access for avatars"
    on storage.objects for select
    to anon, authenticated
    using (bucket_id = 'avatars');

drop policy if exists "Users can upload own avatars" on storage.objects;
create policy "Users can upload own avatars"
    on storage.objects for insert
    to authenticated
    with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

drop policy if exists "Users can update own avatars" on storage.objects;
create policy "Users can update own avatars"
    on storage.objects for update
    to authenticated
    using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text)
    with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

-- 11. REALTIME PUBLICATION
alter table public.chat_threads replica identity full;
alter table public.chat_messages replica identity full;
alter table public.swap_requests replica identity full;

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

-- 12. SEED MENTORS, COURSES & COMMUNITIES
insert into public.mentors (id, name, role, rating, experience_years, likes_label, swaps_label, reviews_count, avatar_key, phone, email, linkedin_url, description, achievements, category_tags)
values
('james_smith', 'James Smith', 'Musician', 4.6, 5, '5K+', '60+', 128, 'avatar_james', '030-29843-74598', 'james.smith@skillcircle.app', 'https://www.linkedin.com/feed/', 'Highly skilled musician with over 5 years in composing and producing across genres.', '["Released two successful albums", "Best Original Soundtrack at XYZ Film Festival", "Collaborated with renowned artists"]'::jsonb, '["Musician","Producer","Guitar","Audio"]'::jsonb),
('robbie_harrison', 'Robbie Harrison', 'Musician', 4.8, 8, '3K+', '65+', 146, 'avatar_robbie', '030-29843-74598', 'robbie.harrison@skillcircle.app', 'https://www.linkedin.com/feed/', 'Passionate musician with over 8 years of composing and producing experience.', '["Released two successful albums", "Awarded Best Original Soundtrack", "Collaborated with renowned artists"]'::jsonb, '["Musician","Acoustic","Songwriting","Vocals"]'::jsonb),
('elvin_bond', 'Elvin Bond', 'Musician', 4.5, 4, '4K+', '50+', 151, 'avatar_elvin', '041-88210-19204', 'elvin.bond@skillcircle.app', 'https://www.linkedin.com/feed/', 'Session guitarist and live sound engineer specializing in acoustic arrangements.', '["Performed 120+ live acoustic sets", "Mentored 45+ guitarists", "Published ear-training workbook"]'::jsonb, '["Musician","Guitar","Mixing"]'::jsonb),
('neha_mayumi', 'Neha Mayumi', 'Musician', 4.9, 6, '7K+', '70+', 228, 'avatar_neha', '022-48120-93411', 'neha.mayumi@skillcircle.app', 'https://www.linkedin.com/feed/', 'Classical pianist and electronic music composer blending orchestral harmony with synth production.', '["Featured composer at Indie Sound Showcase", "Coached 80+ piano students", "Scored 4 short documentaries"]'::jsonb, '["Musician","Piano","Synth","Composition"]'::jsonb),
('jessamine_mumtaz', 'Jessamine Mumtaz', 'Designer', 4.7, 4, '258', '23', 19, 'avatar_jessamine', '055-31209-44108', 'jessamine.mumtaz@skillcircle.app', 'https://www.linkedin.com/feed/', 'Product and brand graphic designer crafting cohesive design systems and mobile prototypes.', '["Led UI/UX redesign for 3 consumer apps", "Speaker at Community Design Jam", "Published 15+ Figma UI kits"]'::jsonb, '["Graphic Designer","Designer","Figma","UI/UX"]'::jsonb),
('marcus_vance', 'Marcus Vance', 'Stock Trader', 4.6, 5, '500+', '41', 200, 'avatar_marcus', '031-90412-55821', 'marcus.vance@skillcircle.app', 'https://www.linkedin.com/feed/', 'Quantitative market analyst teaching risk management and financial modeling.', '["Conducted 60+ peer workshops", "Built backtesting workbooks", "Top-rated finance mentor"]'::jsonb, '["Stock Trader","Finance","Coder"]'::jsonb),
('aria_lin', 'Aria Lin', 'Coder', 4.9, 7, '6K+', '82+', 194, 'avatar_designer_7', '044-77123-88201', 'aria.lin@skillcircle.app', 'https://www.linkedin.com/feed/', 'Mobile software architect teaching clean architecture and modern UI design.', '["Shipped 6 consumer mobile apps", "Mentored 50+ mobile developers", "Author of mobile architecture guides"]'::jsonb, '["Coder","Mobile","Architecture","UI/UX"]'::jsonb),
('devon_cross', 'Devon Cross', 'Fitness Coach', 4.8, 6, '3.4K', '48+', 112, 'avatar_designer_6', '029-44109-66712', 'devon.cross@skillcircle.app', 'https://www.linkedin.com/feed/', 'Certified strength & mobility coach helping creators build sustainable posture and endurance.', '["NASM Certified Personal Trainer", "Designed desk-recovery programs", "5 marathons completed"]'::jsonb, '["Fitness Coach","Mobility","Strength"]'::jsonb),
('maya_santos', 'Maya Santos', 'Dancer', 4.8, 5, '4.2K', '54+', 134, 'avatar_designer_8', '019-55201-77102', 'maya.santos@skillcircle.app', 'https://www.linkedin.com/feed/', 'Contemporary choreographer and hip-hop instructor teaching rhythm and movement.', '["Lead choreographer at Urban Fusion", "Taught 200+ dance swaps", "National showcase finalist"]'::jsonb, '["Dancer","Choreography","Rhythm"]'::jsonb)
on conflict (id) do nothing;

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
