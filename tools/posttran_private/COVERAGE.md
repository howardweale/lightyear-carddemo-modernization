# STEP15 input coverage freeze proposal

The generator produces CP037 fixed-block before-images only. Each group of four consecutive slots maps to one stratum in coverage.json. Keys start in a distinct namespace from the 16 reviewed public witnesses. A two-digit slot suffix prevents collisions between cases. HMAC-SHA256 derives labelled fields from a 32-byte custody seed; modulo maps values into bounded ranges, without sampling on oracle outcome. No representativeness or uniform sampling of production workloads is claimed.

Clean posting starts with an empty TCATBALF. New category starts with one balance on the posting account for the same transaction type and a different category. Existing category starts with the matching category.

The signed amount is in cents. The generated credit limit ranges from 50,000 to 100,000 cents; ordinary positive amounts range from 100 to 4,000. Limit cases use equality and one cent over. Expiry cases use transaction day, day minus one or day plus 365. The credit/debit accumulators start at zero. Index keys use ASCII decimal digits encoded as CP037; all other record fields use the frozen before-image layout. The runtime clock is independent of the seed.

The two RC12 cases are input constructions: repeat the same transaction record, or omit the daily allocation before OPEN. Reference application RC12, status diagnostics and resulting file observations belong to the exporter contract. No exit, verdict, after-image or predicted answer is a generator output. Synthetic CI may exercise only public test seeds under a separate namespace. No seed or generated row is retained in CI logs.

The future lock anchors the successor generator policy and all private implementation bytes externally. At paid-arm admission forbid the entire private generation subtree, its test fixtures and their derivatives in all three ingress channels. The held-out reader is unavailable to either arm.
