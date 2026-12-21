-- Optional idempotent migration for Poll Votes and Direct Messages.
-- Does not alter existing tables or auth configuration.

-- 1) Poll votes (polls themselves are encoded cleanly inside posts.content)
create table if not exists public.poll_votes (
  post_id uuid not null references public.posts(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  option_index int not null check (option_index >= 0 and option_index < 10),
  created_at timestamptz not null default now(),
  primary key (post_id, user_id)
);

create index if not exists idx_poll_votes_post on public.poll_votes(post_id);

alter table public.poll_votes enable row level security;

drop policy if exists "poll_votes_select_auth" on public.poll_votes;
create policy "poll_votes_select_auth"
  on public.poll_votes for select
  to authenticated
  using (true);

drop policy if exists "poll_votes_insert_own" on public.poll_votes;
create policy "poll_votes_insert_own"
  on public.poll_votes for insert
  to authenticated
  with check (auth.uid() = user_id);

drop policy if exists "poll_votes_update_own" on public.poll_votes;
create policy "poll_votes_update_own"
  on public.poll_votes for update
  to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists "poll_votes_delete_own" on public.poll_votes;
create policy "poll_votes_delete_own"
  on public.poll_votes for delete
  to authenticated
  using (auth.uid() = user_id);

grant select, insert, update, delete on public.poll_votes to authenticated;

-- 2) Direct messages
create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  sender_id uuid not null references public.profiles(id) on delete cascade,
  receiver_id uuid not null references public.profiles(id) on delete cascade,
  content text not null check (char_length(content) between 1 and 2000),
  is_read boolean not null default false,
  created_at timestamptz not null default now(),
  check (sender_id <> receiver_id)
);

create index if not exists idx_messages_sender_created on public.messages(sender_id, created_at desc);
create index if not exists idx_messages_receiver_created on public.messages(receiver_id, created_at desc);
create index if not exists idx_messages_receiver_unread on public.messages(receiver_id, is_read) where is_read = false;

alter table public.messages enable row level security;

drop policy if exists "messages_select_participant" on public.messages;
create policy "messages_select_participant"
  on public.messages for select
  to authenticated
  using (auth.uid() = sender_id or auth.uid() = receiver_id);

drop policy if exists "messages_insert_sender" on public.messages;
create policy "messages_insert_sender"
  on public.messages for insert
  to authenticated
  with check (
    auth.uid() = sender_id
    and not exists (
      select 1 from public.blocks b
      where (b.blocker_id = sender_id and b.blocked_id = receiver_id)
         or (b.blocker_id = receiver_id and b.blocked_id = sender_id)
    )
  );

drop policy if exists "messages_update_receiver_read" on public.messages;
create policy "messages_update_receiver_read"
  on public.messages for update
  to authenticated
  using (auth.uid() = receiver_id)
  with check (auth.uid() = receiver_id);

drop policy if exists "messages_delete_sender" on public.messages;
create policy "messages_delete_sender"
  on public.messages for delete
  to authenticated
  using (auth.uid() = sender_id);

grant select, insert, update, delete on public.messages to authenticated;
