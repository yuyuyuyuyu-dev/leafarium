begin;
select plan(9);

insert into auth.users (id, aud, role, email, email_confirmed_at, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', 'confirmed@leafarium.test', now(), false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', 'pending@leafarium.test', null, false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', 'treeless@leafarium.test', now(), false);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'checked_arisu', 'Arisu');

set local role service_role;

select ok(
  public.account_exists('confirmed@leafarium.test'),
  'should find an account whose email is confirmed'
);

select ok(
  public.account_exists('CONFIRMED@leafarium.test'),
  'should find an account in any letter case'
);

select ok(
  not public.account_exists('pending@leafarium.test'),
  'should not count an email that was never confirmed as an account'
);

select ok(
  not public.account_exists('treeless@leafarium.test'),
  'should not count an account without a Tree as an account'
);

select ok(
  not public.account_exists('nobody@leafarium.test'),
  'should not find an account for an unknown email'
);

select ok(
  not public.handle_is_free('CHECKED_ARISU'),
  'should not offer a handle taken in any letter case'
);

select ok(
  public.handle_is_free('checked_mina'),
  'should offer a handle nobody has'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ select public.account_exists('confirmed@leafarium.test') $$,
  '42501',
  null,
  'should not let a visitor ask whether an email has an account'
);

select throws_ok(
  $$ select email from auth.users $$,
  '42501',
  null,
  'should not let a visitor read emails'
);

select * from finish();
rollback;
