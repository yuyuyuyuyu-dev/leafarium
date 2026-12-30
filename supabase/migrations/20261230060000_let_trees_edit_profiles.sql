grant update (handle, name) on public.profiles to authenticated;

create policy "Trees edit only their own profile"
  on public.profiles for update
  to authenticated
  using (id = (select auth.uid()))
  with check (id = (select auth.uid()));
