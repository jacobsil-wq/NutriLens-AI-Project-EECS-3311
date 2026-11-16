# Micronutrient Atlas — Final Implementation Addendum

**Release:** Horizon+ (November 15, 2026)
**Status:** Code integrated; **full Mac Maven, JavaFX, network and persistence tests still require verification**.

## Why this upgrade was needed

The earlier project stored all micronutrient information in one optional `selectedMicronutrientsDvPercent` number. This could not preserve an actual printed amount, distinguish reported zero from unavailable, or support serving adjustments per nutrient. The new `Micronutrients` record stores seven separate per-serving amounts, using explicit units:

| Nutrient | Unit | Input source | Normalization | Display / export |
|---|---|---|---|---|
| Vitamin C | mg | Manual, OCR, Open Food Facts | Per 100 g or 100 mL | GUI/CLI/HTML/text |
| Vitamin D | mcg | Manual, OCR, Open Food Facts | Per 100 g or 100 mL | GUI/CLI/HTML/text |
| Calcium | mg | Manual, OCR, Open Food Facts | Per 100 g or 100 mL | GUI/CLI/HTML/text |
| Iron | mg | Manual, OCR, Open Food Facts | Per 100 g or 100 mL | GUI/CLI/HTML/text |
| Potassium | mg | Manual, OCR, Open Food Facts | Per 100 g or 100 mL | GUI/CLI/HTML/text |
| Magnesium | mg | Manual, OCR, Open Food Facts | Per 100 g or 100 mL | GUI/CLI/HTML/text |
| Vitamin B12 | mcg | Manual, OCR, Open Food Facts | Per 100 g or 100 mL | GUI/CLI/HTML/text |

## Source-specific treatment

- **OCR**: recognises literal mg/mcg/µg/ug quantities. Values like `Vitamin C 35%` are not translated into mg because `%DV` depends on regulatory context. Optical recognition is imperfect, and values require manual review.
- **Open Food Facts**: `nutriments` normalized `_100g` / `_100ml` amount fields are documented in grams. This project converts gram values to mg or mcg as appropriate, and leaves missing properties `null`.
- **Manual entry**: blank fields are `null`, numeric zero means a reported zero, and negative or non-finite values are invalid.
- **Saved JSON**: the optional nested `micronutrients` property defaults to an all-unreported record on old files. Legacy constructors and the aggregate DV input remain available, but are not added on top of named micronutrient scoring.

## Nutrition scoring policy — prototype v3

The score remains **an illustrative, not validated, educational formula** using a fixed per-100 g/mL basis. It does not penalize naturally occurring total sugars as though they were added sugars. Named micronutrients contribute at most eight points *total*, each at most two, using published Canadian nutrition-label reference values; they are neither a personalized daily allowance nor evidence that a food is healthy in isolation. Aggregate legacy `%DV` is considered only when no named amount is available.

The explicit whole-fruit/vegetable category remains a user selection, never inferred from the product name. The banana demo uses illustrative nutrient values and stays provisional when fields are unreported. Cross-version comparisons between v1, v2 and v3 scores are blocked until re-analysis.

### References

1. Health Canada, *Nutrition Labelling - Table of Daily Values* (general-column values): https://www.canada.ca/en/health-canada/services/technical-documents-labelling-requirements/table-daily-values/nutrition-labelling.html
2. Open Food Facts, *Product Nutrition Schema*: https://openfoodfacts.github.io/documentation/docs/Product-Opener/schemas/schemas/product_nutrition/

## Test evidence

- Java 21 parser checked **93 Java files** without syntax errors.
- Revised backend / CLI / Open Food Facts adapter compiled with **temporary external dependency stand-ins**, not with Maven.
- **38 focused offline tests passed** on November 15, including serving-size invariance, banana category scoring, micronutrient units, OCR parsing, report generation, comparison guards, and quality review.
- Tests for real Jackson JSON persistence and Open Food Facts JSON response deserialization have been written, but cannot be verified here without Maven dependencies.
- Native JavaFX rendering and actual end-user task flows were not tested in this container.

**Next actions on the owner's Mac:** activate OCR env; run `mvn clean test`; run GUI; confirm Micronutrient Atlas appears in both themes; import a real label; save/reopen records; export report; run CLI; verify authorized AI access separately. Collect screenshots, GitHub commit history and recorded video evidence. Do not claim a verified public submission solely from this ZIP.
