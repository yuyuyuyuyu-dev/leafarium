begin;
select plan(7);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'edit_arisu', 'Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'edit_mina', 'Mina');

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

update public.profiles set handle = 'edit_alice', name = 'Alice' where id = '11111111-1111-1111-1111-111111111111';

select results_eq(
  $$ select handle, name from public.profiles where id = '11111111-1111-1111-1111-111111111111' $$,
  $$ values ('edit_alice', 'Alice') $$,
  'should let a Tree edit its own handle and name'
);

select throws_ok(
  $$ update public.profiles set handle = 'EDIT_MINA' where id = '11111111-1111-1111-1111-111111111111' $$,
  '23505',
  null,
  'should not let a Tree take the handle of another Tree in any letter case'
);

select throws_ok(
  $$ update public.profiles set name = ' ' where id = '11111111-1111-1111-1111-111111111111' $$,
  '23514',
  null,
  'should not let a Tree blank its name'
);

select throws_ok(
  $$ update public.profiles set planted_at = now() where id = '11111111-1111-1111-1111-111111111111' $$,
  '42501',
  null,
  'should not let a Tree change when it was planted'
);

update public.profiles set name = 'Taken over' where id = '22222222-2222-2222-2222-222222222222';

select is(
  (select name from public.profiles where id = '22222222-2222-2222-2222-222222222222'),
  'Mina',
  'should not let a Tree edit another Tree'
);

select lives_ok(
  $$ update public.profiles set handle = 'EDIT_ALICE' where id = '11111111-1111-1111-1111-111111111111' $$,
  'should let a Tree change only the letter case of its handle'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ update public.profiles set name = 'Taken over' where id = '11111111-1111-1111-1111-111111111111' $$,
  '42501',
  null,
  'should not let a visitor without a session edit a Tree'
);

select * from finish();
rollback;
