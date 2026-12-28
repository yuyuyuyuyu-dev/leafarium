begin;
select plan(8);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', true);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'shares_arisu', 'Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'shares_mina', 'Mina');

insert into public.leaves (id, tree_id, body) values
  ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '22222222-2222-2222-2222-222222222222', 'Grown by Mina');

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select lives_ok(
  $$ insert into public.shares (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  'should let a Tree share a Leaf'
);

select lives_ok(
  $$ insert into public.shares (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') on conflict (tree_id, leaf_id) do nothing $$,
  'should accept sharing the same Leaf again'
);

select throws_ok(
  $$ insert into public.shares (tree_id, leaf_id) values ('22222222-2222-2222-2222-222222222222', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  '42501',
  null,
  'should not let a Tree share in the name of another Tree'
);

set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';
delete from public.shares where tree_id = '11111111-1111-1111-1111-111111111111';

select is(
  (select count(*) from public.shares where tree_id = '11111111-1111-1111-1111-111111111111'),
  1::bigint,
  'should not let a Tree take back the share of another Tree'
);

set local request.jwt.claims = '{"sub": "33333333-3333-3333-3333-333333333333", "role": "authenticated", "is_anonymous": true}';

select throws_ok(
  $$ insert into public.shares (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  '23503',
  null,
  'should not let a guest share a Leaf'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ insert into public.shares (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  '42501',
  null,
  'should not let a visitor without a session share a Leaf'
);

select is(
  (select count(*) from public.shares where leaf_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'),
  1::bigint,
  'should let a visitor see who shares a Leaf'
);

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';
delete from public.shares where leaf_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

select is(
  (select count(*) from public.shares where tree_id = '11111111-1111-1111-1111-111111111111'),
  0::bigint,
  'should let a Tree take back its share'
);

select * from finish();
rollback;
