create view public.followed_leaves
with (security_invoker = true)
as
  select public.leaves.*
  from public.leaves
  join public.follows on public.follows.followed_id = public.leaves.tree_id
  where public.follows.follower_id = (select auth.uid());

revoke all on public.followed_leaves from anon, authenticated;
grant select on public.followed_leaves to authenticated;
