begin;
select plan(4);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', false);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'timeline_arisu', 'Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'timeline_mina', 'Mina'),
  ('33333333-3333-3333-3333-333333333333', 'timeline_sora', 'Sora');

insert into public.leaves (tree_id, body) values
  ('11111111-1111-1111-1111-111111111111', 'Grown by Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'Grown by Mina'),
  ('33333333-3333-3333-3333-333333333333', 'Grown by Sora');

insert into public.follows (follower_id, followed_id) values
  ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222'),
  ('22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333');

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select results_eq(
  $$ select body from public.followed_leaves $$,
  $$ values ('Grown by Mina') $$,
  'should give a Tree only the Leaves of the Trees it follows'
);

delete from public.follows where followed_id = '22222222-2222-2222-2222-222222222222';

select is_empty(
  $$ select body from public.followed_leaves $$,
  'should stop giving the Leaves of a Tree after it is unfollowed'
);

select throws_ok(
  $$ insert into public.followed_leaves (body) values ('Through the view') $$,
  null,
  null,
  'should not let a Tree grow a Leaf through the followed Leaves'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ select body from public.followed_leaves $$,
  '42501',
  null,
  'should not give followed Leaves to a visitor without a session'
);

select * from finish();
rollback;
