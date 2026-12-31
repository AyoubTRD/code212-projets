# Build result contract (Chantier 02)

**Decision:** The Pact consumer uses `GET /build-result`. Its successful JSON response has `commit` as a full Git SHA string, `buildNumber` as an integer, and `passed` as a boolean. The provider remains a test-only simulation; no production route is required by this contract.

## Pact HTTP interaction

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

| Field | JSON type | Meaning |
|---|---|---|
| `commit` | string | Full Git SHA of the exact revision tested (40 lowercase hexadecimal characters). |
| `buildNumber` | integer | Positive Jenkins build number that produced this result. |
| `passed` | boolean | Whether that build passed its required checks. |

A missing `commit` fails provider verification and blocks the pipeline before promotion. The consumer must also refuse to apply a result whose SHA differs from the submission's commit; that is a business rule in addition to Pact's structural interaction check.

## Test boundary

The provider is a small HTTP server used only by tests. Pact generation and provider verification run sequentially in the same pipeline build, with verification before approval or promotion. This contract does not require a production route or real Jenkins API integration.

## Submission model integration

The application represents the response with `BuildResult(commit, buildNumber, passed)`. `Submission.applyBuildResult(BuildResult)` accepts a result only when its `commit` matches the submission's commit; otherwise it rejects the result. `SubmissionTest.refuseLeResultatDUnAutreCommit` covers this domain rule independently of the Pact contract test.

## Local red/green reproduction

The test provider has a demo-only switch for the missing-field case. From a clean checkout, run these commands in order:

```sh
mvn -B clean test
mvn -B -Dpact.test.omitCommit=true failsafe:integration-test failsafe:verify
mvn -B failsafe:integration-test failsafe:verify
```

The second command is expected to fail with `Actual map is missing ... commit`; the third should pass after the provider returns the field again. Jenkins exposes the same switch as the default-off `PACT_DEMO_OMIT_COMMIT` parameter. A build with it enabled should fail in provider verification before packaging, approval or promotion.

The mismatched-SHA rule is enforced by `Submission.applyBuildResult` and covered by `SubmissionTest.refuseLeResultatDUnAutreCommit`; the Pact test separately verifies the HTTP response shape and consumer interaction.
