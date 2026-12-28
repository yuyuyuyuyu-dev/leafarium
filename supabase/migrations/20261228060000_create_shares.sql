create table public.shares (
  tree_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  leaf_id uuid not null references public.leaves (id) on delete cascade,
  shared_at timestamptz not null default now(),
  primary key (tree_id, leaf_id)
);

create index shares_tree_id_shared_at_idx on public.shares (tree_id, shared_at desc);
create index shares_leaf_id_idx on public.shares (leaf_id);

alter table public.shares enable row level security;

revoke all on public.shares from anon, authenticated;
grant select on public.shares to anon, authenticated;
grant insert (leaf_id) on public.shares to authenticated;
grant delete on public.shares to authenticated;

create policy "Anyone can read shares"
  on public.shares for select
  to anon, authenticated
  using (true);

create policy "Trees share only as themselves"
  on public.shares for insert
  to authenticated
  with check (tree_id = (select auth.uid()));

create policy "Trees take back only their own shares"
  on public.shares for delete
  to authenticated
  using (tree_id = (select auth.uid()));

create view public.followed_shares
with (security_invoker = true)
as
  select public.shares.*
  from public.shares
  join public.follows on public.follows.followed_id = public.shares.tree_id
  where public.follows.follower_id = (select auth.uid());

revoke all on public.followed_shares from anon, authenticated;
grant select on public.followed_shares to authenticated;
