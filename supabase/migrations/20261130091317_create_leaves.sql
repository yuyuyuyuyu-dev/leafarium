create table public.leaves (
  id uuid primary key default gen_random_uuid(),
  tree_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  body text not null check (btrim(body) <> ''),
  grown_at timestamptz not null default now()
);

create index leaves_tree_id_grown_at_idx on public.leaves (tree_id, grown_at desc);

alter table public.leaves enable row level security;

revoke all on public.leaves from anon, authenticated;
grant select on public.leaves to anon, authenticated;
grant insert (body) on public.leaves to authenticated;

create policy "Anyone can read Leaves"
  on public.leaves for select
  to anon, authenticated
  using (true);

create policy "Trees grow only their own Leaves"
  on public.leaves for insert
  to authenticated
  with check (tree_id = (select auth.uid()));
