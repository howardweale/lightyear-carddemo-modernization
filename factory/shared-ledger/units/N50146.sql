create function n50146(
    "cc-op" text,
    "cc-limit" bigint,
    "cc-paid" bigint,
    "cc-amount" bigint,
    "cc-face" bigint,
    "cc-pool" bigint
)
returns table(
    "cc-room" bigint,
    "cc-basis" bigint
)
language sql immutable strict as $$
select
    greatest(0::bigint, "cc-limit" - "cc-paid"),
    case
        when "cc-op" = 'R' then "cc-amount"
        when "cc-op" in ('P', 'V', 'I') then "cc-face"
        when "cc-op" in ('S', 'C') then "cc-pool"
        else 0::bigint
    end
$$;
