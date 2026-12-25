create function n48235(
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
    when 4 * "cc-held" >= 3 * "cc-room" then 110
    when "cc-basis" >= 100000 then 45
    when "cc-basis" >= 25000 then 65
    else 85
end::bigint
$$;
