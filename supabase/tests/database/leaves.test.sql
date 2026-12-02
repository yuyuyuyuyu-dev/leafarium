begin;
select plan(7);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', true),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', true);

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": true}';

select lives_ok(
  $$ insert into public.leaves (body) values ('My first Leaf') $$,
  'should let a Tree grow a Leaf'
);

select is(
  (select tree_id from public.leaves where body = 'My first Leaf'),
  '11111111-1111-1111-1111-111111111111'::uuid,
  'should record the Tree that grew the Leaf'
);

select throws_ok(
  $$ insert into public.leaves (tree_id, body) values ('22222222-2222-2222-2222-222222222222', 'Not mine') $$,
  '42501',
  null,
  'should not let a Tree grow a Leaf for another Tree'
);

select throws_ok(
  $$ insert into public.leaves (body, grown_at) values ('From the past', '2000-01-01') $$,
  '42501',
  null,
  'should not let a Tree choose when its Leaf grew'
);

select throws_ok(
  $$ insert into public.leaves (body) values (' ') $$,
  '23514',
  null,
  'should not let a Tree grow a blank Leaf'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ insert into public.leaves (body) values ('Who am I?') $$,
  '42501',
  null,
  'should not let a visitor without a Tree grow a Leaf'
);

select results_eq(
  $$ select body from public.leaves where tree_id = '11111111-1111-1111-1111-111111111111' $$,
  $$ values ('My first Leaf') $$,
  'should let a visitor read Leaves'
);

select * from finish();
rollback;
