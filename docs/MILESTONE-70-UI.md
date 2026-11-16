# NutriLens AI — modern desktop interface milestone

## Why the GUI is still JavaFX

The existing OCR, barcode, save/history, and AI actions are already implemented in JavaFX. A direct migration to Swing or Kotlin Compose would mean rewriting most GUI code, increasing regression risk. This milestone keeps JavaFX as the rendering engine but **replaces the cramped form styling with a dashboard layout and a dedicated stylesheet**. It uses no extra Maven dependencies.

## Changes

- Light/dark mode toggle, modern card-based dashboard, typography, grouping, and spacing.
- Desktop two-column workspace: nutrition inputs left, current analysis/results right.
- Upload Food Label and Scan Barcode Image buttons appear immediately under the introduction.
- Grouped actions for saved history/comparisons/alternatives and ingredient research/risk/optional AI.
- Current product, serving unit, and **prototype** nutritional score summarized above the report.
- Editable nutrition fields remain correct for either grams or millilitres.
- Loading a saved product restores its editable form; barcode imports populate the same fields.
- Editing values after analysis invalidates the previous result, preventing accidental saving or Q&A on stale data.
- Export the currently visible GUI report to UTF-8 `.txt`, or CLI option 16 to export last analysis.
- `ReportExportService` with three new unit tests.

## How to run

```sh
conda activate nutrilens-ocr
mvn clean test
mvn javafx:run
```

For CLI:

```sh
mvn compile exec:java -Dexec.mainClass=ca.yorku.nutrilens.ui.NutriLensCLI
```

Choose **16** to export the last analysis as a text report.

## Test checklist on macOS

1. Launch JavaFX; check dashboard layout with both light and dark modes.
2. Analyze a manually entered product; confirm name, score, and status update.
3. Edit its fat or protein value; verify the prior result is invalidated and Save requests a fresh analysis.
4. Upload a bilingual nutrition label; ensure the serving unit, total sugars, and other recognized fields populate.
5. Scan a barcode; verify fields and summary show the imported product.
6. Save analysis, reopen via View History, check editable inputs match it.
7. Export the displayed report as `.txt` and reopen the file in a text editor.
8. Test saved-product comparison, evidence review, PubMed, and optional AI independently.

## Verification performed in the build environment

- Java 21 compiler parsing: 71 Java source/test files; zero syntax errors.
- CLI plus new `ReportExportService` compiled against previously prepared placeholder builds of the project dependencies.
- Report-export smoke tests: UTF-8 writing/reading, nonempty validation, and distinct total/added sugar formatting.
- Full Maven dependency resolution, native JavaFX launch, Tesseract, and live APIs were **not** run here; verify on your Mac.

## Important limitations

- This is still **JavaFX with a new UI design**, not a change of GUI framework.
- Old scores in previously saved JSON may reflect earlier prototype scoring methods.
- Ingredient evidence is still curated for citric acid/E330 only. General AI explanations require functioning OpenAI API access; HTTP 429 remains a possible billing or rate limit issue.
- Exported plain-text reports are copies of the visible information; they are not signed, medically validated, or a substitute for original cited research.
