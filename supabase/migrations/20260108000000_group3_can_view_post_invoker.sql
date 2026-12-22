-- Let the caller's posts RLS policy enforce private-account and block rules.
-- This helper only adds the hidden-post and group-visibility checks.
create or replace function public.can_view_post(p uuid) returns boolean
language sql stable security invoker set search_path = public as $$
  select exists (
    select 1
    from public.posts po
    where po.id = p
      and po.is_hidden = false
      and public.can_view_group(po.group_id)
  );
$$;
