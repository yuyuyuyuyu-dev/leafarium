alter table public.leaves
  add column replied_leaf_id uuid references public.leaves (id) on delete set null;

create index leaves_replied_leaf_id_grown_at_idx on public.leaves (replied_leaf_id, grown_at desc);

grant insert (replied_leaf_id) on public.leaves to authenticated;

create policy "Only Trees with a profile grow replies"
  on public.leaves as restrictive for insert
  to authenticated
  with check (
    replied_leaf_id is null
    or exists (
      select 1
      from public.profiles
      where public.profiles.id = (select auth.uid())
    )
  );

create or replace view public.followed_leaves
with (security_invoker = true)
as
  select public.leaves.id, public.leaves.tree_id, public.leaves.body, public.leaves.grown_at
  from public.leaves
  join public.follows on public.follows.followed_id = public.leaves.tree_id
  where public.follows.follower_id = (select auth.uid())
    and public.leaves.replied_leaf_id is null;
