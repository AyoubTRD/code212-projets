# Jenkins evidence — Chantier 02 / Pact

**Job:** `code212-projets/chantier-02-pact`

**Revision:** `d89b204fef78ff78b75031b051e40688146763b8`

Stage summaries below are derived from Jenkins build metadata and the execution logs. The corresponding Jenkins build pages link to the visual Stage View and original Console Output.

## Build #3 — Pact demo off / green

- **Parameter:** `PACT_DEMO_OMIT_COMMIT=false`
- **Result:** `SUCCESS`
- **Jenkins:** [Build #3](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/)
- **Console Output:** [build #3 console](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/console)
- **Tests:** 16 passed, 0 failed, 0 skipped.
- `consumerRejectsAResultForADifferentSubmissionSha` passed.
- **JDK 17:** `Tests JDK 17` ran with `mvn ... clean test`; 5 tests passed.
- **JDK 21:** `Tests JDK 21` ran with `mvn ... clean test`; 5 tests passed.

| Pipeline stage | Result |
|---|---|
| Checkout | [Passed](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/12/) |
| Tests unitaires et contrat consommateur | [Passed (5 tests)](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/22/) |
| Vérification Pact fournisseur | [Passed (1 test; HTTP 200 and matching body)](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/28/) |
| Packaging et couverture | [Passed](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/34/) |
| Compatibilité JDK → JDK 17 | [Passed (5 tests)](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/46/) |
| Compatibilité JDK → JDK 21 | [Passed (5 tests)](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/48/) |
| Analyse SonarQube / Quality Gate | Skipped by the main-branch condition ([SonarQube](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/95/), [Quality Gate](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/100/)) |
| Archivage du JAR | [Passed](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/105/) |
| Approbation / Promotion du JAR | Skipped because this is not `main` ([Approbation](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/116/), [Promotion](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/3/execution/node/125/)) |

## Build #4 — Pact demo on / red

- **Parameter:** `PACT_DEMO_OMIT_COMMIT=true`
- **Result:** `FAILURE` at provider verification.
- **Jenkins:** [Build #4](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/)
- **Console Output:** [build #4 console](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/console)
- **Revision:** the same SHA as build #3.
- **Consumer tests:** 5 passed, including `consumerRejectsAResultForADifferentSubmissionSha`.
- **Pact provider:** 1 failed. Console reports `Actual map is missing the following keys: commit`.

| Pipeline stage | Result |
|---|---|
| Checkout | [Passed](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/12/) |
| Tests unitaires et contrat consommateur | [Passed (5 tests)](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/22/) |
| Vérification Pact fournisseur | [Failed: provider response missing `commit`](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/28/) |
| Packaging et couverture | [Skipped after failure](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/34/) |
| JDK 17 / JDK 21 | Skipped after failure; these did not run in build #4 ([JDK 17](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/46/), [JDK 21](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/48/)) |
| Analyse SonarQube / Quality Gate | Skipped after failure ([SonarQube](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/61/), [Quality Gate](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/66/)) |
| Archivage, Approbation, Promotion | Skipped after failure ([Archive](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/71/), [Approbation](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/80/), [Promotion](https://jenkins-code212.ayoubtrd.com/job/code212-projets/job/chantier-02-pact/4/execution/node/85/)) |

## Original console logs

- [`build-3-console.txt`](build-3-console.txt)
- [`build-4-console.txt`](build-4-console.txt)
