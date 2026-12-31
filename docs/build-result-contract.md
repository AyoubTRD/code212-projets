# Build result contract (proposal for Chantier 02)

**Status:** proposal to confirm with A before implementing the Pact tests. This defines a test boundary only; it does not prescribe A's domain model or a production endpoint.

## Proposed HTTP interaction

- **Method:** `GET`
- **Path:** `/build-result`
- **Response:** `200 OK`, `Content-Type: application/json`

```json
{
  "commit": "0123456789abcdef0123456789abcdef01234567",
  "buildNumber": 14,
  "passed": true
}
```

## Field meaning

| Field | Proposed JSON type | Meaning |
|---|---|---|
| `commit` | string | Full Git SHA of the exact revision tested (40 lowercase hexadecimal characters). |
| `buildNumber` | integer | Positive Jenkins build number that produced this result. |
| `passed` | boolean | Whether that build passed its required checks. |

The consumer must not apply a result to a submission whose SHA differs from `commit`. That mismatch is a business-rule test in addition to Pact's structural interaction check. A missing `commit` must fail provider verification and prevent the Jenkins promotion path.

## Test boundary

The provider may be a small HTTP server used only by tests, as allowed by the assignment. Pact generation and provider verification should run sequentially in the same pipeline build, with verification before approval or promotion. No production route or real Jenkins API integration is implied by this proposal.

## Confirm with A before locking the Pact

1. Is `/build-result` the agreed path, or should the interaction identify a project/revision in its path or query?
2. Should `buildNumber` be a JSON integer, or a string matching Jenkins' `BUILD_NUMBER` environment variable?
3. Does A's submission model have a preferred method/interface for applying a build result and rejecting a mismatched SHA?

## Local red/green reproduction

The test provider has a demo-only switch for the missing-field case. From a clean checkout, run these commands in order:

```sh
mvn -B clean test
mvn -B -Dpact.test.omitCommit=true failsafe:integration-test failsafe:verify
mvn -B failsafe:integration-test failsafe:verify
```

The second command is expected to fail with `Actual map is missing ... commit`; the third should pass after the provider returns the field again. Jenkins exposes the same switch as the default-off `PACT_DEMO_OMIT_COMMIT` parameter. A build with it enabled should fail in provider verification before packaging, approval or promotion.

The mismatched-SHA check currently exercises the test-side consumer adapter because A's submission model is not present on this branch. Move or repeat that assertion at A's domain seam when the model becomes available.
