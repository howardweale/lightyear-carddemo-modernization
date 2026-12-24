01 ch-area.
  02 ch-state.
    03 g-policy pic 99.
    03 g-limit pic 9(6).
    03 g-day pic 999.
    03 g-step pic 999.
    03 g-pend pic 99.
    03 g-post pic 99.
    03 b-stop pic 99.
    03 b-ord pic 99.
    03 f-mark pic 9(9).
    03 a-mark pic 9(9).
    03 b-mark pic 9(9).
    03 d-mark pic 9(9).
    03 a-row occurs 8 times.
      04 a-tier pic 99.
      04 a-lock pic 99.
      04 a-free pic 9(10).
      04 a-held pic 9(10).
      04 a-daily.
        05 a-load pic 9(10).
        05 a-out pic 9(10).
        05 a-in pic 9(10).
        05 a-spend pic 9(10).
        05 a-ops pic 999.
    03 m-row occurs 6 times.
      04 m-cat pic 99.
      04 m-book pic 9(10).
      04 m-pay pic 9(10).
      04 m-pend pic 9(10).
      04 m-gross pic 9(10).
      04 m-back pic 9(10).
      04 m-daily.
        05 m-sales pic 9(10).
        05 m-returns pic 9(10).
        05 m-items pic 999.
    03 t-row occurs 40 times.
      04 t-kind pic xx.
      04 t-state pic xx.
      04 t-seq pic 999.
      04 t-day pic 999.
      04 t-ser pic 999.
      04 t-ac pic 99.
      04 t-mc pic 99.
      04 t-ref pic 99.
      04 t-code pic 99.
      04 t-policy pic 99.
      04 t-limit pic 9(6).
      04 t-amt pic 9(6).
      04 t-fee pic 9(6).
      04 t-exp pic 999.
      04 t-left pic 9(6).
      04 t-res pic 9(6).
      04 t-back pic 9(6).
      04 t-open pic 9(6).
      04 t-end-day pic 999.
      04 t-end-ser pic 999.
      04 t-end-code pic 99.
      04 t-end-step pic 999.
      04 t-ord pic 99.
  02 ch-req.
    03 q-op pic xx.
    03 q-ac pic 99.
    03 q-mc pic 99.
    03 q-slot pic 99.
    03 q-ref pic 99.
    03 q-amt pic 9(6).
    03 q-day pic 999.
    03 q-code pic 99.
    03 q-mode pic x.
    03 q-ser pic 999.
  02 ch-work.
    03 w-i pic 999.
    03 w-j pic 999.
    03 w-k pic 999.
    03 w-a pic 999.
    03 w-m pic 999.
    03 w-t pic 999.
    03 w-p pic 999.
    03 w-ok pic x.
    03 w-idx occurs 48 times pic 999.
    03 w-num occurs 80 times pic s9(16) sign is leading separate character.
    03 w-tag occurs 24 times pic x(8).
  02 ch-res.
    03 r-stat pic x(4).
    03 r-flag pic x.
    03 r-count pic 999.
    03 r-base pic s9(11) sign is leading separate character.
    03 r-fees pic s9(11) sign is leading separate character.
    03 r-net pic s9(11) sign is leading separate character.
    03 r-audit pic 9(9).
