# Stage 1 feedback corrections / Stage 2 architecture tracker

1. **Invalid inheritance removed:** `Product` HAS `NutritionFacts` and `Ingredient` entries. `IngredientEvidence` is associated with specific ingredients; it does not inherit from `ScoreBreakdown`.
2. **Strategy delegation implemented:** `ScoringEngine.calculateScore()` calls `ScoringStrategy.score()`. The default implementation is `StandardScoringStrategy`; tests demonstrate substitution.
3. **Observer behavior implemented:** `ProductAnalysisFacade.addObserver/removeObserver/notifyObservers` broadcasts progress, and both views can subscribe.
4. **Facade:** `analyzeProduct()` works. Image, research, comparisons and alternatives will be added when their associated real services exist; no fake/stubbed responses are counted as implemented.
5. **Adapter:** to implement in a later milestone, with concrete implementations for `OCRProvider`, `ResearchTool`, `ProductSearchTool`, and `LLMClient`. An interface alone does NOT fulfill the Adapter pattern.
6. **History and correction runtime paths:** add dedicated sequence diagrams as those features are completed.
7. **Method naming:** `ResearchAgent.researchIngredient()` calls `ResearchTool.search(query)`. Use the same names in code, UML, and the F05 traceability table when built. F12 must map directly to repository save/load/list/delete.
8. **Stage 1 numerical thresholds absent:** original report specifies score caps only. This prototype uses explicitly illustrative thresholds in `StandardScoringStrategy`; they need justification, nutritional review and agreement before counting as a finalized scientific score.
