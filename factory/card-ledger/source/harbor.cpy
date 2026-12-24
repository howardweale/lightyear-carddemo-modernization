*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
01 harbor-state.
   02 request-line.
      03 req-op               pic x.
      03 req-account          pic 99.
      03 req-card             pic 99.
      03 req-id               pic 99.
      03 req-amount           pic 9(6).
      03 req-plan             pic x.
      03 req-day              pic 999.
      03 req-mode             pic x.
      03 req-key              pic x.
   02 business-day            pic 999.
   02 carried-area.
      03 chosen-account       pic 99.
      03 chosen-card          pic 99.
      03 chosen-id            pic 99.
      03 browse-area.
         04 page-no           pic 99.
         04 first-id          pic 99.
         04 last-id           pic 99.
         04 more-rows         pic x.
   02 batch-area.
      03 batch-state          pic x.
      03 batch-no             pic 99.
      03 checkpoint-id        pic 99.
      03 stopped-id           pic 99.
      03 good-count           pic 99.
      03 reject-count         pic 99.
   02 exchange-area.
      03 desk-status          pic x(4).
      03 desk-map             pic x(4).
      03 desk-cursor          pic xx.
      03 desk-mask            pic x(4).
      03 next-op              pic x.
      03 access-path          pic x.
      03 update-mark          pic x.
      03 focus-account        pic 99.
      03 focus-id             pic 99.
      03 work-id              pic 99.
      03 work-class           pic 9.
      03 work-fee             pic 9(4).
      03 work-change          pic s9(7).
      03 audit-area.
         04 audit-posted      pic 99.
         04 audit-pending     pic 99.
         04 audit-rejected    pic 99.
         04 audit-small       pic 9(7).
         04 audit-large       pic 9(7).
         04 audit-paid        pic 9(7).
         04 audit-fees        pic 9(6).
         04 audit-page        pic s9(7).
         04 audit-net         pic s9(7).
         04 audit-open        pic s9(7).
   02 day-files.
copy "books.cpy".
