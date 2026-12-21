-- Story reactions support for Fadfada (idempotent migration).
-- Run this in Supabase SQL Editor if your project was initialized before story reactions were added.

create table if not exists public.story_reactions (
  story_id   uuid not null references public.stories (id) on delete cascade,
  user_id    uuid not null references public.profiles (id) on delete cascade,
  emoji      text not null check (char_length(emoji) between 1 and 8),
  created_at timestamptz not null default now(),
  primary key (story_id, user_id)
);

alter table public.story_reactions enable row level security;

drop policy if exists story_reactions_select on public.story_reactions;
create policy story_reactions_select on public.story_reactions for select to authenticated
  using (
    user_id = auth.uid()
    or exists (select 1 from public.stories s where s.id = story_id and s.author_id = auth.uid())
  );

drop policy if exists story_reactions_upsert on public.story_reactions;
create policy story_reactions_upsert on public.story_reactions for insert to authenticated
  with check (user_id = auth.uid());

drop policy if exists story_reactions_update on public.story_reactions;
create policy story_reactions_update on public.story_reactions for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

drop policy if exists story_reactions_delete on public.story_reactions;
create policy story_reactions_delete on public.story_reactions for delete to authenticated
  using (user_id = auth.uid());

grant select, insert, update, delete on public.story_reactions to authenticated;
