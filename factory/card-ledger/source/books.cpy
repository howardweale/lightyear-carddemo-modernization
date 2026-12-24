*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
*> Keys 01 through 99 address the three master files directly.
   03 account-row occurs 99.
      04 acct-card            pic 99.
      04 acct-plan            pic x.
      04 acct-limit           pic 9(6).
      04 acct-start           pic 9(6).
      04 acct-current         pic s9(7).
      04 acct-booked          pic s9(7).
      04 cycle-charges        pic 9(7).
      04 cycle-payments       pic 9(7).
      04 cycle-fees           pic 9(6).
      04 category-total       pic 9(7) occurs 3.
   03 card-row occurs 99.
      04 card-cap             pic 9(6).
      04 card-points          pic 999.
   03 card-xref occurs 99.
      04 owner-account        pic 99.

*> A daily entry holds the signed change until the history row settles.
   03 history-row occurs 99.
      04 tx-kind              pic x.
      04 tx-class             pic 9.
      04 tx-card              pic 99.
      04 tx-amount            pic 9(6).
      04 tx-fee               pic 9(4).
      04 tx-state             pic x.
      04 tx-origin            pic 999.
      04 tx-processed         pic 999.
   03 daily-row occurs 99.
      04 daily-next           pic 99.
      04 daily-account        pic 99.
      04 daily-change         pic s9(7).
   03 queue-control.
      04 accepted-count       pic 99.
      04 queue-depth          pic 99.
      04 queue-head           pic 99.
      04 posted-count         pic 99.
      04 refused-count        pic 99.
