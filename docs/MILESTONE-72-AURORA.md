# Milestone 72 — Aurora interface and usability

**Status:** estimated 72% of the whole Stage 2 project. This is a planning estimate, not a grading percentage. The new JavaFX interface requires a macOS runtime check.

## What changed

The previous vertical form has been replaced by a more distinctive, dark-first desktop workspace. The redesign uses existing JavaFX 21 controls and a dedicated stylesheet (`src/main/resources/ca/yorku/nutrilens/ui/nutrilens.css`); **no external UI or font library** is required. Existing OCR, barcode, report, history, comparison, and ingredient research workflows remain connected to the same controller.

- Fixed left navigation rail, branded header, large editorial hero, and dedicated import cards.
- Side navigation scrolls to scan, nutrition, saved history and ingredient research sections.
- Nutrition studio stays editable and supports g/mL serving quantities and total vs added sugar.
- Analysis panel displays the prototype 0–100 score as a circular arc, with data-availability count and non-normative macro composition bars.
- New `NutritionDashboardMetrics` utility and three offline tests. `0` is a reported value; `null` remains unknown. Proportions are based on gram amounts, not nutritional goals or safety claims.
- Light and dark themes, with the user's selected theme stored in local Java preferences.
- JavaFX dialogs for history, comparison selectors, ingredient review and AI prompts receive the matching dark/light stylesheet; the comparison window matches the dashboard as well.
- Copy the visible report to the clipboard. Existing export-to-`.txt` feature remains.
- Keyboard accelerators: Cmd/Ctrl+Enter (analyze), Cmd/Ctrl+S (save analysis), Cmd/Ctrl+Shift+C (copy report).
- Existing invalidation rule remains: changing a field clears the prior analysis, so a stale result cannot be saved as matching the new input.

## How to run on Mac

```bash
conda activate nutrilens-ocr
mvn clean test
mvn javafx:run
```

The Tesseract test requires the OCR executable on `PATH`. If Tesseract is not installed system-wide, launch Maven inside the same Conda environment that contains it. External PubMed/Open Food Facts searches need internet access; OpenAI chat/synthesis also requires API account access and available usage capacity.

## Visual test checklist

1. Open the GUI on the 13-inch Mac display and confirm both primary cards fit at the window's minimum size.
2. Test left-side navigation links and both scan/import cards.
3. Switch light/dark mode, close and reopen the app, verify the theme is remembered.
4. Analyze a manually entered product, check circular score arc, known-field count and the three macro bars.
5. Verify a reported nutrient value of `0` counts as *known*, while an empty value remains *unknown*.
6. Edit a nutrition field after analysis and confirm the score clears and saving requires reanalysis.
7. Copy a report, paste into TextEdit; also test exporting the report.
8. Open history, comparison, risk/AI prompts and confirm themed dialogs. Test evidence-only mode without API credits.

## Verification in the build environment

- Java 21 syntax parsing completed with 0 parse errors across **73 Java files** (source + tests).
- Three new `NutritionDashboardMetricsTests` passed using a local, minimal JUnit-compatible harness.
- CSS brace and resource-path checks passed.
- The full Maven dependency build and native JavaFX rendering could not be executed in this environment; **do not assume the GUI is runtime-verified** until it launches on macOS.

## Remaining work

The 72% estimate still includes substantial outstanding work: full Maven/UI regression testing, broader evidence-reviewed ingredient profiles beyond citric acid, live AI account verification after the earlier 429 response, meaningful multi-turn AI interaction, further OCR reliability, scoring validation and written submission/demo artifacts. Macronutrient bars and heuristic scores are informational UI components, not medically validated advice.
