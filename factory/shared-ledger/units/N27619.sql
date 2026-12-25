create function n27619(
    "cc-op" text,
    "cc-held" bigint,
    "cc-room" bigint,
    "cc-basis" bigint
)
returns table(
    "cc-rate" bigint
)
language sql immutable strict as $$
select case when "cc-op" in ('S', 'C') then 2000 else 250 end::bigint
$$;
