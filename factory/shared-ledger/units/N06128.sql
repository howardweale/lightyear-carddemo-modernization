create function n06128(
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
select case
    when "cc-op" in ('B', 'Q', 'S')
    then least(greatest("cc-limit" - "cc-paid", 0), 99999999 - "cc-pool")
    else 0
end,
case
    when "cc-op" in ('B', 'Q')
    then least("cc-face", coalesce(nullif("cc-amount", 0), "cc-face"))
    else 0
end
$$;
