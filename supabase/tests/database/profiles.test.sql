begin;
select plan(8);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', true);

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select lives_ok(
  $$ insert into public.profiles (handle, name) values ('arisu', 'Arisu') $$,
  'should let a Tree with an account create its profile'
);

select is(
  (select id from public.profiles where handle = 'arisu'),
  '11111111-1111-1111-1111-111111111111'::uuid,
  'should record the Tree that created the profile'
);

select throws_ok(
  $$ insert into public.profiles (id, handle, name) values ('22222222-2222-2222-2222-222222222222', 'other', 'Other') $$,
  '42501',
  null,
  'should not let a Tree create a profile for another Tree'
);

set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';

select throws_ok(
  $$ insert into public.profiles (handle, name) values ('ARISU', 'Copycat') $$,
  '23505',
  null,
  'should not let two Trees share a handle in any letter case'
);

select throws_ok(
  $$ insert into public.profiles (handle, name) values ('not a handle', 'Spaced') $$,
  '23514',
  null,
  'should not accept a handle with characters other than letters, digits, and underscores'
);

select throws_ok(
  $$ insert into public.profiles (handle, name) values ('blank', ' ') $$,
  '23514',
  null,
  'should not accept a blank name'
);

set local request.jwt.claims = '{"sub": "33333333-3333-3333-3333-333333333333", "role": "authenticated", "is_anonymous": true}';

select throws_ok(
  $$ insert into public.profiles (handle, name) values ('guest', 'Guest') $$,
  '42501',
  null,
  'should not let a Tree without an account create a profile'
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
