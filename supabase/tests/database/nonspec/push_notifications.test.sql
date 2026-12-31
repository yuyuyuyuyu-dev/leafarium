begin;
select plan(17);

delete from vault.secrets where name in ('send_push_url', 'send_push_secret');
select vault.create_secret('http://send-push.test/', 'send_push_url');
select vault.create_secret('test-secret', 'send_push_secret');

insert into auth.users (id, aud, role, is_anonymous) values
  ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', false),
  ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', false),
  ('33333333-3333-3333-3333-333333333333', 'authenticated', 'authenticated', true);

insert into public.profiles (id, handle, name) values
  ('11111111-1111-1111-1111-111111111111', 'push_arisu', 'Arisu'),
  ('22222222-2222-2222-2222-222222222222', 'push_mina', 'Mina');

insert into public.leaves (id, tree_id, body) values
  ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '22222222-2222-2222-2222-222222222222', 'Grown by Mina');

create function pg_temp.pushed_events()
returns setof text
language sql
security definer
as $$
  select convert_from(body, 'utf8')::jsonb ->> 'event'
  from net.http_request_queue
  where url = 'http://send-push.test/'
  order by id;
$$;

set local role authenticated;
set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';

select lives_ok(
  $$ insert into public.push_subscriptions (endpoint, p256dh, auth) values ('https://push.test/mina', 'mina-key', 'mina-auth') $$,
  'should let a Tree subscribe to push notifications'
);

select throws_ok(
  $$ insert into public.push_subscriptions (endpoint, p256dh, auth) values ('http://push.test/mina', 'mina-key', 'mina-auth') $$,
  '42501',
  null,
  'should refuse an endpoint without HTTPS'
);

select throws_ok(
  $$ insert into public.push_subscriptions (endpoint, tree_id, p256dh, auth) values ('https://push.test/arisu', '11111111-1111-1111-1111-111111111111', 'key', 'auth') $$,
  '42501',
  null,
  'should not let a Tree subscribe another Tree'
);

set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select is_empty(
  $$ select endpoint from public.push_subscriptions $$,
  'should hide the push subscriptions of other Trees'
);

delete from public.push_subscriptions;

select throws_ok(
  $$ select public.request_push('follow', '11111111-1111-1111-1111-111111111111', array['22222222-2222-2222-2222-222222222222'::uuid]) $$,
  '42501',
  null,
  'should not let a Tree send push notifications directly'
);

insert into public.leaves (body, replied_leaf_id) values ('Reply by Arisu', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.likes (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.likes (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') on conflict do nothing;
insert into public.shares (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.follows (followed_id) values ('22222222-2222-2222-2222-222222222222');

select results_eq(
  $$ select * from pg_temp.pushed_events() $$,
  $$ values ('reply'), ('like'), ('share'), ('follow') $$,
  'should push replies, likes, shares, and follows once to the Tree they are about'
);

reset role;

select is(
  (select convert_from(body, 'utf8')::jsonb from net.http_request_queue where url = 'http://send-push.test/' order by id offset 1 limit 1),
  '{
    "event": "like",
    "actor": {"id": "11111111-1111-1111-1111-111111111111", "name": "Arisu", "handle": "push_arisu"},
    "leaf": {"id": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", "body": "Grown by Mina"},
    "subscriptions": [{"endpoint": "https://push.test/mina", "keys": {"p256dh": "mina-key", "auth": "mina-auth"}}]
  }'::jsonb,
  'should tell who did what to which Leaf'
);

delete from net.http_request_queue where url = 'http://send-push.test/';
set local role authenticated;
set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';
insert into public.likes (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.leaves (body, replied_leaf_id) values ('Reply to myself', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.leaves (body) values ('Another by Mina');

select is_empty(
  $$ select * from pg_temp.pushed_events() $$,
  'should not push what a Tree did itself'
);

insert into public.follows (followed_id) values ('11111111-1111-1111-1111-111111111111');
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';
insert into public.leaves (body) values ('Grown by Arisu');

select results_eq(
  $$ select * from pg_temp.pushed_events() $$,
  $$ values ('new_leaf') $$,
  'should push a new Leaf to the followers of the Tree that grew it'
);

reset role;
delete from net.http_request_queue where url = 'http://send-push.test/';
delete from public.likes;
delete from public.shares;
delete from public.follows where follower_id = '11111111-1111-1111-1111-111111111111';
set local role authenticated;
set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';

select lives_ok(
  $$
    insert into public.push_topics (replies, likes_and_shares, new_followers, new_leaves_from_followed_trees)
    values (true, false, false, false)
    on conflict (tree_id) do update set
      replies = excluded.replies,
      likes_and_shares = excluded.likes_and_shares,
      new_followers = excluded.new_followers,
      new_leaves_from_followed_trees = excluded.new_leaves_from_followed_trees
  $$,
  'should let a Tree choose its push topics'
);

set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select is_empty(
  $$ select tree_id from public.push_topics $$,
  'should hide the push topics of other Trees'
);

insert into public.leaves (body, replied_leaf_id) values ('Second reply by Arisu', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.leaves (body) values ('Second by Arisu');
insert into public.likes (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.shares (leaf_id) values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
insert into public.follows (followed_id) values ('22222222-2222-2222-2222-222222222222');

select results_eq(
  $$ select * from pg_temp.pushed_events() $$,
  $$ values ('reply') $$,
  'should push only the topics the Tree chose'
);

set local request.jwt.claims = '{"sub": "33333333-3333-3333-3333-333333333333", "role": "authenticated", "is_anonymous": true}';

select throws_ok(
  $$ insert into public.push_subscriptions (endpoint, p256dh, auth) values ('https://push.test/guest', 'key', 'auth') $$,
  '23503',
  null,
  'should not let a guest subscribe to push notifications'
);

set local role anon;
set local request.jwt.claims = '{"role": "anon"}';

select throws_ok(
  $$ select endpoint from public.push_subscriptions $$,
  '42501',
  null,
  'should hide push subscriptions from a visitor without a session'
);

reset role;
delete from vault.secrets where name = 'send_push_secret';
set local role authenticated;
set local request.jwt.claims = '{"sub": "11111111-1111-1111-1111-111111111111", "role": "authenticated", "is_anonymous": false}';

select lives_ok(
  $$ insert into public.leaves (body, replied_leaf_id) values ('Third reply by Arisu', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') $$,
  'should still let a Tree reply when push notifications are not set up'
);

set local request.jwt.claims = '{"sub": "22222222-2222-2222-2222-222222222222", "role": "authenticated", "is_anonymous": false}';
delete from public.push_subscriptions;

select is_empty(
  $$ select endpoint from public.push_subscriptions $$,
  'should let a Tree end its push subscription'
);

reset role;
select is(
  (select count(*) from net.http_request_queue where url = 'http://send-push.test/'),
  1::bigint,
  'should send nothing when push notifications are not set up'
);

select * from finish();
rollback;
