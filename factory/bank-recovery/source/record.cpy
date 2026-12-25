       01 bank-record.
          02 request-part.
             03 br-op          pic x.
             03 br-key         pic 9(6).
             03 br-packed      pic x(8).
             03 br-flags       pic x(2).
             03 br-day         pic 9(3).
             03 br-fault       pic x.
          02 profile-part.
             03 br-parent      pic 9(6).
             03 br-child       pic 9(6).
             03 br-status      pic x.
             03 br-tier        pic 9.
             03 br-limit       pic 9(8).
             03 br-used        pic 9(8).
          02 mutable-part.
             03 ledger-part.
                04 br-balance  pic 9(9).
                04 br-suspense pic 9(9).
                04 br-income   pic 9(9).
                04 br-seq      pic 9(4).
             03 item-part.
                04 br-stage    pic x.
                04 br-saved    pic 9(6).
                04 br-amount   pic 9(7).
                04 br-fee      pic 9(6).
                04 br-stamp    pic 9(3).
                04 br-ver      pic 9(4).
                04 br-token    pic 9(6).
                04 br-endday   pic 9(3).
                04 br-endver   pic 9(4).
                04 br-result   pic x.
             03 credit-part.
                04 br-receipt  pic x.
                04 br-ref      pic 9(6).
                04 br-paid     pic 9(7).
                04 br-remote   pic 9(9).
             03 cursor-part.
                04 br-mark     pic x.
                04 br-cursor   pic 9(6).
                04 br-seen     pic 9(4).
