# NutriLens AI — Stage 2 Implementation Report (DRAFT)

**As of:** November 15, 2026
**Project:** EECS 3311 Stage 2
**Status:** Substantially implemented prototype; **not yet verified as complete submission**.
**IMPORTANT:** Replace all `[USER TO INSERT]` fields with actual evidence. The course deadline has already passed.

## Project overview and implementation status

NutriLens AI is a Java 21 packaged-food label analysis and ingredient-evidence application. Users can enter or OCR-scan a nutrition label, recognize product barcodes, look up Open Food Facts, normalize quantities per 100 g or 100 mL, calculate an explicitly provisional heuristic score, compare products, save results, search PubMed, and view a small library of reviewed ingredient risk profiles. The application provides both JavaFX GUI and CLI interfaces. OpenAI Responses API integration and an optional local Ollama adapter are implemented behind LLMClient. A successful live model response in this release has not been verified; an earlier OpenAI request returned HTTP 429. An offline evidence-only workflow remains available.

## User-visible new features and changes

Added offline label data-quality checks and warning levels; styled self-contained HTML analysis reports; multi-pass OCR; per-100-mL barcode imports when source fields exist; optional Ollama model selection; improved OpenAI error wording; GUI status and export tools; CLI liquid manual entry and options 18–20. These additions complement the original 14 features. The saved-alternative recommendation scope is narrower than open-market candidate discovery; risk assessments cover E330, E300 and E211 but do not systematically appraise every PubMed study. The score is a heuristic and must not be described as a validated health or safety grade.

## Feature-to-implementation mapping

| ID | Feature | Actual status | Main classes and key methods | Patterns | Video |
|---|---|---|---|---|---|
| F01 | Label / barcode scanning | Implemented (OCR quality varies) | TesseractOCRAdapter; ZXingBarcodeAdapter; ProductAnalysisController.scanLabel/scanBarcode | Adapter; MVC | TBD |
| F02 | Manual label entry / OCR corrections | Implemented | NutriLensGUI editable fields; NutriLensCLI manualEntry; ProductDataQualityService.review | MVC | TBD |
| F03 | Nutrition analysis | Implemented; provisional data possible | NutritionAnalyzer.normalizePer100; InputValidator; ProductAnalysisFacade | Facade | TBD |
| F04 | Ingredient identification | Basic parsing | IngredientParser.parseIngredients; ProductAnalysis.ingredients | Facade | TBD |
| F05 | Research retrieval | Article metadata only | PubMedEvidenceAdapter; IngredientResearchAgent.findResearch | Adapter | TBD |
| F06 | Evidence evaluation | Partial: three curated ingredients; unknown others | IngredientRiskAssessmentService; IngredientEvidenceBrief; ProductRiskScreeningService | Facade | TBD |
| F07 | Deterministic scoring | Implemented prototype heuristic | ScoringEngine; ScoringStrategy; StandardScoringStrategy | Strategy | TBD |
| F08 | Score explanation | Implemented factor contributions | ScoreBreakdown; NutriLensGUI analysis output | Strategy; MVC | TBD |
| F09 | Product comparison | Implemented for matching basis | ComparisonService; ProductAnalysisController.compareSavedAnalyses | MVC | TBD |
| F10 | Ingredient Q&A | Implemented; live LLM success unverified | IngredientResearchAgent.explainIngredient; OpenAILLMAdapter / OllamaLLMAdapter | Adapter | TBD |
| F11 | Contextual product chat | Bounded multi-turn logic; live LLM unverified | ProductChatSession; IngredientResearchAgent.chatAboutProduct; GUI/CLI | Adapter | TBD |
| F12 | Analysis history | JSON persistence implemented | AnalysisRepository; JsonAnalysisRepository; SavedAnalysis | Repository | TBD |
| F13 | Alternative recommendations | Saved-product scope only | SavedProductRecommendationService; ProductAnalysisController | MVC | TBD |
| F14 | Serving macro calculator | Implemented for g and mL | ServingCalculator; ServingBasis; ServingUnit | MVC | TBD |

Each feature flows from GUI/CLI to controller/services, then to models and persisted or displayed outputs. Deterministic features: F02–F04, F07–F09, F12–F14. AI-based/hybrid: F05–F06 (retrieval/curated review), F10–F11 (LLM conditional on provider). F01 is OCR/decoder + deterministic analysis.

## Five design patterns

### Model–View–Controller
**Participants:** NutriLensGUI and NutriLensCLI (view); ProductAnalysisController (controller); Product, NutritionFacts, ProductAnalysis (models).
**Problem and benefit:** Separates interface actions from product analysis and persistence.

### Strategy
**Participants:** ScoringStrategy (interface), StandardScoringStrategy (concrete), ScoringEngine (context).
**Problem and benefit:** Supports replacing the deterministic scoring policy without changing the facade.

### Adapter
**Participants:** LLMClient with OpenAILLMAdapter/OllamaLLMAdapter; OCRProvider with TesseractOCRAdapter; BarcodeScanner with ZXingBarcodeAdapter.
**Problem and benefit:** Hides vendor APIs and command-line processes behind project interfaces.

### Facade
**Participants:** ProductAnalysisFacade coordinating InputValidator, IngredientParser, NutritionAnalyzer, ScoringEngine.
**Problem and benefit:** Provides a single analysis workflow to both user interfaces.

