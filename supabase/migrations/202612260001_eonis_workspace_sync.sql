-- EONIS native workspace sync for travel, vehicle, saved places and feature preferences.
-- Existing normalized task, calendar, note and accounting tables remain unchanged.
create table if not exists public.eonis_workspace (
  user_id uuid primary key references auth.users(id) on delete cascade,
  data jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default timezone('utc', now()),
  constraint eonis_workspace_data_is_object check (jsonb_typeof(data) = 'object')
);

alter table public.eonis_workspace enable row level security;
drop policy if exists "Users manage their own EONIS workspace" on public.eonis_workspace;
create policy "Users manage their own EONIS workspace"
  on public.eonis_workspace for all to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

grant select, insert, update, delete on public.eonis_workspace to authenticated;
