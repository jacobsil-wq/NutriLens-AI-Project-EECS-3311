# NutriLens Finale — large-batch development release

This release implements a substantive group of reliability, usability, AI-provider and submission improvements. **An 85% planning estimate is not proof of rubric completion**. In particular, live LLM functionality, video footage, the public GitHub repository and the user's Mac-based full Maven/JavaFX tests remain externally verifiable work.

## New or expanded functionality

1. **Live nutrition quality checks** (`ProductDataQualityService`): distinguish warnings from impossible cross-field values; report data completeness, missing ingredient lists, unknown added sugar and unit-dependent macro checks. Integrated into the GUI workspace and CLI 18. No health or body-goal targets.
2. **Designed HTML reports** (`HtmlAnalysisReportService`): branded, offline, print-friendly, self-contained reports with escaped user-supplied text, declared unknown values, score-factor breakdown and a quality-check section. GUI export and CLI 19. A browser can print the file to PDF.
3. **Multi-pass OCR** (`TesseractOCRAdapter`): automatically consider page segmentation modes 3/4/6 when recognition is incomplete; choose the best text candidate by confidence and coverage of label-relevant words. No nutrient values are fabricated, and user correction is still required. `TESSERACT_PATH` can target the Conda executable.
4. **Liquid-aware barcode imports** (`OpenFoodFactsAdapter`): use per-100-mL nutrient fields if supplied; otherwise retain per-100-g rather than guessing a density. Continue keeping total sugar distinct from added sugar. Offline regression fixtures added.
5. **Local LLM option** (`OllamaLLMAdapter`): choose `NUTRILENS_LLM_PROVIDER=ollama` to use a downloaded model locally without paid OpenAI API calls; the original OpenAI provider remains default. An Ollama server/model must be installed by the user, and no successful local model run has yet been verified.
6. **API error explanation** (`OpenAILLMAdapter`): distinguish HTTP 429 insufficient credits from request throttling where the API provides an error code; no sensitive response body is displayed.
7. **Local service diagnostics** (`ServiceDiagnostics`): inspect whether an API key is configured, whether Tesseract exists on PATH and which LLM provider is selected, without revealing secrets or making a paid call. GUI and CLI 20.
8. **A fresher and more usable GUI**: upgraded dark styling, stronger call-to-action, improved keyboard focus, decorated quality status, scrollable navigation for smaller windows, branded report export and contextual action tooltips. All existing GUI actions remain connected.
9. **CLI improvements**: manual entry now accepts `g` and `mL` and exposes new features through options 18–20.
10. **Submission preparation**: current class/use-case/sequence UML, 14-feature mapping, report draft, demo checklist and remaining verification tasks.

## Verification evidence

- `java --release 21` syntax parsing for source/tests completed on the development host.
- Pure-Java focused tests for data quality, HTML escaping/export, service diagnostics and TSV parsing completed locally.
- Backend and CLI compilation using explicit external-library placeholders; **not** a substitute for a real Maven build.
- Real Tesseract command was exercised on supplied clean and difficult images; no promise of universal OCR accuracy.
- `mvn clean test`, actual Jackson JSON, JavaFX styling, live OpenFoodFacts/PubMed requests and local/remote LLM calls must be verified on macOS with installed dependencies.

## Required user steps

```bash
conda activate nutrilens-ocr
mvn clean test
mvn javafx:run
mvn compile exec:java -Dexec.mainClass=ca.yorku.nutrilens.ui.NutriLensCLI
```

For free local AI inference, after independently installing Ollama and pulling an appropriate model:

```bash
export NUTRILENS_LLM_PROVIDER=ollama
export OLLAMA_MODEL=llama3.2
mvn javafx:run
```

Check the GUI **System status** feature if local tools are not found. Do not put API keys in the repository or screenshots.

## Completion limitations

The Stage 2 instructions set historical weekly commit windows and a November 10, 2026 deadline. No ZIP file or new commit today can retroactively satisfy those windows. This update does not claim GitHub pushes, user-recorded demo footage or completed live API verification. The final report contains placeholders where actual user-specific evidence must be added.

See `docs/VERIFICATION-LOG.md` for the latest locally performed checks, and `docs/sample-visual-report.html` for an illustrative branded export. The GUI history window now has a search field and the sidebar scrolls when the window is narrow.
