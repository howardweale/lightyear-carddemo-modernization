# Dual-HOST admission, version 2

The paid public program, the historical H2 producer and the current verifier may have three different Git identities. This contract authenticates each separately. Howard approves exact stage-2 approval bytes and conveys their digest independently.

## Inputs

Use the same evaluate_private entry point and fixed evaluator. For private-stage2-approval/2, supply the original sealed INTENT.json bytes via the keyword-only paid_intent parameter. Its digest is already pinned by the original paid approval. The v1 call uses its original evidence set and omits that parameter.

Version 2 has the v1 top-level fields and three additional mandatory fields:

- **h2_origin_bindings** is the exact H2 writer bindings object, as reconstructed from the reviewed H2 controls. Its canonical digest must equal receiver.bindings_sha256. It pins the original commit/tree, profile, HOST receipt, generator, reference, policy, H2 authority, recipient, encryptor and input commitment. The independently approved h2_operation_id selects the original vault. Obtain these values from existing operator control evidence before approval. If any are missing, stop before a claim.
- **paid_source** contains exactly operation_id, source_commit, source_tree and modules_sha256 for the original paid operation. The verifier joins these to its issued approval, canonical INTENT and binding. It verifies the canonical binding-intent digest after removing only authority_sha256 from the final binding.
- **publication_observation** is the sealed paid admission’s public Release observation, including repository, release_id, asset_id, tag, published_at, asset_created_at, asset_updated_at, draft, public and asset_sha256. Admission verifies the original publication receipt digest, reconstructs the two-field public COMMITMENT.json (canonical JSON plus LF), and requires its effective publication time strictly before paid approval. This check is offline.

The exact 19 evidence byte members are result, binding, closure, provider_closed, jar, build, public_eval, stage1_approval, h2_origin_host, verifier_host, custody, image_binding, image_manifest, image_config, licences, native_qualification, runtime_policy, route_qualification and source_manifest. The independently issued stage-2 approval hashes each member. The receiver projection and all its bounds keep the v1 format. The stage-2 approval’s source_commit, source_tree and host_profile_sha256 always identify the **execution verifier**.

## Before and after the durable claim

The paid approval pins INTENT. INTENT pins the historical HOST bytes and the initial binding. The final binding pins the paid approval. The result and closures pin the complete binding and the original selected descriptor. The retained public build/evaluation and JAR must pass the original v1 joins, including the JAR’s exact length/hash, classpath, complete public result and closed provider.

The historical receipt must qualify the H2 origin commit/tree and profile. The historical binding hash in the receiver projection authenticates every H2 binding after claim. The fresh verifier HOST must qualify the current commit/tree and profile; current custody names only verifier_host. Image, native public qualification, fixed route policy and route receipt must join to the current execution profile. Each role requires a distinct receipt and profile. Version 2 refuses missing members, mixed schemas and substitution in either direction.

Only after approval, receipt, descriptor and public route checks succeed does the production path open the existing durable guards. The paid guard is still the digest of {schema: stage2-once-per-paid-authority/1, stage1_authority: original paid authority hash}. The H2 guard is still the digest of {schema: stage2-once-per-commitment/1, commitment: original completion digest}. Their namespace and creation order are unchanged. The receiver opens completion only after the claim; the broker checks its HOST against h2_origin_host and the receiver authenticates the complete bindings digest and ciphertext. Under v1 the same broker input still comes from the single host_qualification. Keep both guards after every partial or failed claim.

This interface is for exact-head review. Public CI uses synthetic inputs and intercepts the cipher-open boundary. A future Intel qualification, transfer, USB window and private operation each require their own operator decision.
