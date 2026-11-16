# NutriLens AI — Demonstration plan (draft)

**Purpose:** Show real, locally verified functionality; do not present planned features as complete. Capture the final run in an actual JavaFX session on macOS.

## Demonstration flow

1. **Open the Constellation workspace (0:00–0:35)** — show the branded interface, logo, theme toggle and sidebar; explain that the 0–100 score is an illustrative heuristic, not clinical guidance.
2. **Manual label entry and validation (0:35–1:30)** — enter a sample name, 40 g serving and labeled values. Show factor-level score explanation and data completeness; leave one nutrient blank to demonstrate unknown rather than zero.
3. **Image/OCR (1:30–2:15)** — upload a clean nutrition-label image. Review and correct one OCR field, then analyze. Explain that OCR outputs require user verification.
4. **Barcode lookup (2:15–2:55)** — decode a known working barcode image, retrieve product metadata from Open Food Facts, and show how a missing product fails gracefully.
5. **Save, history, comparison and alternatives (2:55–3:45)** — save two compatible products, reopen, compare them on the same unit basis, and show saved-history alternatives.
6. **Evidence assessment (3:45–4:45)** — review E330, E300, E211. Explain the difference between curated profile findings and PubMed title listings; demonstrate the combination note without claiming a product-specific chemical test.
7. **Integrated research and AI (4:45–5:35)** — choose Evidence only (works without OpenAI credits); optionally show a *verified successful* live AI request. If HTTP 429 persists, demonstrate a recorded error and explain remaining access limitation rather than faking the result.
8. **Product Chat and CLI parity (5:35–6:30)** — demonstrate a follow-up question and reset only if live AI works; otherwise show offline session tests and CLI options. Export a TXT report.
9. **Design patterns and tests (6:30–7:15)** — Strategy (`ScoringEngine` / `ScoringStrategy`), Facade (`ProductAnalysisFacade`), Observer (`AnalysisObserver`), Adapter (ZXing/Tesseract/OpenAI/OpenFoodFacts/PubMed), MVC controller. Show `mvn clean test` output and discuss known limitations.

## Before recording

- Redact API keys and personal paths. Remove accidental tokens from Git history if necessary.
- Open the folder containing `pom.xml`; activate the Conda OCR environment.
- Verify full build, GUI, local JSON preservation and network access on the computer used for recording.
- Use truthful live demonstrations only. Update the report with measured results and actual URLs.
