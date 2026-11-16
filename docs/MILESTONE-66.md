# Stage 2 development milestone — estimated 66%

This number is a **planning estimate**, not a verified rubric score or proportion of complete requirements. The project still requires a full Maven build on the author's Mac, API smoke tests, and submission artifacts.

## Changes from the previous risk-assessment ZIP

### F03 / F07 / F14: consistent nutrient modelling and provisional scoring
- `NutritionFacts.totalSugarG` is now a **distinct nullable field**, not added sugar. Previous gram-based and serving-basis constructor signatures still work.
- The `NutritionParser`-recognized total sugar value is preserved through `ParsedNutritionLabel.toProduct`, JavaFX manual entry and OCR, JavaFX/CLI product display, and the serving calculator.
- The Open Food Facts barcode adapter maps `sugars_100g` into total sugars without guessing at added sugar.
- Nutrient validation checks finite nonnegative total sugar and rejects added sugar greater than total sugar or total sugar greater than carbohydrates when both values are known.
- The prototype scoring strategy now normalizes to 100 g or 100 mL *before* applying its illustrative thresholds, preventing its score from varying solely because the label chooses 40 g vs 100 g. It remains an **illustrative, unvalidated** scoring heuristic; mixed-unit scoring is not comparable. **Total sugar is not automatically penalized as added sugar**.
- `ParsedNutritionLabel.toProduct` now supports a parsed 250 mL label without interpreting millilitres as grams.

### F09: more accurate comparisons
- `ComparisonResult` carries its normalization unit and both GUI and CLI label the comparison as per 100 g or per 100 mL.
- Total sugars are included in nutrient comparisons, with null preserved as unavailable.
- Mixed grams/millilitres comparisons remain prohibited without density information.

### F13: possible alternatives from SAVED history (partial implementation)
- New `SavedProductRecommendationService` compares normalized nutrients with the user's **already saved** analyses and lists up to five nearby nutrient profiles.
- The current product and other-unit products are excluded. At least three common reported nutrient fields, including a core macronutrient/calorie field, are required. Missing values are not zeros.
- The service returns transparent side-by-side differences and a strong disclaimer. This is **not an internet-wide product recommendation engine**, food-equivalence check, or health ranking.
- JavaFX **Saved Alternatives** button and CLI **option 13**.

### F06: product ingredient evidence coverage (partial)
- New `ProductRiskScreeningService` evaluates each distinct ingredient against existing reviewed risk profiles.
- Reports the count of **reviewed** vs **unassessed** ingredients, with sources for reviewed profiles. It does **not** infer an overall product safety score or classify unknown ingredients as unsafe.
- JavaFX **Screen Product Ingredients** button and CLI **option 14**.
- Only citric acid/E330 has the reviewed profile from the preceding release. Wider evidence-based coverage remains to be built.

## How to run on the project author's Mac

```sh
conda activate nutrilens-ocr
mvn clean test
mvn javafx:run
```

CLI:

```sh
mvn compile exec:java -Dexec.mainClass=ca.yorku.nutrilens.ui.NutriLensCLI
```

**Manual smoke tests**
1. OCR the previously tested 250 mL, 22 g total sugar label. Verify `Serving amount` = `250.0`, `MILLILITRES`, **Total sugars** = `22.0`, and **Added sugar** remains blank.
2. Analyze a manually entered product with 100 g serving, total sugar 10 g, added sugar blank. Save it, reopen from history and verify total sugars are still 10 g. Existing older saved records should still load with `totalSugarG=null`.
3. Compare two saved gram-based products and verify `per 100 g` headings and the Total sugars row. Repeat with two liquid products and verify `per 100 mL`.
4. Save two products with comparable nutrients (same unit), analyze another, select **Saved Alternatives** / CLI option 13. Verify it lists saved products only and explains differences. Mixed units should not be suggested.
5. Analyze a product whose ingredient list includes `Citric acid, oats`, then select **Screen Product Ingredients** / CLI option 14. It should show one reviewed and one unassessed ingredient, with no overall safety rating.
6. Use the separate AI explain function only if an authorized OpenAI key with API credits is configured; prior HTTP 429 is **not** fixed by this milestone.

## Testing completed in this environment

- All 67 Java source/test files passed a Java 21 **syntax parse**.
- Domain model, services, scoring, CLI, controller, and agent compiled with Java 21 using temporary dependency placeholders for external services/annotations.
- Nine new offline JUnit-style tests covering servings, saved alternatives, product evidence coverage, and consistency ran through a temporary JUnit-compatible assertion harness.
- Full Maven dependency resolution, JavaFX runtime, Tesseract, actual Jackson JSON round trip, and live Open Food Facts/OpenAI/PubMed API flows **could not be verified here**; run `mvn clean test` on the Mac.

## Remaining before completion

- Improve OCR on curved/cropped labels; finish GUI usability and error handling.
- Expand reviewed risk profiles beyond citric acid and evaluate study *content*, not PubMed title matches.
- Incorporate validated evidence into live AI explanations and verify a successful paid API request (earlier HTTP 429 indicated lack of availability).
- Extend F13 beyond locally saved items with product-category matching and safe external search.
- Recalculate or distinguish scores stored under the prior per-serving prototype method; old saved scores reflect the earlier algorithm.
- Verify five design patterns in code, final diagrams, report, demo video, and GitHub submission.

## Integrated research, risk, and AI workflow (next milestone)

The updated source bundle adds a unified ingredient investigation action (GUI button
**Integrated Research + Risk + AI** and CLI option **15**) as well as an
`IngredientEvidenceBrief` model and seven new offline integration tests.

* **Reviewed evidence:** a structured profile with pre-curated references;
  currently the reviewed profile covers citric acid/E330. Other ingredients
  remain explicitly **unassessed**. Source profiles are not checked live.
* **PubMed leads:** up to five live food-related article *metadata* records,
  labeled as unreviewed research leads. Their titles cannot be counted as
  evidence proving a risk claim.
* **Optional AI synthesis:** only available when the ingredient has a curated
  reviewed profile; the model is provided solely the curated findings and
  their cited sources, not unreviewed PubMed search titles. Users explicitly
  opt into this API call. An OpenAI HTTP 429 does not prevent the reviewed
  report from being displayed.
* **Failure handling:** unavailable PubMed data does not remove the reviewed
  profile. A missing OpenAI key or exhausted credits does not remove the
  reviewed profile or search leads.

Run `mvn clean test` on your Mac (activate `nutrilens-ocr` to include Tesseract
on PATH) and `mvn javafx:run`. Choose **Integrated Research + Risk + AI**, enter
`Citric acid`, and select **Evidence only** to test without OpenAI credits.
For the CLI, run:

```sh
mvn compile exec:java -Dexec.mainClass=ca.yorku.nutrilens.ui.NutriLensCLI
```

Select option 15. Live PubMed calls and JavaFX controls still require verification
on the user's machine.
