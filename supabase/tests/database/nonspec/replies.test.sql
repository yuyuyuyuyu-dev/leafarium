begin;
select plan(8);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', true);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'replies_arisu', 'Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'replies_mina', 'Mina');

insert into public.leaves (id, tree_id, body) values
  ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '22222222-2222-2222-2222-222222222222', 'Grown by Mina');

insert into public.follows (follower_id, followed_id) values
  ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111');

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select lives_ok(
  $$ insert into public.leaves (body, replied_leaf_id) values ('Reply by Arisu', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  'should let a Tree reply to a Leaf of another Tree'
);

select throws_ok(
  $$ insert into public.leaves (tree_id, body, replied_leaf_id) values ('22222222-2222-2222-2222-222222222222', 'Not mine', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  '42501',
  null,
  'should not let a Tree reply in the name of another Tree'
);

set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';

select is_empty(
  $$ select body from public.followed_leaves $$,
  'should keep replies out of the Leaves of followed Trees'
);

set local request.jwt.claims = '{"sub": "33333333-3333-3333-3333-333333333333", "role": "authenticated", "is_anonymous": true}';

select throws_ok(
  $$ insert into public.leaves (body, replied_leaf_id) values ('Reply by a guest', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  '42501',
  null,
  'should not let a guest reply to a Leaf'
);

select lives_ok(
  $$ insert into public.leaves (body) values ('Grown by a guest') $$,
  'should still let a guest grow a Leaf'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ insert into public.leaves (body, replied_leaf_id) values ('Who am I?', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  '42501',
  null,
  'should not let a visitor without a session reply to a Leaf'
);

select results_eq(
  $$ select body from public.leaves where replied_leaf_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa' $$,
  $$ values ('Reply by Arisu') $$,
  'should let a visitor read the replies to a Leaf'
);

reset role;
delete from auth.users where id = '22222222-2222-2222-2222-222222222222';

select is(
  (select count(*) from public.leaves where body = 'Reply by Arisu' and replied_leaf_id is null),
  1::bigint,
  'should keep a reply after the Leaf it replies to is gone'
);

select * from finish();
rollback;
