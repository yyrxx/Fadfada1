-- =====================================================================
--  Fadfada (فضفضة) — Idempotent fix for Saves (الحفظ) & Groups (الكروبات)
--  Run this ONCE in Supabase → SQL Editor → Run.
--  Safe to re-run multiple times on an existing project.
-- =====================================================================

-- 1. Ensure tables exist (in case project was partially initialized)
create table if not exists public.saves (
  post_id    uuid not null references public.posts (id) on delete cascade,
  user_id    uuid not null references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (post_id, user_id)
);

create table if not exists public.groups (
  id           uuid primary key default gen_random_uuid(),
  owner_id     uuid not null references public.profiles (id) on delete cascade,
  name         text not null,
  description  text not null default '',
  avatar_url   text,
  is_private   boolean not null default false,
  member_count integer not null default 0,
  created_at   timestamptz not null default now(),
  updated_at   timestamptz not null default now(),
  constraint groups_name_len check (char_length(name) between 2 and 60),
  constraint groups_desc_len check (char_length(description) <= 400)
);

create table if not exists public.group_members (
  group_id  uuid not null references public.groups (id) on delete cascade,
  user_id   uuid not null references public.profiles (id) on delete cascade,
  role      text not null default 'member' check (role in ('owner','admin','member')),
  joined_at timestamptz not null default now(),
  primary key (group_id, user_id)
);

