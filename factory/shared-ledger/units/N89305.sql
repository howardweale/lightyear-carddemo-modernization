create function n89305(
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
    when "cc-op" in ('S', 'C') then
        case when "cc-held" > "cc-room" then 1000 else 3000 end
    when 2::bigint * "cc-basis" > "cc-room" then 375
    else 125
end::bigint
$$;
