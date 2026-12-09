# Spectrum r1 public fixtures

This isolated standard-library unittest suite exercises only Spectrum. The
fixture directory is a namespace, so normal repository discovery does not import
its unconfigured evidence fixtures. The dedicated runner discovers this directory
explicitly and executes every Spectrum test; no global skip policy is changed.
The acquisition file pins sixteen public source/map/catalog/receipt resources and one
public W-capture archive. The CI bootstrap verifies those digests and the complete
302-input manifest before writing any input, then re-hashes each materialized file.
It reads only the 286 named W-capture members, never unrestricted archive paths.
It has no answer-file, private-scenario, generator, provider or candidate-ledger input.

CI uses native Git with a sparse, exact-head checkout; no external Actions,
package installation, compiler, COBOL runtime, Docker or WSL dependency is required.
The test runner refuses socket operations and child-process launches during tests
and records the exact command, interpreter path/version/hash and tested-file hashes.
Public receipt qualification does not prove z/OS behavior or provider effectiveness.

Every future invocation needs a fresh fixture directory or result path. Only
Howard's Spectrum r1 exception permits local fixture execution, and local results
do not replace the final green CI merge gate. Existing run-bound pins are unchanged.