create table if not exists public.group_join_requests (
  id         uuid primary key default gen_random_uuid(),
  group_id   uuid not null references public.groups (id) on delete cascade,
  user_id    uuid not null references public.profiles (id) on delete cascade,
  status     text not null default 'pending' check (status in ('pending','accepted','rejected')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (group_id, user_id)
);

-- 1b. Backfill any missing columns on older existing tables (fixes ERROR 42703: column "created_at" does not exist)
alter table public.saves add column if not exists created_at timestamptz not null default now();

alter table public.groups add column if not exists description text not null default '';
alter table public.groups add column if not exists avatar_url text;
alter table public.groups add column if not exists is_private boolean not null default false;
alter table public.groups add column if not exists member_count integer not null default 0;
alter table public.groups add column if not exists created_at timestamptz not null default now();
alter table public.groups add column if not exists updated_at timestamptz not null default now();

alter table public.group_members add column if not exists role text not null default 'member';
alter table public.group_members add column if not exists joined_at timestamptz not null default now();

alter table public.group_join_requests add column if not exists status text not null default 'pending';
alter table public.group_join_requests add column if not exists created_at timestamptz not null default now();
alter table public.group_join_requests add column if not exists updated_at timestamptz not null default now();

alter table public.posts add column if not exists save_count integer not null default 0;

create index if not exists saves_user_created_idx on public.saves (user_id, created_at desc);
create index if not exists saves_post_idx on public.saves (post_id);
create index if not exists group_members_user_idx on public.group_members (user_id);
create index if not exists group_members_group_idx on public.group_members (group_id);

-- 2. Helper functions (security definer → avoids RLS recursion)
create or replace function public.is_admin() returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((
    select p.role in ('admin','moderator') from public.profiles p where p.id = auth.uid()
  ), false);
$$;

create or replace function public.is_super_admin() returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((
    select p.role = 'admin' from public.profiles p where p.id = auth.uid()
  ), false);
$$;

create or replace function public.is_group_member(gid uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.group_members gm
    where gm.group_id = gid and gm.user_id = auth.uid()
  );
$$;

create or replace function public.is_group_admin(gid uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.group_members gm
    where gm.group_id = gid and gm.user_id = auth.uid() and gm.role in ('owner','admin')
  ) or exists (
    select 1 from public.groups g
    where g.id = gid and g.owner_id = auth.uid()
  );
$$;

create or replace function public.can_view_group(gid uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select case
    when gid is null then true
    else exists (
      select 1 from public.groups g
      where g.id = gid
        and (
          g.is_private = false
          or g.owner_id = auth.uid()
          or public.is_group_member(gid)
          or public.is_admin()
        )
    )
  end;
$$;

-- 3. Counter triggers (saves & group_members)
create or replace function public.on_save_change() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    update public.posts set save_count = save_count + 1 where id = new.post_id;
    return new;
  else
    update public.posts set save_count = greatest(save_count - 1, 0) where id = old.post_id;
    return old;
  end if;
end $$;

drop trigger if exists trg_save_change on public.saves;
create trigger trg_save_change
after insert or delete on public.saves
for each row execute function public.on_save_change();

create or replace function public.on_group_member_change() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    update public.groups set member_count = member_count + 1 where id = new.group_id;
    return new;
  else
    update public.groups set member_count = greatest(member_count - 1, 0) where id = old.group_id;
    return old;
  end if;
end $$;

drop trigger if exists trg_group_member_change on public.group_members;
create trigger trg_group_member_change
after insert or delete on public.group_members
for each row execute function public.on_group_member_change();

-- 4. Group RPCs (security definer)
create or replace function public.create_group(
  p_name text,
  p_description text default '',
  p_is_private boolean default false,
  p_avatar text default null
) returns uuid
language plpgsql security definer set search_path = public as $$
declare
  gid uuid;
  clean_name text := left(btrim(coalesce(p_name, '')), 60);
  clean_desc text := left(btrim(coalesce(p_description, '')), 400);
begin
  if auth.uid() is null then
    raise exception 'auth required' using errcode = '42501';
  end if;
  if char_length(clean_name) < 2 then
    raise exception 'invalid name' using errcode = '22023';
  end if;

  insert into public.groups (owner_id, name, description, is_private, avatar_url)
  values (auth.uid(), clean_name, clean_desc, coalesce(p_is_private, false), nullif(btrim(coalesce(p_avatar, '')), ''))
  returning id into gid;

  insert into public.group_members (group_id, user_id, role)
  values (gid, auth.uid(), 'owner')
  on conflict (group_id, user_id) do update set role = 'owner';

  return gid;
end $$;

create or replace function public.join_group(p_group uuid) returns text
language plpgsql security definer set search_path = public as $$
declare
  g record;
  uid uuid := auth.uid();
begin
  if uid is null then raise exception 'auth required' using errcode = '42501'; end if;
  select * into g from public.groups where id = p_group;
  if not found then raise exception 'group not found'; end if;
  if exists (select 1 from public.group_members where group_id = p_group and user_id = uid) then
    return 'joined';
  end if;
  if g.is_private and g.owner_id <> uid then
    insert into public.group_join_requests (group_id, user_id, status)
    values (p_group, uid, 'pending')
    on conflict (group_id, user_id) do update set status = 'pending', updated_at = now();
    perform public.notify(g.owner_id, uid, 'group_request', null, null, p_group);
    return 'requested';
  end if;
  insert into public.group_members (group_id, user_id, role)
  values (p_group, uid, case when g.owner_id = uid then 'owner' else 'member' end)
  on conflict (group_id, user_id) do nothing;
  return 'joined';
end $$;

create or replace function public.leave_group(p_group uuid) returns void
language plpgsql security definer set search_path = public as $$
declare
  g record;
begin
  select * into g from public.groups where id = p_group;
  if not found then return; end if;
  if g.owner_id = auth.uid() then
    raise exception 'owner cannot leave; delete the group instead';
  end if;
  delete from public.group_members where group_id = p_group and user_id = auth.uid();
end $$;

create or replace function public.respond_join_request(p_request uuid, p_accept boolean)
returns void language plpgsql security definer set search_path = public as $$
declare
  r record;
begin
  select * into r from public.group_join_requests where id = p_request;
  if not found then raise exception 'request not found'; end if;
  if not public.is_group_admin(r.group_id) then raise exception 'not allowed' using errcode = '42501'; end if;

  if p_accept then
    update public.group_join_requests set status = 'accepted', updated_at = now() where id = p_request;
    insert into public.group_members (group_id, user_id, role)
    values (r.group_id, r.user_id, 'member') on conflict do nothing;
    perform public.notify(r.user_id, auth.uid(), 'group_accepted', null, null, r.group_id);
  else
    update public.group_join_requests set status = 'rejected', updated_at = now() where id = p_request;
    perform public.notify(r.user_id, auth.uid(), 'group_rejected', null, null, r.group_id);
  end if;
end $$;

create or replace function public.remove_group_member(p_group uuid, p_user uuid) returns void
language plpgsql security definer set search_path = public as $$
declare
  owner uuid;
begin
  select owner_id into owner from public.groups where id = p_group;
  if owner is null then raise exception 'group not found'; end if;
  if p_user = owner then raise exception 'cannot remove the owner'; end if;
  if not public.is_group_admin(p_group) then raise exception 'not allowed' using errcode = '42501'; end if;
  delete from public.group_members where group_id = p_group and user_id = p_user;
end $$;

create or replace function public.promote_member(p_group uuid, p_user uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.is_group_admin(p_group) then raise exception 'not allowed' using errcode = '42501'; end if;
  update public.group_members set role = 'admin'
  where group_id = p_group and user_id = p_user and role = 'member';
end $$;

create or replace function public.delete_group(p_group uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not (public.is_super_admin() or exists (
    select 1 from public.groups g where g.id = p_group and g.owner_id = auth.uid()
  )) then
    raise exception 'not allowed' using errcode = '42501';
  end if;
  delete from public.groups where id = p_group;
end $$;

-- 5. Enable RLS & fix ALL missing policies (including UPDATE for PostgREST upsert & INSERT for group_members)
alter table public.saves enable row level security;
alter table public.post_likes enable row level security;
alter table public.comment_likes enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_join_requests enable row level security;

-- saves (adding saves_update fixes ON CONFLICT DO UPDATE 42501!)
drop policy if exists saves_select on public.saves;
create policy saves_select on public.saves for select to authenticated
  using (user_id = auth.uid());

drop policy if exists saves_insert on public.saves;
create policy saves_insert on public.saves for insert to authenticated
  with check (user_id = auth.uid());

drop policy if exists saves_update on public.saves;
create policy saves_update on public.saves for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

drop policy if exists saves_delete on public.saves;
create policy saves_delete on public.saves for delete to authenticated
  using (user_id = auth.uid());

-- post_likes (add UPDATE policy for upsert safety)
drop policy if exists post_likes_update on public.post_likes;
create policy post_likes_update on public.post_likes for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- comment_likes (add UPDATE policy for upsert safety)
drop policy if exists comment_likes_update on public.comment_likes;
create policy comment_likes_update on public.comment_likes for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- groups
drop policy if exists groups_select on public.groups;
create policy groups_select on public.groups for select to authenticated
  using (is_private = false or public.is_group_member(id) or owner_id = auth.uid() or public.is_admin());

drop policy if exists groups_insert on public.groups;
create policy groups_insert on public.groups for insert to authenticated
  with check (owner_id = auth.uid());

drop policy if exists groups_update on public.groups;
create policy groups_update on public.groups for update to authenticated
  using (owner_id = auth.uid() or public.is_group_admin(id))
  with check (owner_id = auth.uid() or public.is_group_admin(id));

drop policy if exists groups_delete on public.groups;
create policy groups_delete on public.groups for delete to authenticated
  using (owner_id = auth.uid() or public.is_admin());

-- group_members (adding INSERT & UPDATE fixes missing owner/member rows!)
drop policy if exists group_members_select on public.group_members;
create policy group_members_select on public.group_members for select to authenticated
  using (
    user_id = auth.uid()
    or exists (select 1 from public.groups g where g.id = group_id and (g.is_private = false or g.owner_id = auth.uid()))
    or public.is_group_member(group_id)
    or public.is_admin()
  );

drop policy if exists group_members_insert on public.group_members;
create policy group_members_insert on public.group_members for insert to authenticated
  with check (
    (
      user_id = auth.uid()
      and role = 'owner'
      and exists (select 1 from public.groups g where g.id = group_id and g.owner_id = auth.uid())
    )
    or (
      user_id = auth.uid()
      and role = 'member'
      and exists (select 1 from public.groups g where g.id = group_id and g.is_private = false)
    )
    or public.is_group_admin(group_id)
  );

drop policy if exists group_members_update on public.group_members;
create policy group_members_update on public.group_members for update to authenticated
  using (
    public.is_group_admin(group_id)
    or (
      user_id = auth.uid()
      and exists (select 1 from public.groups g where g.id = group_id and g.owner_id = auth.uid())
    )
  )
  with check (
    public.is_group_admin(group_id)
    or (
      user_id = auth.uid()
      and role = 'owner'
      and exists (select 1 from public.groups g where g.id = group_id and g.owner_id = auth.uid())
    )
  );

drop policy if exists group_members_delete on public.group_members;
create policy group_members_delete on public.group_members for delete to authenticated
  using (user_id = auth.uid() or public.is_group_admin(group_id) or public.is_admin());

-- group_join_requests
drop policy if exists group_requests_select on public.group_join_requests;
create policy group_requests_select on public.group_join_requests for select to authenticated
  using (user_id = auth.uid() or public.is_group_admin(group_id) or public.is_admin());

drop policy if exists group_requests_insert on public.group_join_requests;
create policy group_requests_insert on public.group_join_requests for insert to authenticated
  with check (user_id = auth.uid() and status = 'pending');

drop policy if exists group_requests_update on public.group_join_requests;
create policy group_requests_update on public.group_join_requests for update to authenticated
  using (public.is_group_admin(group_id) or (user_id = auth.uid() and status = 'pending'))
  with check (public.is_group_admin(group_id) or (user_id = auth.uid() and status = 'pending'));

-- Ensure group owners can always post in their own groups even before backfill
drop policy if exists posts_insert on public.posts;
create policy posts_insert on public.posts for insert to authenticated
  with check (
    author_id = auth.uid()
    and (
      group_id is null
      or public.is_group_member(group_id)
      or exists (select 1 from public.groups g where g.id = group_id and g.owner_id = auth.uid())
    )
  );

-- 6. Grants
grant usage on schema public to authenticated;
grant select, insert, update, delete on public.saves, public.post_likes, public.comment_likes,
  public.groups, public.group_members, public.group_join_requests to authenticated;
grant select on public.posts_feed to authenticated;

grant execute on function public.create_group(text, text, boolean, text) to authenticated;
grant execute on function public.join_group(uuid) to authenticated;
grant execute on function public.leave_group(uuid) to authenticated;
grant execute on function public.respond_join_request(uuid, boolean) to authenticated;
grant execute on function public.remove_group_member(uuid, uuid) to authenticated;
grant execute on function public.promote_member(uuid, uuid) to authenticated;
grant execute on function public.delete_group(uuid) to authenticated;

-- 7. Data repair: backfill missing group owners & recompute counters
insert into public.group_members (group_id, user_id, role)
select g.id, g.owner_id, 'owner'
from public.groups g
where not exists (
  select 1 from public.group_members gm
  where gm.group_id = g.id and gm.user_id = g.owner_id
)
on conflict (group_id, user_id) do update set role = 'owner';

update public.groups g
set member_count = (
  select count(*) from public.group_members gm where gm.group_id = g.id
);

update public.posts p
set save_count = (
  select count(*) from public.saves s where s.post_id = p.id
);

-- 8. Refresh PostgREST schema cache immediately
notify pgrst, 'reload schema';
