create table public.profiles (
  id uuid primary key default auth.uid() references auth.users (id) on delete cascade,
  handle text not null check (handle ~ '^[A-Za-z0-9_]{1,30}$'),
  name text not null check (btrim(name) <> '' and char_length(name) <= 50),
  planted_at timestamptz not null default now()
);

create unique index profiles_handle_key on public.profiles (lower(handle));

alter table public.profiles enable row level security;

revoke all on public.profiles from anon, authenticated;
grant select on public.profiles to anon, authenticated;
grant insert (handle, name) on public.profiles to authenticated;

create policy "Anyone can read profiles"
  on public.profiles for select
  to anon, authenticated
  using (true);

create policy "Trees with an account create only their own profile"
  on public.profiles for insert
  to authenticated
  with check (
    id = (select auth.uid())
    and not coalesce(((select auth.jwt()) ->> 'is_anonymous')::boolean, false)
  );
