begin;
select plan(6);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false);

select lives_ok(
  $$ insert into public.profiles (id, handle, name) values ('11111111-1111-1111-1111-111111111111', 'arisu', 'Arisu') $$,
  'should accept a Tree with a valid handle and name'
);

select throws_ok(
  $$ insert into public.profiles (id, handle, name) values ('22222222-2222-2222-2222-222222222222', 'ARISU', 'Copycat') $$,
  '23505',
  null,
  'should not let two Trees share a handle in any letter case'
);

select throws_ok(
  $$ insert into public.profiles (id, handle, name) values ('22222222-2222-2222-2222-222222222222', 'not a handle', 'Spaced') $$,
  '23514',
  null,
  'should not accept a handle with characters other than letters, digits, and underscores'
);

select throws_ok(
  $$ insert into public.profiles (id, handle, name) values ('22222222-2222-2222-2222-222222222222', 'blank', ' ') $$,
  '23514',
  null,
  'should not accept a blank name'
);

set local role authenticated;
set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';

select throws_ok(
  $$ insert into public.profiles (id, handle, name) values ('22222222-2222-2222-2222-222222222222', 'mina', 'Mina') $$,
  '42501',
  null,
  'should leave creating a Tree to account creation'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select results_eq(
  $$ select name from public.profiles where handle = 'arisu' $$,
  $$ values ('Arisu') $$,
  'should let a visitor read profiles'
);

select * from finish();
rollback;
