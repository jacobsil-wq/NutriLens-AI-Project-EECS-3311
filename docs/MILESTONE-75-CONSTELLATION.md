# Milestone 75 — NutriLens Constellation

**Estimated project progress: 75% (provisional).** This is a planning number, not an assessment score; a complete Maven/JavaFX run is still needed on the Mac.

## New visual identity

- New original scanner/aperture/leaf logo, supplied as PNG resources at 64, 128, 256, 512 and 1024 pixels in `src/main/resources/ca/yorku/nutrilens/ui/`.
- The same logo is integrated into the top bar, hero artwork, separate AI chat window and native stage icon.
- Stronger design system: teal-to-violet highlights, high-contrast typography, new report/insight cards, compact action controls and coordinated dark/light themes.
- New dashboard insight tiles: known nutrition fields, local analysis count and a reminder that research discovery is not the same as evidence appraisal.
- Quick access to Product Chat from the hero, header, ingredient-tools panel and sidebar.
- Existing JavaFX controls are retained, so the toolchain and the working label/barcode flows do not need replacing.

## Expanded AI and evidence functionality

### Product Chat — F11

- In-memory multi-turn session keeps up to six successful Q&A exchanges for one product.
- Product data, known/unknown nutrient values and earlier conversation turns travel with follow-up questions.
- Analyzed-product change resets the session. Failed API requests (such as HTTP 429) are not appended as successful turns.
- A bounded prompt explicitly distinguishes label observations from evidence. Only manually reviewed profiles listed in the current product's ingredients are supplied as reviewed sources.
- Product Chat is available in a separate GUI window and CLI option **17**. Type `/reset` or `/back` in the CLI; use **New conversation** in the GUI.
- Chat is **not persisted** into saved history and never makes an OpenAI call without being triggered by the user. There is no OpenAI key in the project.
- UI copy explicitly states that a model response is not independently verified research.

### Ingredient evidence coverage — F06

- Manually reviewed profiles expanded from citric acid (E330) to include **ascorbic acid / vitamin C (E300)** and **sodium benzoate (E211)**.
- Regulatory references: FDA 21 CFR 182.3013, FDA 21 CFR 184.1733, WHO/FAO JECFA additive evaluations, and FDA's beverage formulation investigation. Review citations and currency before submitting a report.
- The ingredient-screening output notes a formulation question when **both** sodium benzoate and ascorbic acid appear in the ingredient list. It **does not** claim that any particular product contains benzene, determine a concentration, or assign a risk score.
- All other ingredients remain **UNASSESSED** rather than receiving a fabricated risk grade.
- The current source-linked assessments are educational summaries of use conditions, not advice about an individual's diet or health.

## Verification performed in the authoring environment

- Java 21 compiler parser: **76 Java source/test files; 0 syntax errors**.
- Local Java 21 compilation: production backend and CLI against explicit *placeholder implementations* for unavailable third-party libraries.
- Locally run new tests via minimal JUnit-compatible runner: **11 passed** (multi-turn history, product reset, failure handling, prompt boundaries, E300/E211 aliases and source references, formulation note).
- PNG asset validation and ZIP integrity checks are recorded in the release checklist.
- **Not yet verified:** complete Maven/JUnit run against real dependencies, native JavaFX rendering, Tesseract/ZXing/OFF live access, live PubMed access, working OpenAI API credentials and actual JSON round-trip regression on the author's Mac.

## Verify locally

```bash
conda activate nutrilens-ocr
mvn clean test
mvn javafx:run
```

1. Inspect the new logo in the header and hero; change dark/light themes.
2. Analyze a product with named ingredients, then click **Product Chat · Follow-ups**.
3. Ask a question, then a follow-up; observe that the previous exchange is included in context. API usage/credits are needed for these requests.
4. Click **New conversation**, then start a new product and confirm chat history no longer follows the old product.
5. Open **Assess Ingredient Risk** and try `Ascorbic acid`, `Sodium benzoate`, and an unknown ingredient.
6. Screen a product with `water, sodium benzoate, ascorbic acid`; confirm the conditional note contains a source and does not claim a product-specific verdict.
7. Re-test OCR, barcode scanning, saved history, comparison, serving scaling and file exporting.
8. Test CLI option 17, including `/reset` and `/back`.

## Work still outstanding

- Full native/regression testing and UI layout fixes based on actual Mac screenshots.
- Working live LLM call (earlier HTTP 429 was not resolved); account billing and rate limits are outside this source code.
- Better real-photo OCR preprocessing, ingredient-study appraisal beyond a few curated profiles, and scored-heuristic limitations.
- Final repository, UML/sequence diagrams, report and video submission verification; don't claim historical Git activity if it wasn't performed.
