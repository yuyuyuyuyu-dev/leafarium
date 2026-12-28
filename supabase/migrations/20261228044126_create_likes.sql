create table public.likes (
  tree_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  leaf_id uuid not null references public.leaves (id) on delete cascade,
  liked_at timestamptz not null default now(),
  primary key (tree_id, leaf_id)
);

create index likes_tree_id_liked_at_idx on public.likes (tree_id, liked_at desc);
create index likes_leaf_id_idx on public.likes (leaf_id);

alter table public.likes enable row level security;

revoke all on public.likes from anon, authenticated;
grant select on public.likes to anon, authenticated;
grant insert (leaf_id) on public.likes to authenticated;
grant delete on public.likes to authenticated;

create policy "Anyone can read likes"
  on public.likes for select
  to anon, authenticated
  using (true);

create policy "Trees like only as themselves"
  on public.likes for insert
  to authenticated
  with check (tree_id = (select auth.uid()));

create policy "Trees take back only their own likes"
  on public.likes for delete
  to authenticated
  using (tree_id = (select auth.uid()));
