create extension if not exists pg_net with schema extensions;

create table public.push_subscriptions (
  endpoint text primary key,
  tree_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  p256dh text not null,
  auth text not null,
  subscribed_at timestamptz not null default now()
);

create index push_subscriptions_tree_id_idx on public.push_subscriptions (tree_id);

alter table public.push_subscriptions enable row level security;

revoke all on public.push_subscriptions from anon, authenticated;
grant select on public.push_subscriptions to authenticated;
grant insert (endpoint, p256dh, auth) on public.push_subscriptions to authenticated;
grant delete on public.push_subscriptions to authenticated;

create policy "Trees read only their own push subscriptions"
  on public.push_subscriptions for select
  to authenticated
  using (tree_id = (select auth.uid()));

create policy "Trees subscribe only themselves"
  on public.push_subscriptions for insert
  to authenticated
  with check (tree_id = (select auth.uid()) and endpoint like 'https://%');

create policy "Trees end only their own push subscriptions"
  on public.push_subscriptions for delete
  to authenticated
  using (tree_id = (select auth.uid()));

create table public.push_topics (
  tree_id uuid primary key default auth.uid() references public.profiles (id) on delete cascade,
  replies boolean not null default true,
  likes_and_shares boolean not null default true,
  new_followers boolean not null default true,
  new_leaves_from_followed_trees boolean not null default true
);

alter table public.push_topics enable row level security;

revoke all on public.push_topics from anon, authenticated;
grant select on public.push_topics to authenticated;
grant insert (replies, likes_and_shares, new_followers, new_leaves_from_followed_trees) on public.push_topics to authenticated;
grant update (replies, likes_and_shares, new_followers, new_leaves_from_followed_trees) on public.push_topics to authenticated;

create policy "Trees read only their own push topics"
  on public.push_topics for select
  to authenticated
  using (tree_id = (select auth.uid()));

create policy "Trees choose only their own push topics"
  on public.push_topics for insert
  to authenticated
  with check (tree_id = (select auth.uid()));

create policy "Trees change only their own push topics"
  on public.push_topics for update
  to authenticated
  using (tree_id = (select auth.uid()))
  with check (tree_id = (select auth.uid()));

create function public.request_push(event text, actor_id uuid, recipient_ids uuid[], leaf_id uuid default null)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  function_url text;
  function_secret text;
  subscriptions jsonb;
begin
  select decrypted_secret into function_url from vault.decrypted_secrets where name = 'send_push_url';
  select decrypted_secret into function_secret from vault.decrypted_secrets where name = 'send_push_secret';
  if function_url is null or function_secret is null then
    return;
  end if;

  select jsonb_agg(jsonb_build_object(
    'endpoint', s.endpoint,
    'keys', jsonb_build_object('p256dh', s.p256dh, 'auth', s.auth)
  ))
  into subscriptions
  from public.push_subscriptions s
  left join public.push_topics t on t.tree_id = s.tree_id
  where s.tree_id = any (request_push.recipient_ids)
    and s.tree_id <> request_push.actor_id
    and case request_push.event
      when 'reply' then coalesce(t.replies, true)
      when 'like' then coalesce(t.likes_and_shares, true)
      when 'share' then coalesce(t.likes_and_shares, true)
      when 'follow' then coalesce(t.new_followers, true)
      when 'new_leaf' then coalesce(t.new_leaves_from_followed_trees, true)
    end;
  if subscriptions is null then
    return;
  end if;

  perform net.http_post(
    url := function_url,
    headers := jsonb_build_object('Content-Type', 'application/json', 'X-Send-Push-Secret', function_secret),
    body := jsonb_build_object(
      'event', request_push.event,
      'actor', (
        select jsonb_build_object('id', p.id, 'name', p.name, 'handle', p.handle)
        from public.profiles p
        where p.id = request_push.actor_id
      ),
      'leaf', (
        select jsonb_build_object('id', l.id, 'body', left(l.body, 200))
        from public.leaves l
        where l.id = request_push.leaf_id
      ),
      'subscriptions', subscriptions
    )
  );
end;
$$;

revoke all on function public.request_push(text, uuid, uuid[], uuid) from public, anon, authenticated;

create function public.push_reply()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.request_push(
    event := 'reply',
    actor_id := new.tree_id,
    recipient_ids := array(select l.tree_id from public.leaves l where l.id = new.replied_leaf_id),
    leaf_id := new.id
  );
  return null;
end;
$$;

create trigger push_reply
  after insert on public.leaves
  for each row
  when (new.replied_leaf_id is not null)
  execute function public.push_reply();

create function public.push_new_leaf()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.request_push(
    event := 'new_leaf',
    actor_id := new.tree_id,
    recipient_ids := array(select f.follower_id from public.follows f where f.followed_id = new.tree_id),
    leaf_id := new.id
  );
  return null;
end;
$$;

create trigger push_new_leaf
  after insert on public.leaves
  for each row
  when (new.replied_leaf_id is null)
  execute function public.push_new_leaf();

create function public.push_like()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.request_push(
    event := 'like',
    actor_id := new.tree_id,
    recipient_ids := array(select l.tree_id from public.leaves l where l.id = new.leaf_id),
    leaf_id := new.leaf_id
  );
  return null;
end;
$$;

create trigger push_like
  after insert on public.likes
  for each row
  execute function public.push_like();

create function public.push_share()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.request_push(
    event := 'share',
    actor_id := new.tree_id,
    recipient_ids := array(select l.tree_id from public.leaves l where l.id = new.leaf_id),
    leaf_id := new.leaf_id
  );
  return null;
end;
$$;

create trigger push_share
  after insert on public.shares
  for each row
  execute function public.push_share();

create function public.push_follow()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.request_push(
    event := 'follow',
    actor_id := new.follower_id,
    recipient_ids := array[new.followed_id]
  );
  return null;
end;
$$;

create trigger push_follow
  after insert on public.follows
  for each row
  execute function public.push_follow();
