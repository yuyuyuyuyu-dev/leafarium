create function public.account_exists(email text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from auth.users
    join public.profiles on public.profiles.id = auth.users.id
    where lower(auth.users.email) = lower(account_exists.email)
      and auth.users.email_confirmed_at is not null
      and not auth.users.is_anonymous
  );
$$;

create function public.handle_is_free(handle text)
returns boolean
language sql
stable
set search_path = ''
as $$
  select not exists (
    select 1
    from public.profiles
    where lower(public.profiles.handle) = lower(handle_is_free.handle)
  );
$$;

revoke all on function public.account_exists(text) from public, anon, authenticated;
revoke all on function public.handle_is_free(text) from public, anon, authenticated;
grant execute on function public.account_exists(text) to service_role;
grant execute on function public.handle_is_free(text) to service_role;
