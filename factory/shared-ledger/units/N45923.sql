create function n45923(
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
    when "cc-op" in ('S', 'C') then "cc-basis" * "cc-rate" / 10000::bigint
    else (
        "cc-basis" * (
            "cc-rate" + case
                when (case when "cc-op" = 'R' then "cc-flag" else "cc-speed" end) = 'E'
                    then case when "cc-held" > "cc-room" then 125 else 75 end
                else 0
            end
        ) + 9999
    ) / 10000::bigint
end
$$;
