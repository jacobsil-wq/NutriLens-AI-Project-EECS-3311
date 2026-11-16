# Finale release — verification ledger

## Completed in authoring environment (2026-11-15)

- Java 21 compiler parse of all `src` Java files, including GUI source: **86 files, no parser errors**.
- Backend/CLI compilation checked against explicit third-party placeholders; this validates internal signatures but is not a full dependency-resolved Maven build.
- OpenAILLMAdapter, OllamaLLMAdapter, OpenFoodFactsAdapter and AppFactory type-checked against minimal Jackson API placeholders.
- Local offline test runner executed **8 new focused tests** (data quality, secure HTML report rendering, local readiness and Tesseract TSV parsing); all passed after addressing an initially missed added-sugar-vs-carb check.
- Local offline regression runner executed **14 existing tests** (product chat, curated risk profiles, saved alternative recommendations); all passed.
- Real Tesseract OCR exercised on the supplied bilingual nutrition label and difficult package photograph; clear text was better, angled photo remains challenging.
- `stage2-report.pdf` generated and pages rendered for visual inspection.
- Archive integrity checked when release ZIP was created.

## NOT tested in the authoring environment

- Real Maven dependency resolution and complete JUnit suite (`mvn clean test`); Maven is not installed here.
- JavaFX runtime, focus navigation, layout on a Mac screen and all interactive pop-ups.
- Real Jackson JSON deserialization in `OpenFoodFactsAdapter`, persisted JSON files, or exact network endpoints.
- Successful OpenAI or Ollama calls. OpenAI previously returned 429 on the user's account.
- Actual video demonstrations, historical GitHub commit activity, public repository upload or LMS submission.

These entries intentionally distinguish tested, compiled-with-stubs, and unverified claims. Fill the final report with outcomes after running the project on the target Mac.

## Horizon scoring and UI revision (2026-11-15)

- Java 21 syntax parse: **89 Java source/test files, 0 syntax errors**.
- Backend/CLI compilation: **62 source and dependency stand-in units compiled**, not a full Maven build.
- New `ContextAwareScoringTests`: **8 offline tests passed** with local JUnit stand-ins.
- CLI option 21 banana sample: **end-to-end smoke test passed** with local external-service stubs. Output was **90/100, provisional**. Sparse-label score **capped at 65/100**, provisional.
- Fixed score-circle alignment by drawing both track and segment into a single fixed 176 × 176 canvas. JavaFX visual rendering not verified in this environment.
- Scoring category is explicit and optional; saved Product JSON includes a safe default for legacy records. Real Jackson persistence round trip must be verified on the Mac.
- Legacy v1/v2 score comparisons are now blocked with a re-analysis prompt; unmodified old saved analyses remain historical.
- **Not verified here:** full `mvn clean test`, actual JavaFX launch/screenshot, Tesseract on macOS, Open Food Facts/PubMed network, OpenAI/Ollama live responses, historical Git commit evidence, final video.


## Horizon+ Micronutrient Atlas and release audit (2026-11-15)

- Micronutrient amounts now persist by name and unit for vitamin C, vitamin D, calcium, iron, potassium, magnesium and B12. Legacy saved JSON defaults all seven amounts to unreported rather than zero.
- Added complete editable JavaFX Micronutrient Atlas and read-only result tiles, plus CLI entry and printout. Dashboard completeness expanded from 10 to 17 fields.
- Updated normalization, serving math, text/HTML reports, OCR, Open Food Facts imports, comparison, prototype scoring and data-quality validation.
- Fixed comparison guards to reject historical scoring formula v2 vs current v3; the banana example uses illustrative reported micronutrient amounts.
- Java 21 syntax parse: 93 Java source + test files, zero parse errors.
- Internal backend/CLI compile against third-party stand-ins: successful.
- Offline focused tests: 38 passed (9 newly added MicronutrientPipeline tests + 29 related pre-existing checks); not a full Maven build.
- Unverified here: Maven dependencies, real Jackson saved JSON / remote API response deserialization, JavaFX runtime on macOS, Tesseract installed on Mac, remote data/LLM services, genuine Git and demonstration/video artifacts.
