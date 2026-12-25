01 cc-block.
    02 cc-input.
        03 cc-command.
            04 cc-op       pic x(1).
            04 cc-mid      pic x(3).
            04 cc-key      pic x(4).
            04 cc-day      pic 9(4).
            04 cc-ticket   pic 9(5).
            04 cc-mwant    pic 9(5).
            04 cc-iwant    pic 9(3).
            04 cc-amount   pic 9(7).
            04 cc-flag     pic x(1).
            04 cc-fault    pic x(1).
        03 cc-merchant.
            04 cc-account  pic x(3).
            04 cc-plan     pic x(1).
            04 cc-gate     pic x(1).
            04 cc-today    pic 9(4).
            04 cc-mrev     pic 9(5).
            04 cc-free     pic 9(8).
            04 cc-held     pic 9(8).
            04 cc-pool     pic 9(8).
            04 cc-paid     pic 9(8).
            04 cc-limit    pic 9(8).
            04 cc-phase    pic x(1).
            04 cc-bseq     pic 9(5).
            04 cc-bbase    pic 9(5).
        03 cc-item.
            04 cc-owner    pic x(3).
            04 cc-ref      pic x(4).
            04 cc-state    pic x(1).
            04 cc-irev     pic 9(3).
            04 cc-face     pic 9(7).
            04 cc-bond     pic 9(7).
            04 cc-speed    pic x(1).
            04 cc-stamp    pic 9(4).
            04 cc-iseq     pic 9(5).
            04 cc-ibase    pic 9(5).
    02 cc-aux.
        03 cc-room         pic 9(8).
        03 cc-basis        pic 9(8).
        03 cc-rate         pic 9(4).
        03 cc-portion      pic 9(8).
    02 cc-work.
        03 cc-status       pic x(4).
        03 cc-writer       pic x.
        03 cc-total        pic 9(9).
        03 cc-next         pic 9(9).
        03 cc-prior        pic x(1).
        03 cc-when         pic 9(4).
