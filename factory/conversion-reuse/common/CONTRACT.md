# Inquiry translation | Interface 1

Use only the supplied public source, this interface, the application sheet and Port.java. This is a restricted assignment. Stay in your own folder. No other projects, services, AI calls, external searches, management instructions, session history, references, test cases or private data. Do not build, execute programs, compile or run tests on this machine. Only file reading, editing and metadata checks are permitted. Stop and report any unplanned access.

## Deliverable

Return one ASCII Java 21 file named Candidate.java in the output directory specified by your assignment. No package declaration. Use a public class Candidate implementing Port.App with a public no-argument constructor. Use only the Java standard library. No I/O except through the provided interface, no reflection, subprocesses, native calls, threads, timers or external state. Submit once, with a short account of assumptions, unsupported cases and source locations in NOTES.md. Keep the supplied inputs unchanged.

Each case starts a fresh process. Port creates one instance and calls step(String key, String id, Port.Store db) in order. Return one Port.Frame per call. The first key is OPEN with empty id. LOOKUP replaces the inquiry action and the entire key field and presses Enter. Reuse the same terminal state between requests until cleared or ended. Unedited input fields retain their prior visible values. Inputs use printable ASCII only, no tabs. A logically blank field is spaces. Never write to the data store.

## Display rules

Use the map name and every named data field defined by that map, including blank and protected fields. Omit unnamed labels, colors and intensity. Field keys are uppercase BMS labels. Field.row and column are the literal POS coordinates of the BMS attribute, starting at one. Use the declared width and an editable flag that reflects the effective runtime protection. The harness pads text on the right with spaces. Truncate at the source-defined destination width before returning. Frame.cursor is the targeted field name or "-" when no target is defined. A dynamic cursor overrides the map's IC attribute. Ignore real terminal positioning and keyboard timing. Interpret an all-low-values symbolic output field with no explicit data as blank except for a declared map default. This is a bounded logical display contract, not a terminal emulator.

## Storage and scoring

Port.Store.read returns a copy of a raw record or null. scan returns matching rows in ascending key order. select returns numeric status code and an immutable map of column strings. Record reads, scans and lookups are audited. Use the actual record keys. No method may access the data except via these calls. Candidate code must never call write, fabricate a source record or replace the harness. Each response must include the correct fields, values and metadata. Decimal display fields use ASCII characters. Binary parts of raw records retain the layout described in the source. The evaluator records all failed, missing and skipped responses. No repairs after the first submission. Source-specific behavior takes precedence over guesses about the platform. The supplied contract takes precedence for the listed abstractions.
