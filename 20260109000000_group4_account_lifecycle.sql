-- Fadfada - Group 4: account lifecycle and automatic story expiry cleanup.
-- Existing delete-account OTP flow is retained; this migration locks its
-- privileged database RPC to service_role and installs the story cleanup scheduler.

create index if not exists stories_expires_at_cleanup_idx
  on public.stories (expires_at);

-- Username availability is checked server-side so private profiles do not
-- bypass the UI check through profile RLS. The unique citext constraint remains
-- the final protection against concurrent claims.
create or replace function public.is_username_available(p_username text)
returns boolean
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode = '42501';
  end if;

  if coalesce(btrim(p_username), '') !~ '^[A-Za-z0-9_]{3,24}$' then
    return false;
  end if;

  return not exists (
    select 1
    from public.profiles p
    where p.username = btrim(p_username)
      and p.id <> auth.uid()
  );
end;
$$;

revoke all on function public.is_username_available(text) from public, anon;
grant execute on function public.is_username_available(text) to authenticated;

-- Server-only account deletion transaction. The Edge Function calls this
-- only after validating the signed-in user and their email OTP.
create or replace function public.delete_account_for_user(p_user_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  deleted_users integer;
begin
  if p_user_id is null then
    raise exception 'User ID is required';
  end if;

  delete from public.profiles
  where id = p_user_id;

  delete from auth.users
  where id = p_user_id;

  get diagnostics deleted_users = row_count;

  if deleted_users <> 1 then
    raise exception 'Account not found';
  end if;
end;
$$;

revoke all on function public.delete_account_for_user(uuid) from public, anon, authenticated;
grant execute on function public.delete_account_for_user(uuid) to service_role;

-- Keep the cron authorization hash outside exposed schemas.
create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

create table if not exists private.maintenance_secrets (
  name text primary key,
  secret_hash bytea not null,
  created_at timestamptz not null default now()
);
revoke all on table private.maintenance_secrets from public, anon, authenticated;

-- Generate a high-entropy secret once. Plaintext is stored only in Vault;
-- the Edge Function checks it against this SHA-256 hash via a narrow RPC.
do $$
declare
  generated_secret text;
begin
  if not exists (
    select 1 from vault.secrets
    where name = 'fadfada_story_cleanup_secret'
  ) then
    generated_secret := encode(extensions.gen_random_bytes(32), 'hex');

    insert into private.maintenance_secrets(name, secret_hash)
    values (
      'fadfada_story_cleanup_secret',
      extensions.digest(convert_to(generated_secret, 'UTF8'), 'sha256')
    )
    on conflict (name) do nothing;

    perform vault.create_secret(
      generated_secret,
      'fadfada_story_cleanup_secret',
      'Authentication secret for the scheduled expired-story cleanup Edge Function'
    );
  end if;
end
$$;

create or replace function public.verify_story_cleanup_secret(p_secret text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from private.maintenance_secrets s
    where s.name = 'fadfada_story_cleanup_secret'
      and s.secret_hash = extensions.digest(
        convert_to(coalesce(p_secret, ''), 'UTF8'),
        'sha256'
      )
  );
$$;

revoke all on function public.verify_story_cleanup_secret(text) from public, authenticated, service_role;
grant execute on function public.verify_story_cleanup_secret(text) to anon;

-- Supabase's supported scheduler + asynchronous HTTP extension.
create schema if not exists extensions;
create extension if not exists pg_cron with schema pg_catalog;
create extension if not exists pg_net with schema extensions;

-- Project URL and publishable key are public client configuration, not secrets.
do $$
begin
  if not exists (select 1 from vault.secrets where name = 'fadfada_project_url') then
    perform vault.create_secret(
      'https://dkxynwxqhxxwcgnqyulj.supabase.co',
      'fadfada_project_url',
      'Fadfada Supabase project URL'
    );
  end if;

  if not exists (select 1 from vault.secrets where name = 'fadfada_publishable_key') then
    perform vault.create_secret(
      'sb_publishable_hbo_S5TSiYgVFN3T5VfnBQ_PRO2E85a',
      'fadfada_publishable_key',
      'Fadfada Supabase publishable API key'
    );
  end if;
end
$$;

-- Re-running the migration replaces the job rather than duplicating it.
do $$
declare
  existing_job_id bigint;
begin
  select jobid into existing_job_id
  from cron.job
  where jobname = 'fadfada-expired-stories-cleanup'
  limit 1;

  if existing_job_id is not null then
    perform cron.unschedule(existing_job_id);
  end if;

  perform cron.schedule(
    'fadfada-expired-stories-cleanup',
    '*/5 * * * *',
    $job$
      select net.http_post(
        url := (
          select decrypted_secret
          from vault.decrypted_secrets
          where name = 'fadfada_project_url'
        ) || '/functions/v1/cleanup-expired-stories',
        headers := jsonb_build_object(
          'Content-Type', 'application/json',
          'apikey', (
            select decrypted_secret
            from vault.decrypted_secrets
            where name = 'fadfada_publishable_key'
          ),
          'x-cron-secret', (
            select decrypted_secret
            from vault.decrypted_secrets
            where name = 'fadfada_story_cleanup_secret'
          )
        ),
        body := '{}'::jsonb,
        timeout_milliseconds := 30000
      );
    $job$
  );
end
$$;
