create table public.follows (
  follower_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  followed_id uuid not null references public.profiles (id) on delete cascade,
  followed_at timestamptz not null default now(),
  primary key (follower_id, followed_id),
  check (follower_id <> followed_id)
);

create index follows_follower_id_followed_at_idx on public.follows (follower_id, followed_at desc);
create index follows_followed_id_idx on public.follows (followed_id);

alter table public.follows enable row level security;

revoke all on public.follows from anon, authenticated;
grant select on public.follows to anon, authenticated;
grant insert (followed_id) on public.follows to authenticated;
grant delete on public.follows to authenticated;

create policy "Anyone can read follows"
  on public.follows for select
  to anon, authenticated
  using (true);

create policy "Trees follow only as themselves"
  on public.follows for insert
  to authenticated
  with check (follower_id = (select auth.uid()));

create policy "Trees end only their own follows"
  on public.follows for delete
  to authenticated
  using (follower_id = (select auth.uid()));
