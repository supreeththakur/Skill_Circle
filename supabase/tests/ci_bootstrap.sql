-- Minimal Supabase-compatible bootstrap for running supabase/schema.sql and
-- supabase/tests/rls_and_two_user_tests.sql on a clean local or CI PostgreSQL 16+ database.
-- Do NOT run this file against a real Supabase project (Supabase already provides these objects).

-- 1. Supabase client/service roles
do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'anon') then
        create role anon nologin noinherit;
    end if;
    if not exists (select 1 from pg_roles where rolname = 'authenticated') then
        create role authenticated nologin noinherit;
    end if;
    if not exists (select 1 from pg_roles where rolname = 'service_role') then
        create role service_role nologin noinherit bypassrls;
    end if;
end $$;

-- 2. Supabase default schema grants on public (schema.sql then revokes/locks down via RLS)
grant usage on schema public to anon, authenticated, service_role;
alter default privileges in schema public grant all on tables to anon, authenticated, service_role;
alter default privileges in schema public grant all on sequences to anon, authenticated, service_role;
alter default privileges in schema public grant all on functions to anon, authenticated, service_role;

-- 3. Minimal auth schema shim matching Supabase JWT helpers used by schema.sql
create schema if not exists auth;
grant usage on schema auth to anon, authenticated, service_role;

create table if not exists auth.users (
    id uuid primary key,
    email text,
    raw_user_meta_data jsonb not null default '{}'::jsonb,
    raw_app_meta_data jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create or replace function auth.jwt()
returns jsonb
language sql
stable
as $$
    select coalesce(
        nullif(current_setting('request.jwt.claims', true), ''),
        '{}'
    )::jsonb;
$$;

create or replace function auth.uid()
returns uuid
language sql
stable
as $$
    select nullif(auth.jwt() ->> 'sub', '')::uuid;
$$;

create or replace function auth.role()
returns text
language sql
stable
as $$
    select nullif(auth.jwt() ->> 'role', '');
$$;

grant execute on function auth.jwt() to anon, authenticated, service_role;
grant execute on function auth.uid() to anon, authenticated, service_role;
grant execute on function auth.role() to anon, authenticated, service_role;

-- 4. Minimal storage schema shim for avatar bucket and RLS policy definitions
create schema if not exists storage;
grant usage on schema storage to anon, authenticated, service_role;

create table if not exists storage.buckets (
    id text primary key,
    name text not null,
    public boolean not null default false,
    file_size_limit bigint,
    allowed_mime_types text[]
);

create table if not exists storage.objects (
    id uuid primary key default gen_random_uuid(),
    bucket_id text not null references storage.buckets(id) on delete cascade,
    name text not null,
    metadata jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

alter table storage.objects enable row level security;
grant select, insert, update, delete on table storage.objects to anon, authenticated, service_role;

create or replace function storage.foldername(name text)
returns text[]
language sql
immutable
as $$
    select case
        when position('/' in coalesce(name, '')) = 0 then array[]::text[]
        else (string_to_array(name, '/'))[1:array_length(string_to_array(name, '/'), 1) - 1]
    end;
$$;

create or replace function storage.extension(name text)
returns text
language sql
immutable
as $$
    select case
        when position('.' in coalesce(name, '')) = 0 then ''
        else split_part(name, '.', array_length(string_to_array(name, '.'), 1))
    end;
$$;

grant execute on function storage.foldername(text) to anon, authenticated, service_role;
grant execute on function storage.extension(text) to anon, authenticated, service_role;

-- 5. Realtime publication shim referenced by schema.sql
do $$
begin
    if not exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
        create publication supabase_realtime;
    end if;
end $$;
