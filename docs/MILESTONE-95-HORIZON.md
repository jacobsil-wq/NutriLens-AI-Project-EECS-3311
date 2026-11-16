# NutriLens Horizon — scoring, dashboard, validation

## What changed

1. **Fixed the displaced score ring.** The old JavaFX partial `Arc` changed its layout bounds as the arc grew. The new 176×176 `Canvas` paints both track and segment from the same `(18,18,140,140)` bounding circle, regardless of value. Circular end caps, centered label, and teal → sky → violet gradient.
2. **Transparent scoring prototype v2.** Base 62, capped positive fibre/protein/selected micronutrient terms, deductions for *reported* added sugars/sodium/saturated fat. No arbitrary calorie or ingredient-count deductions. Fixed per-100 g/mL basis. Missing inputs remain unknown, not zero, and mark the score provisional.
3. **Explicit food context.** New `FoodCategory` option allows a user to identify a whole fruit/vegetable, whole grain/legume, nuts/seeds, or unspecified/other food. It is not inferred from a name or a barcode. Context is persisted in saved `Product` JSON with a safe default of `UNSPECIFIED` for existing records.
4. **Banana regression example.** GUI button and CLI option 21 load illustrative values per 100 g, including 12.2 g naturally occurring total sugars and `null` added sugars. The score exceeds 80 only with an explicitly selected whole-fruit context, and stays provisional because key fields are unavailable. This is not a clinical or nutritional recommendation.
5. **User-facing methodology.** A styled card highlights factors that influenced the score; detailed information is accessible from a dialog. HTML reports identify the declared food context and limitations.

## Source rationale / limitations

- FDA: Added sugars and total sugars are distinct; naturally occurring sugars in intact fruit are not added sugars: https://www.fda.gov/food/nutrition-facts-label/added-sugars-nutrition-facts-label
- Health Canada: Naturally occurring sugars in intact fruit/vegetables differ from free sugars, including juice: https://www.canada.ca/en/health-canada/services/food-guide/explore/dietary-guidelines/section-2-foods-beverages-that-undermine-healthy-eating.html
- WHO: Dietary patterns should value adequacy, balance, moderation, and diversity; no single nutrient score can replace context: https://www.who.int/news-room/fact-sheets/detail/healthy-diet

**The numeric weights are ORIGINAL illustrative design choices, not FDA/WHO thresholds, Nutri-Score, or a validated clinical instrument.** The formula should not be used to prescribe diets, shame food choices, or diagnose health problems. Scores across categories are not directly interpretable as personal recommendations.

## New checks

`mvn clean test` plus the two new `ContextAwareScoringTests` and `FoodCategoryCompatibilityTests`. The latest bundle includes a static Java 21 parser check and a local offline scoring harness. Native JavaFX and real Jackson JSON load/save still require Mac verification.

## Final submission checklist

- Run full Maven suite and JavaFX on the target Mac, verify ring at 0, 54, 90, and 100 points and both themes.
- Reopen older `~/.nutrilens/analyses.json` history before changing or deleting it; back it up first. Old v1 scores remain historical; comparisons with v2 require re-analysis.
- Test OCR/Tesseract, barcode/OpenFoodFacts, PubMed, save/open/delete, CLI examples, product comparisons, and AI or documented graceful fallback.
- Verify GitHub repository, weekly history, actual demonstrations, report, all design patterns, and evidence citations; do not represent unperformed tests as passed.
- Stage 2 grading depends on the course rubric, not the percentage displayed in development notes.
