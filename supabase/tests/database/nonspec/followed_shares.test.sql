begin;
select plan(4);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', false);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'sharing_arisu', 'Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'sharing_mina', 'Mina'),
  ('33333333-3333-3333-3333-333333333333', 'sharing_sora', 'Sora');

insert into public.leaves (id, tree_id, body) values
  ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '33333333-3333-3333-3333-333333333333', 'Grown by Sora'),
  ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '22222222-2222-2222-2222-222222222222', 'Grown by Mina');

insert into public.shares (tree_id, leaf_id) values
  ('22222222-2222-2222-2222-222222222222', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'),
  ('33333333-3333-3333-3333-333333333333', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb');

insert into public.follows (follower_id, followed_id) values
  ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222'),
  ('22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333');

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select results_eq(
  $$ select tree_id, leaf_id from public.followed_shares $$,
  $$ values ('22222222-2222-2222-2222-222222222222'::uuid, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'::uuid) $$,
  'should give a Tree only the shares of the Trees it follows'
);

delete from public.follows where followed_id = '22222222-2222-2222-2222-222222222222';

select is_empty(
  $$ select leaf_id from public.followed_shares $$,
  'should stop giving the shares of a Tree after it is unfollowed'
);

select throws_ok(
  $$ insert into public.followed_shares (leaf_id) values ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb') $$,
  null,
  null,
  'should not let a Tree share a Leaf through the followed shares'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ select leaf_id from public.followed_shares $$,
  '42501',
  null,
  'should not give followed shares to a visitor without a session'
);

select * from finish();
rollback;
