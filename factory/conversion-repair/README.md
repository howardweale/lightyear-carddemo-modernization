# Inquiry converter repair

This experiment asks if a change to the shared translator can repair one customer inquiry without breaking the hotel inquiry. Both programs are known to the translator author. The original [transfer trial](../conversion-reuse/README.md) and all first submissions stay unchanged.

On the first push creating the experiment branch, the hosted job applies the patch to a temporary copy of the original converter and checks the result against `repaired.sha256`. Only the two original public source packs enter conversion, one at a time. The same converter must produce each Java submission without hand edits. The isolated Java process gets the interface, candidate and synthetic inputs. The independent reference generator remains separate.

The job checks the original seven harness controls. A separate diagnostic sends only OPEN to the original insurance submission and records its exit, Java exception class and source line numbers. That probe has no score. The regression uses the [original scoring job](https://github.com/howardweale/lightyear-carddemo-modernization/actions/runs/51658317520) reference digests and compares each display and audited read. Acceptance requires 11 hotel cases with 56 responses and 12 insurance cases with 71 responses, with no skipped cases, attempted writes or other differences. The generated code can still have unsupported paths beyond these inquiries.

The public job log contains structured `REPAIR1` records. A complete record with a negative verdict means the comparison finished and at least one required behavior failed. Missing completion requires investigation before drawing a conclusion. The job does not publish generated code, raw Java output or reference values.

This is a regression using simulated storage and logical screens. It cannot establish transfer to a new program, native mainframe parity, maintenance savings or the performance of a graph-assisted builder.
