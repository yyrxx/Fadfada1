-- Privacy, private-account follow requests, and message permissions.
-- Apply after 20260103000000_polls_and_messages.sql.

alter table public.profiles
  add column if not exists is_private boolean not null default false,
  add column if not exists message_privacy text not null default 'everyone';

alter table public.profiles
  drop constraint if exists profiles_message_privacy_check;
alter table public.profiles
  add constraint profiles_message_privacy_check
  check (message_privacy in ('everyone', 'followers', 'following'));

create table if not exists public.follow_requests (
  follower_id uuid not null references public.profiles(id) on delete cascade,
  following_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'pending'
    check (status in ('pending', 'accepted', 'rejected')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (follower_id, following_id),
  constraint follow_request_not_self check (follower_id <> following_id)
);

create index if not exists idx_follow_requests_owner_status
  on public.follow_requests(following_id, status, created_at desc);

alter table public.follow_requests enable row level security;

drop policy if exists follow_requests_select_participants on public.follow_requests;
create policy follow_requests_select_participants
  on public.follow_requests for select to authenticated
  using (follower_id = auth.uid() or following_id = auth.uid());

drop policy if exists follow_requests_update_owner on public.follow_requests;
create policy follow_requests_update_owner
  on public.follow_requests for update to authenticated
  using (following_id = auth.uid()) with check (following_id = auth.uid());

drop policy if exists follow_requests_delete_follower on public.follow_requests;
create policy follow_requests_delete_follower
  on public.follow_requests for delete to authenticated
  using (follower_id = auth.uid());

grant select, update, delete on public.follow_requests to authenticated;

create or replace function public.request_follow(p_user_id uuid)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
  uid uuid := auth.uid();
  private_target boolean;
begin
  if uid is null then raise exception 'auth required' using errcode = '42501'; end if;
  if uid = p_user_id then raise exception 'cannot follow yourself'; end if;
  if not exists (select 1 from public.profiles where id = p_user_id) then
    raise exception 'profile not found';
  end if;
  if public.is_blocked(uid, p_user_id) then
    raise exception 'blocked' using errcode = '42501';
  end if;

  select is_private into private_target
  from public.profiles where id = p_user_id;

  if private_target then
    insert into public.follow_requests(follower_id, following_id, status, created_at, updated_at)
    values (uid, p_user_id, 'pending', now(), now())
    on conflict (follower_id, following_id)
    do update set status = 'pending', created_at = now(), updated_at = now()
      where public.follow_requests.status <> 'accepted';
    return 'pending';
  end if;

  insert into public.follows(follower_id, following_id)
  values (uid, p_user_id)
  on conflict do nothing;
  return 'following';
end;
$$;

create or replace function public.respond_follow_request(p_follower_id uuid, p_accept boolean)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then raise exception 'auth required' using errcode = '42501'; end if;

  update public.follow_requests
  set status = case when p_accept then 'accepted' else 'rejected' end,
      updated_at = now()
  where follower_id = p_follower_id
    and following_id = uid
    and status = 'pending';

  if not found then raise exception 'pending request not found'; end if;

  if p_accept then
    insert into public.follows(follower_id, following_id)
    values (p_follower_id, uid)
    on conflict do nothing;
    return 'accepted';
  end if;
  return 'rejected';
end;
$$;

grant execute on function public.request_follow(uuid) to authenticated;
grant execute on function public.respond_follow_request(uuid, boolean) to authenticated;

-- Profiles are visible only when public, owned by the viewer, or followed
-- through an accepted follow row.
drop policy if exists profiles_select on public.profiles;
create policy profiles_select on public.profiles for select to authenticated
using (
  id = auth.uid()
  or not is_private
  or exists (
    select 1 from public.follows f
    where f.follower_id = auth.uid() and f.following_id = profiles.id
  )
  or public.is_admin()
);

-- A private account's posts are visible only to accepted followers.
drop policy if exists posts_select on public.posts;
create policy posts_select on public.posts for select to authenticated
using (
  public.can_view_group(group_id)
  and (
    author_id = auth.uid()
    or public.is_admin()
    or (
      not public.is_blocked(auth.uid(), author_id)
      and (
        not exists (select 1 from public.profiles pr where pr.id = author_id and pr.is_private)
        or exists (
          select 1 from public.follows f
          where f.follower_id = auth.uid() and f.following_id = author_id
        )
      )
    )
  )
);

-- Stories follow the same private-account visibility rule.
drop policy if exists stories_select on public.stories;
create policy stories_select on public.stories for select to authenticated
using (
  author_id = auth.uid()
  or public.is_admin()
  or (
    expires_at > now()
    and not public.is_blocked(auth.uid(), author_id)
    and (
      not exists (select 1 from public.profiles pr where pr.id = author_id and pr.is_private)
      or exists (
        select 1 from public.follows f
        where f.follower_id = auth.uid() and f.following_id = author_id
      )
    )
  )
);

-- Prevent bypassing requests by inserting directly into follows.
drop policy if exists follows_insert on public.follows;
create policy follows_insert on public.follows for insert to authenticated
with check (
  follower_id = auth.uid()
  and not exists (
    select 1 from public.profiles pr
    where pr.id = following_id and pr.is_private
  )
);

-- Direct messages must satisfy the receiver's preference and private-account rule.
drop policy if exists messages_insert_sender on public.messages;
create policy messages_insert_sender on public.messages for insert to authenticated
with check (
  sender_id = auth.uid()
  and not public.is_blocked(sender_id, receiver_id)
  and exists (
    select 1 from public.profiles receiver
    where receiver.id = receiver_id
      and (
        not receiver.is_private
        or exists (
          select 1 from public.follows f
          where f.follower_id = sender_id and f.following_id = receiver_id
        )
      )
      and (
        receiver.message_privacy = 'everyone'
        or (receiver.message_privacy = 'followers' and exists (
          select 1 from public.follows f
          where f.follower_id = sender_id and f.following_id = receiver_id
        ))
        or (receiver.message_privacy = 'following' and exists (
          select 1 from public.follows f
          where f.follower_id = receiver_id and f.following_id = sender_id
        ))
      )
  )
);

-- A minimal preview lets a visitor identify a private account and send a
-- follow request. It deliberately returns no bio, media, counts, or activity.
create or replace function public.private_profile_preview(p_user_id uuid)
returns jsonb
language sql
stable
security definer
set search_path = public
as $$
  select jsonb_build_object(
    'id', p.id,
    'username', p.username,
    'display_name', p.display_name,
    'is_private', true,
    'message_privacy', p.message_privacy
  )
  from public.profiles p
  where p.id = p_user_id and p.is_private = true;
$$;
grant execute on function public.private_profile_preview(uuid) to authenticated;

