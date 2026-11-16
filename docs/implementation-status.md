# NutriLens AI — Stage 2 implementation status (development, not final submission)

Last reviewed: 2026-11-14. Feature status is based on the source code and local checks, not full end-to-end release verification.

| Stage 1 ID | Feature | Status | Current implementation / gap |
|---|---|---|---|
| F01 | Label and barcode scanning | Functional prototype | Tesseract and ZXing, GUI + barcode CLI; OCR reliability and image preprocessing remain |
| F02 | Manual entry + OCR correction | Functional prototype | Editable GUI plus CLI manual entry; review extracted values before scoring |
| F03 | Nutrition analysis | Functional prototype | Per 100 g/mL normalization, nullable values; consistency audit still needed |
| F04 | Ingredient parsing | Initial implementation | `IngredientParser` extracts labels; complex ingredients need more validation |
| F05 | Research retrieval | Initial implementation (unverified live) | NCBI PubMed ESearch/ESummary metadata; up to five article titles, journal/date, PMID, links in GUI/CLI |
| F06 | Evidence evaluation | Not implemented | Read source methods/results, evaluate quality, and develop grounded evidence summaries; article titles are not evidence grades |
| F07 | Deterministic score | Provisional | Strategy/engine in place; numerical cutoffs and per-serving basis must be validated |
| F08 | Score explanation | Partial | Deterministic factor breakdown and provisional limitation; no sourced interpretation |
| F09 | Product comparison | Functional prototype | Repository-based comparison in CLI/GUI, mixed units rejected; UI labels need audit |
| F10 | Ingredient Q&A | Model-based prototype | General ingredient explanations and product-context Q&A using live API if configured; no retrieval |
| F11 | Contextual chatbot | Partial | Single product-context question, no persistent multi-turn conversation memory |
| F12 | Saved analysis history | Functional prototype | JSON repository, save/list/find/delete, CLI/GUI |
| F13 | Alternative recommendations | Not implemented | Candidate discovery and ranking required |
| F14 | Custom serving calculator | Functional prototype | Both g and mL; GUI/CLI use product unit |

Design patterns in the implementation include MVC-style UI/controller/model separation, Strategy (scoring), Facade (analysis workflow), Observer (progress), Adapter (OCR, barcode, Open Food Facts, and LLM). Review UML and use case traceability against Stage 2 marking requirements before submission.

**Verification note:** The newly added AI integration has a local `javac` smoke test and offline fake-client tests, but the complete Maven build and live network call must be rerun on the student's Mac. See `README.md` and `CHANGES-2026-11-14.md`.

## PubMed source-retrieval milestone (2026-11-14)

- `PubMedEvidenceAdapter`: public NCBI ESearch + ESummary queries, HTTP timeouts, input validation, PMID-based URLs. No OpenAI key or paid LLM request for this path.
- `IngredientEvidenceSource` and `ResearchCitation`: interface and typed result model.
- `IngredientResearchAgent`/controller/factory: source retrieval is available separately from unverified LLM explanations.
- CLI option 11, JavaFX "Find Research (PubMed)" button. Article metadata is shown as a research lead, never as proof of health effects.
- Added unit tests for PubMed JSON parsing and a fake source-injection test; no outbound network calls in these tests.

**Verification still needed:** Maven/JUnit and JavaFX on macOS; NCBI internet availability and relevance of search results. F06 research grading and source-backed LLM synthesis remain pending.

### F06 first slice — reviewed ingredient-risk assessment (2026-11-14)
- Added structured `IngredientRiskReport`, `RiskFinding`, `RiskReference` and `IngredientRiskAssessmentService`.
- First reviewed source-linked profile: **citric acid / E330**; distinguishes customary additive use from acidic beverage dental-erosion considerations.
- Added JavaFX **Assess Ingredient Risk (Evidence)** and CLI **option 12**, no OpenAI key required.
- Assessments for other ingredients correctly report **UNASSESSED**; this is a limited curated prototype, **not** a generalized automatic risk classifier or medical advice. PubMed searches remain separate from evidence evaluation.
- Local Java 21 compile/smoke tests passed for the new standalone risk classes; full Maven tests must be run on macOS.
