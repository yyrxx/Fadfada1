-- Presence privacy preferences and server-maintained presence timestamps.
alter table public.profiles
  add column if not exists show_online_status boolean not null default true,
  add column if not exists last_seen_visibility text not null default 'everyone';

alter table public.profiles
  drop constraint if exists profiles_last_seen_visibility_check;
alter table public.profiles
  add constraint profiles_last_seen_visibility_check
  check (last_seen_visibility in ('everyone', 'followers', 'none'));

create table if not exists public.user_presence (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  is_online boolean not null default false,
  last_seen_at timestamptz not null default now()
);

alter table public.user_presence enable row level security;
revoke all on public.user_presence from anon, authenticated;

create or replace function public.set_my_presence(p_is_online boolean)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'Not authenticated';
  end if;

  insert into public.user_presence(user_id, is_online, last_seen_at)
  values (auth.uid(), coalesce(p_is_online, false), now())
  on conflict (user_id) do update
    set is_online = excluded.is_online,
        last_seen_at = case when excluded.is_online then public.user_presence.last_seen_at else now() end;
end;
$$;

revoke all on function public.set_my_presence(boolean) from public, anon;
grant execute on function public.set_my_presence(boolean) to authenticated;

create or replace function public.get_user_presence(p_user_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_show_online boolean;
  v_visibility text;
  v_is_online boolean;
  v_last_seen timestamptz;
  v_viewer uuid := auth.uid();
  v_is_follower boolean := false;
begin
  if v_viewer is null then
    return jsonb_build_object('is_online', false, 'last_seen_at', null);
  end if;

  select p.show_online_status, p.last_seen_visibility
    into v_show_online, v_visibility
  from public.profiles p where p.id = p_user_id;

  if not found then
    return jsonb_build_object('is_online', false, 'last_seen_at', null);
  end if;

  if v_viewer = p_user_id then
    v_is_follower := true;
  else
    select exists (
      select 1 from public.follows f
      where f.follower_id = v_viewer and f.following_id = p_user_id
    ) into v_is_follower;
  end if;

  select up.is_online, up.last_seen_at
    into v_is_online, v_last_seen
  from public.user_presence up where up.user_id = p_user_id;

  return jsonb_build_object(
    'is_online', coalesce(v_show_online, true) and coalesce(v_is_online, false),
    'last_seen_at', case
      when v_viewer = p_user_id then v_last_seen
      when v_visibility = 'everyone' then v_last_seen
      when v_visibility = 'followers' and v_is_follower then v_last_seen
      else null
    end
  );
end;
$$;

revoke all on function public.get_user_presence(uuid) from public, anon;
grant execute on function public.get_user_presence(uuid) to authenticated;