### Observer
**Participants:** AnalysisObserver, ProductAnalysisFacade.addObserver/notifyObservers, GUI progress display.
**Problem and benefit:** Reports progress without coupling the facade directly to JavaFX.

## Design-pattern implementation

The five distinct documented patterns are MVC, Strategy, Adapter, Facade, and Observer. A repository abstraction is also present. See docs/ARCHITECTURE-FINALE.puml and docs/SEQUENCE-WORKFLOWS.puml for participating classes and sequence flows. No Ingredient-to-NutritionFacts or IngredientEvidence-to-ScoreBreakdown inheritance is asserted; these are separate data concepts related by product-analysis workflows.

## AI human collaboration and costs

Implementation assistance used ChatGPT (GPT-6) for architectural review, code generation, testing suggestions and documentation. The application offers OpenAI model gpt-4.1-mini by default (configurable) and an optional local Ollama provider; local model availability and successful calls were not verified here. Exact AI tool token totals, actual billed API charges and the list of assistant interactions must be obtained from the user’s actual provider/platform logs and entered before submission. Do not estimate or invent measured token cost. HTTP 429 is not proof of a successful response.

## Development and verification

On the authoring environment, Java 21 syntax parsing succeeded and focused pure-Java tests for the new quality audit, HTML escaping, diagnostics and OCR TSV parser passed. Existing backend and CLI compiled against explicit third-party placeholders; this does not replace the real Maven dependency build. Tesseract was exercised on an image with a readable bilingual nutrition label and a difficult angled photograph. The real full Maven/JUnit suite, JavaFX GUI, Jackson JSON round trips, server responses, Ollama/OpenAI calls, and external PubMed/Open Food Facts queries require verification on the user’s Mac. Run scripts/preflight.sh and mvn clean test before submission.

## GitHub and weekly commits (pending verification)

The Stage 2 brief requires the same public GitHub repository as Stage 1 and five meaningful commits during each of Oct 20–26, Oct 27–Nov 2, and Nov 3–9, 2026. Repository URL: [USER TO INSERT]. Weekly commit links and counts: [USER TO INSERT FROM ACTUAL HISTORY]. The supplied ZIP does not contain historical .git commits. The due date in the instructions is Nov 10, 2026; commits made afterward cannot retroactively satisfy the earlier intervals. Do not falsify dates or claim a push without evidence.

## Demo videos and final submission (user action required)

The course requires real demonstrations of each implemented feature and each added or replacement feature. URLs and timestamps: [USER TO INSERT]. The supplied docs/FEATURE-DEMO-INDEX.md is a step-by-step capture checklist, not a set of recorded videos. Before submission, verify public repository accessibility, complete source and dependency files, the populated report, safe sample data, accessible video links, and no exposed API keys. The official course submission action and public GitHub push must be performed by the user.

## Remaining work before claiming full completion

- Run `mvn clean test` with real dependencies in the target Mac environment and resolve regressions.
- Verify GUI responsive layout, dark/light theme and all dialogs with actual screenshots.
- Verify a real successful LLM model interaction; if OpenAI credits are unavailable, install and test the optional Ollama local model.
- Verify real PubMed, Open Food Facts and OCR behavior and saved JSON across restarts.
- Review citations, score limitations, Stage 1 deviations, and diagram currency.
- Populate authentic token/cost totals, GitHub commit links, and demonstration video timestamps.
- Push the actual source/report/videos to the same public Stage 1 GitHub repository; verify access.

### Horizon update — contextual educational scoring v2 (2026-11-15)

The updated `StandardScoringStrategy` uses a fixed per-100 g/mL basis, with transparent capped terms and separate treatment of added vs total sugars. It no longer subtracts points because of an ingredient list's length or a food's energy value alone. Optional manually selected `FoodCategory` context distinguishes intact whole foods (e.g., whole fruit) from mixed products without guessing from a name or barcode. Old saved analyses are kept with their original scores, but mixed v1/v2 numeric comparisons are rejected until re-analysis. The GUI now renders the circular score display on a fixed canvas, has a methodology/explanation card, and includes an illustrative banana scenario for the demo. Numerical weights are **course-project prototypes rather than validated dietary guidelines**. Source rationale and regression details: `docs/MILESTONE-95-HORIZON.md`.

**Remaining verification:** run the actual Mac Maven/JavaFX build, confirm real Jackson compatibility, demonstrate live AI with authorized access or a documented offline alternative, and capture genuine repository/demo evidence. This draft report must be reconciled with course submission instructions before submission.


## Horizon+ micronutrient completion addendum — supersedes earlier aggregate-only discussion

The app now carries seven separately reported micronutrient amounts (vitamin C, vitamin D, calcium, iron, potassium, magnesium, B12), including quantity units, validation, OCR import, per-serving normalization, JavaFX editor/Atlas, CLI, comparisons, saved JSON and reports. The nutritional score is **prototype v3**, superseding the v2 wording earlier in this draft, and uses only capped micronutrient contributions; no individual daily requirements or clinical health claims. Regression tests and exact verification limitations appear in `docs/MICRONUTRIENT-FINAL-INTEGRATION.md`.

The remaining user-side evidence (full dependency-resolved Maven test result, native UI screenshot, API logs, final demo recording, accurate GitHub commit activity, and actual repository/public submission link) has not been generated from this chat. Do not mark it verified until the owner checks it.
