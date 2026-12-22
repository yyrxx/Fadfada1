-- Keep comments and likes within the same visibility boundary as their post.
-- No separate comment/like privacy setting is needed: private-account access
-- is inherited from the post owner's accepted follower relationship.

create or replace function public.can_view_post(p uuid) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1
    from public.posts po
    where po.id = p
      and po.is_hidden = false
      and public.can_view_group(po.group_id)
      and (
        po.author_id = auth.uid()
        or (
          not public.is_blocked(auth.uid(), po.author_id)
          and (
            not exists (
              select 1 from public.profiles pr
              where pr.id = po.author_id and pr.is_private = true
            )
            or exists (
              select 1 from public.follows f
              where f.follower_id = auth.uid()
                and f.following_id = po.author_id
            )
          )
        )
      )
  );
$$;

-- Like rows must not be readable or creatable for an inaccessible post.
drop policy if exists post_likes_select on public.post_likes;
create policy post_likes_select on public.post_likes
for select to authenticated
using (public.can_view_post(post_id));

drop policy if exists post_likes_insert on public.post_likes;
create policy post_likes_insert on public.post_likes
for insert to authenticated
with check (user_id = auth.uid() and public.can_view_post(post_id));

-- Comment likes inherit visibility from the parent comment's post.
drop policy if exists comment_likes_select on public.comment_likes;
create policy comment_likes_select on public.comment_likes
for select to authenticated
using (
  exists (
    select 1 from public.comments c
    where c.id = comment_id and public.can_view_post(c.post_id)
  )
);

drop policy if exists comment_likes_insert on public.comment_likes;
create policy comment_likes_insert on public.comment_likes
for insert to authenticated
with check (
  user_id = auth.uid()
  and exists (
    select 1 from public.comments c
    where c.id = comment_id and public.can_view_post(c.post_id)
  )
);
