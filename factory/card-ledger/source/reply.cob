*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HREPLY.
data division.
working-storage section.
01 shown-profile.
   02 shown-account    pic 99.
   02 shown-card       pic 99.
   02 shown-plan       pic x.
   02 shown-limit      pic 9(6).
   02 shown-cap        pic 9(6).
   02 shown-start      pic 9(6).
01 shown-balances.
   02 shown-current    pic +9(7).
   02 shown-booked     pic +9(7).
   02 shown-charges    pic 9(7).
   02 shown-payments   pic 9(7).
   02 shown-fees       pic 9(6).
01 shown-item.
   02 shown-id         pic 99.
   02 shown-kind       pic x.
   02 shown-class      pic 9.
   02 shown-source     pic 99.
   02 shown-amount     pic 9(6).
   02 shown-fee        pic 9(4).
   02 shown-state      pic x.
   02 shown-origin     pic 999.
   02 shown-processed  pic 999.
01 shown-totals.
   02 shown-page       pic +9(7).
   02 shown-net        pic +9(7).
   02 shown-open       pic +9(7).
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
send-reply.
    initialize shown-profile shown-balances shown-item
    move "-" to shown-plan shown-kind shown-state
    if focus-account > 0
        perform fill-account
    else
        move 0 to shown-current shown-booked
    end-if
    if focus-id > 0 perform fill-item end-if
    move audit-page to shown-page
    move audit-net to shown-net
    move audit-open to shown-open
    display desk-status "|" desk-map "|" desk-cursor "|" desk-mask
        "|" next-op "|" carried-area "|" access-path update-mark
        "|" shown-profile "|" shown-balances "|" shown-item
        "|" queue-control "|" batch-area
        "|" audit-posted audit-pending audit-rejected
        audit-small audit-large audit-paid audit-fees shown-totals
    goback.

fill-account.
    move focus-account to shown-account
    move acct-card(focus-account) to shown-card
    move acct-plan(focus-account) to shown-plan
    move acct-limit(focus-account) to shown-limit
    move card-cap(shown-card) to shown-cap
    move acct-start(focus-account) to shown-start
    move acct-current(focus-account) to shown-current
    move acct-booked(focus-account) to shown-booked
    move cycle-charges(focus-account) to shown-charges
    move cycle-payments(focus-account) to shown-payments
    move cycle-fees(focus-account) to shown-fees.

fill-item.
    move focus-id to shown-id
    move tx-kind(focus-id) to shown-kind
    move tx-class(focus-id) to shown-class
    move tx-card(focus-id) to shown-source
    move tx-amount(focus-id) to shown-amount
    move tx-fee(focus-id) to shown-fee
    move tx-state(focus-id) to shown-state
    move tx-origin(focus-id) to shown-origin
    move tx-processed(focus-id) to shown-processed.
end program HREPLY.
