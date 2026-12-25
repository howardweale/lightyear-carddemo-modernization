create function n95913(
"cc-op" text,
"cc-held" bigint,
"cc-room" bigint,
"cc-basis" bigint
)
returns table(
"cc-rate" bigint
)
language sql immutable strict as $$
select case
  when "cc-op" not in ('B', 'Q') then 0
  when 2 * ("cc-held" + "cc-basis") > "cc-room" then 125
  else 100
end::bigint
$$;
