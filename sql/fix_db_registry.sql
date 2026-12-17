-- ============================================================================
-- boooqd / OpenShelf — Supabase Public Schema Registry & Security Fix (Idempotent)
-- Safe to run multiple times in Supabase SQL Editor.
--
-- Fixes:
--   1. Converts UNRESTRICTED SECURITY DEFINER views (public_profiles, review_feed,
--      category_counts, category_tree, and any remaining public views) to
--      security_invoker = true while preserving anonymous & authenticated access
--      without exposing private columns on public.profiles.
--   2. Safely migrates/cleans up legacy duplicate tables (likes, follows, saves,
--      review_replies) if empty, or enables strict RLS if they contain legacy rows.
--   3. Ensures all core tables in public schema have RLS enabled and proper grants.
-- ============================================================================

-- 1. Safe non-banned public profile accessor (exposes ONLY public columns)
create or replace function public._public_profile_rows()
returns table (
  id           uuid,
  username     text,
  display_name text,
  avatar_url   text,
  banner_url   text,
  bio          text,
  role         text,
  created_at   timestamptz
)
language sql
stable
security definer
set search_path = public
as $$
  select
    p.id,
    p.username,
    p.display_name,
    p.avatar_url,
    coalesce(p.banner_url, p.preferences->>'banner_url') as banner_url,
    p.bio,
    p.role,
    p.created_at
  from public.profiles p
  where not coalesce(p.banned, false);
$$;

revoke all on function public._public_profile_rows() from public;
grant execute on function public._public_profile_rows() to anon, authenticated, service_role;

-- 2. Recreate core views WITH security_invoker = true (removes UNRESTRICTED flags)
drop view if exists public.public_profiles cascade;
create or replace view public.public_profiles
  with (security_invoker = true) as
  select * from public._public_profile_rows();

drop view if exists public.category_counts cascade;
create or replace view public.category_counts
  with (security_invoker = true) as
  select c.name, c.slug, c.sort_order, count(b.id)::int as book_count
  from public.categories c
  left join public.books b
    on b.category = c.name
   and b.status = 'approved'
   and not coalesce(b.is_private, false)
  where c.is_active
  group by c.id
  order by c.sort_order, c.name;

drop view if exists public.category_tree cascade;
create or replace view public.category_tree
  with (security_invoker = true) as
with recursive d as (
  select id as root, id from public.categories where is_active
  union all
  select d.root, c.id from d join public.categories c on c.parent_id = d.id where c.is_active
)
select
  c.id,
  c.parent_id,
  c.name,
  c.slug,
  c.kind,
  c.sort_order,
  (
    select count(*) from public.books b
    where b.status = 'approved'
      and not coalesce(b.is_private, false)
      and b.category_id in (select id from d where d.root = c.id)
  )::int as book_count
from public.categories c
where c.is_active
order by c.sort_order, c.name;

drop view if exists public.review_feed cascade;
create or replace view public.review_feed
  with (security_invoker = true) as
  select
    r.id,
    r.book_id,
    r.rating,
    r.body,
    r.created_at,
    r.user_id,
    p.display_name,
    p.avatar_url
  from public.book_reviews r
  join public.books b on b.id = r.book_id
  join public.public_profiles p on p.id = r.user_id
  where r.status = 'visible'
    and b.status = 'approved'
    and not coalesce(b.is_private, false);

-- 3. Remove obsolete legacy views if present; enforce security_invoker on any remaining views
do $$
declare
  v record;
  vname text;
  legacy_views text[] := array[
    'top_contributors',
    'contributors',
    'contributor_stats',
    'category_stats',
    'category_books',
    'category_summary'
  ];
begin
  foreach vname in array legacy_views loop
    execute format('drop view if exists public.%I cascade', vname);
  end loop;

  for v in
    select viewname
    from pg_views
    where schemaname = 'public'
  loop
    execute format('alter view public.%I set (security_invoker = true)', v.viewname);
  end loop;
end $$;

-- 4. Clean up legacy duplicate tables (ONLY drops if empty; otherwise locks down RLS)
do $$
declare
  tbl text;
  row_cnt bigint;
  legacy_tables text[] := array['likes', 'follows', 'saves', 'review_replies'];
begin
  foreach tbl in array legacy_tables loop
    if exists (
      select 1 from pg_tables
      where schemaname = 'public' and tablename = tbl
    ) then
      execute format('select count(*) from public.%I', tbl) into row_cnt;
      if row_cnt = 0 then
        execute format('drop table public.%I cascade', tbl);
      else
        execute format('alter table public.%I enable row level security', tbl);
        execute format('revoke all on public.%I from anon, authenticated', tbl);
      end if;
    end if;
  end loop;
end $$;

-- 5. Ensure every table in public has RLS enabled & re-grant safe view privileges
do $$
declare
  t record;
begin
  for t in
    select tablename
    from pg_tables
    where schemaname = 'public' and rowsecurity = false
  loop
    execute format('alter table public.%I enable row level security', t.tablename);
  end loop;
end $$;

grant select on
  public.public_profiles,
  public.category_counts,
  public.category_tree,
  public.review_feed
  to anon, authenticated;

grant select on
  public.my_continue_reading,
  public.my_bookmarks
  to authenticated;

-- 6. Backfill any auth.users missing a public.profiles row & allow safe profile self-heal
--    (Prevents Cloudflare Worker 403 "অনুমতি নেই" when a signed-in user lacks a profiles row)
insert into public.profiles (id, display_name)
select
  u.id,
  left(
    coalesce(
      nullif(u.raw_user_meta_data->>'full_name', ''),
      nullif(u.raw_user_meta_data->>'name', ''),
      nullif(split_part(coalesce(u.email, ''), '@', 1), ''),
      'Reader'
    ),
    60
  )
from auth.users u
on conflict (id) do nothing;

drop policy if exists profiles_insert_own on public.profiles;
create policy profiles_insert_own on public.profiles
  for insert to authenticated
  with check (
    id = (select auth.uid())
    and coalesce(role, 'user') = 'user'
    and not coalesce(banned, false)
  );

create or replace function public.ensure_my_profile()
returns public.profiles
language plpgsql
security definer
set search_path = public
as $$
declare
  uid uuid := auth.uid();
  u_email text;
  u_name text;
  u_avatar text;
  res public.profiles;
begin
  if uid is null then
    raise exception 'Not authenticated' using errcode = '42501';
  end if;

  select * into res from public.profiles where id = uid;
  if found then
    return res;
  end if;

  select
    email,
    left(
      coalesce(
        nullif(raw_user_meta_data->>'full_name', ''),
        nullif(raw_user_meta_data->>'name', ''),
        nullif(split_part(coalesce(email, ''), '@', 1), ''),
        'Reader'
      ),
      60
    ),
    raw_user_meta_data->>'avatar_url'
  into u_email, u_name, u_avatar
  from auth.users
  where id = uid;

  insert into public.profiles (id, display_name, avatar_url)
  values (uid, coalesce(u_name, 'Reader'), u_avatar)
  on conflict (id) do nothing;

  select * into res from public.profiles where id = uid;
  return res;
end;
$$;

revoke all on function public.ensure_my_profile() from public;
grant execute on function public.ensure_my_profile() to authenticated;

