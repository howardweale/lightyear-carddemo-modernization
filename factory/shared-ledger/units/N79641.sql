create function n79641(
"cc-op" text,
"cc-flag" text,
"cc-speed" text,
"cc-held" bigint,
"cc-room" bigint,
"cc-basis" bigint,
"cc-rate" bigint
)
returns table(
"cc-portion" bigint
)
language sql immutable strict as $$
select case
    when "cc-op" not in ('B', 'Q') or "cc-basis" = 0 then 0
    else least(5000,
        greatest(750, ("cc-basis" * "cc-rate" + 9999) / 10000)
        + case when "cc-speed" = 'F' then 400 else 0 end
        + case when "cc-flag" = 'M' then 300 else 0 end
        + case when ("cc-held" + "cc-basis") * 10 > "cc-room" * 9 then 250 else 0 end)
end
$$;
