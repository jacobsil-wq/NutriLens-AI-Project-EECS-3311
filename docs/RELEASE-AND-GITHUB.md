# Large, meaningful releases and GitHub workflow

Every release should change source or tests in a cohesive, substantive way. In this release the quality checker, report generator, OCR fallback, per-100-mL lookup, optional LLM adapter, CLI parity, and JavaFX UI were implemented together. This documentation does **not** claim commits have been created or pushed.

## Preserve existing Stage 1 history

A downloaded ZIP does not include your local `.git` history. Do not create a new repository if the course requires the original Stage 1 public repository. Instead, **copy the updated source files into your existing GitHub clone** (review differences), and then commit and push the actual changes.

A sensible breakdown of genuinely distinct contributions (all today's date) would be:

1. `feat: add nutrition label data-quality audit and inline GUI review`
2. `feat: improve OCR and barcode per-unit normalization with tests`
3. `feat: offer Ollama local LLM option and safe readiness diagnostics`
4. `feat: export branded, accessible analysis reports`
5. `docs: add implemented UML, report draft and demo instructions`

These are suggestions for authentic, reviewable development units. **Do not backdate commits or manufacture Git history.** The course's October 20-November 9 weekly windows have already elapsed; new commits cannot satisfy those historical windows retroactively.

## Verify before committing

```bash
conda activate nutrilens-ocr
mvn clean test
mvn javafx:run
bash scripts/preflight.sh
```

Check the repository and README for accidental keys. Never show the token in screenshots or recordings. Record actual demonstration videos and add their timestamps to the final report. Upload the report and source code to the same public repository and verify access.
