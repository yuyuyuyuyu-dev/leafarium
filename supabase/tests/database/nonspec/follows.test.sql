begin;
select plan(9);

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', true);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'follows_arisu', 'Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'follows_mina', 'Mina');

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select lives_ok(
  $$ insert into public.follows (followed_id) values ('22222222-2222-2222-2222-222222222222') $$,
  'should let a Tree follow another Tree'
);

select lives_ok(
  $$ insert into public.follows (followed_id) values ('22222222-2222-2222-2222-222222222222') on conflict (follower_id, followed_id) do nothing $$,
  'should accept following the same Tree again'
);

select throws_ok(
  $$ insert into public.follows (followed_id) values ('11111111-1111-1111-1111-111111111111') $$,
  '23514',
  null,
  'should not let a Tree follow itself'
);

select throws_ok(
  $$ insert into public.follows (follower_id, followed_id) values ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111') $$,
  '42501',
  null,
  'should not let a Tree follow in the name of another Tree'
);

set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';
delete from public.follows where follower_id = '11111111-1111-1111-1111-111111111111';

select is(
  (select count(*) from public.follows where follower_id = '11111111-1111-1111-1111-111111111111'),
  1::bigint,
  'should not let a Tree end the follow of another Tree'
);

set local request.jwt.claims = '{"sub": "33333333-3333-3333-3333-333333333333", "role": "authenticated", "is_anonymous": true}';

select throws_ok(
  $$ insert into public.follows (followed_id) values ('22222222-2222-2222-2222-222222222222') $$,
  '23503',
  null,
  'should not let a guest follow a Tree'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ insert into public.follows (followed_id) values ('22222222-2222-2222-2222-222222222222') $$,
  '42501',
  null,
  'should not let a visitor without a session follow a Tree'
);

select is(
  (select count(*) from public.follows where followed_id = '22222222-2222-2222-2222-222222222222'),
  1::bigint,
  'should let a visitor see who follows a Tree'
);

set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';
delete from public.follows where followed_id = '22222222-2222-2222-2222-222222222222';

select is(
  (select count(*) from public.follows where follower_id = '11111111-1111-1111-1111-111111111111'),
  0::bigint,
  'should let a Tree unfollow'
);

select * from finish();
rollback;
