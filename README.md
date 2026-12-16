# NutriLens AI — EECS 3311

**An AI-assisted food-label analysis and nutritional scoring application** built with Java 21, Maven, and JavaFX. NutriLens AI offers a graphical desktop interface (GUI) and a command-line interface (CLI) for analyzing nutrition labels, reviewing ingredients and scientific research, comparing saved products, and asking product-aware questions through a configured language model.

**Stage 3** · [Printable report](stage3/stage3-report.pdf) · [Markdown report](stage3/stage3-report.md) · [Ten official Cases and Judge extracts](stage3/evidence/README.md) · [Build and preflight](#8-stage-3-testing-and-reproduction)

The Stage 3 Maven suite passed all 128 tests. The ten official KUMA runs produced four passes, five issues and one insufficient-evidence verdict. The local Case 01 replay is separate from those results. The application provides educational information only.

## 1. Requirements

- **JDK 21** (verify with `java -version`)
- **Apache Maven** (verify with `mvn -version`)
- **Tesseract OCR** for nutrition-label image scanning (verify with `tesseract --version`)
- Internet access for **Open Food Facts** barcode lookup, **PubMed** research retrieval, and cloud AI calls
- **Optional:** an OpenAI API key with available API access, or a locally installed Ollama model, for AI-backed explanations and chat

On the project Mac, Tesseract may be available through the `nutrilens-ocr` Conda environment. You can activate it before launching Maven:

```bash
conda activate nutrilens-ocr
```

If Conda is not installed, use another working Tesseract installation and ensure the executable is on `PATH`, or configure `TESSERACT_PATH` to its executable path. The core application can start without an AI key; only features that make actual model requests require a working AI provider.

## 2. Build and run

Open the **folder containing `pom.xml`** in VS Code or a terminal.

Run the automated tests:

```bash
mvn clean test
```

Start the JavaFX GUI:

```bash
mvn javafx:run
```

Start the CLI (in a separate invocation; close the GUI first if desired):

```bash
mvn compile exec:java -Dexec.mainClass=ca.yorku.nutrilens.ui.NutriLensCLI
```

Optional local checks:

```bash
bash scripts/verify-release.sh    # Requires Maven; runs tests
bash scripts/preflight.sh         # Displays local prerequisites/status; runs tests if Maven is available
```

A passing unit-test run does not prove that your webcam/label image, local GUI, internet services, or paid/local LLM provider all work. Demonstrate these separately.

### Example GUI workflow

1. Select **Upload Food Label**, **Scan Barcode Image**, or enter nutrition data manually.
2. Review extracted data and correct any OCR errors; blank nutrients mean **unknown**, not zero.
3. Select **Analyze nutrition** to see normalized nutrients, micronutrients, the provisional score, and scoring factors.
4. Use **Save Analysis**, **View History**, **Compare Saved Products**, or **Saved Alternatives** as needed.
5. Try **Find Research (PubMed)**, **Assess Ingredient Risk**, and—if a provider is configured—**Explain Ingredient (AI)** or **Product Chat · Follow-ups**.
6. Export a text/HTML report or use **Review label quality** to inspect missing/inconsistent information.

### Example CLI workflow

At the CLI menu, use `1` to enter/analyze a food, `3` to review the current analysis, `5` to save, `6` to view history, `7` to compare saved foods, `11` to search PubMed, and `17` for product-aware chat. Enter `20` to check local services and `0` to quit. The CLI supports barcode-image scanning through option `8`; **nutrition-label image OCR is demonstrated in the GUI**, not by a dedicated CLI menu option.

## 3. Configure AI features safely

The application reads environment variables from the **same terminal session that starts Maven**. The bundled [`.env.example`](.env.example) is **documentation only**; Java does not automatically load it. **Never put a real API key in source code, `.env.example`, a report, screenshots, or GitHub.** API usage and billing are separate from ChatGPT subscriptions.

### OpenAI (cloud provider)

On macOS with `zsh`, set the provider and enter the key without echoing it on screen:

```bash
export NUTRILENS_LLM_PROVIDER=openai
export OPENAI_MODEL=gpt-4.1-mini
read -s 'OPENAI_API_KEY?Paste OpenAI API key (hidden): '
echo
export OPENAI_API_KEY
mvn javafx:run
```

To run the CLI instead, replace `mvn javafx:run` with the CLI command from Section 2. The model must be available to your API project. A successful *configured* status check does not by itself prove that an API request succeeded. HTTP `401` means the credentials were rejected; HTTP `429` may indicate a rate/usage/credit limit. Clear the shell variable when finished:

```bash
unset OPENAI_API_KEY
```

### Ollama (local provider, optional)

Install [Ollama](https://docs.ollama.com/), download a compatible model, and ensure the Ollama server is running. The application expects the local service at `http://localhost:11434`.

```bash
export NUTRILENS_LLM_PROVIDER=ollama
export OLLAMA_MODEL=llama3.2
mvn javafx:run
```

To use the OpenAI provider again, set `NUTRILENS_LLM_PROVIDER=openai` and configure `OPENAI_API_KEY` privately. Actual local-model requests must be tested on the target computer; installing this code does not install Ollama or a model.

## 4. Implemented feature map

The following identifiers match the Stage 1 proposal. See [the feature demonstration index](docs/FEATURE-DEMO-INDEX.md) and the Stage 2 report for the complete feature-to-class/pattern/video mapping.

| ID | Feature | Implemented workflow / scope |
| --- | --- | --- |
| F01 | Scan / Upload Food Label | Tesseract OCR of label images through the GUI; ZXing barcode-image recognition is also available in GUI/CLI. |
| F02 | Manual Entry & OCR Correction | Editable nutrition fields and input validation; OCR values can be reviewed/corrected in the GUI. |
| F03 | Nutrition Profile Analysis | Nutrition values normalized to a 100 g or 100 mL basis, including available named micronutrients. |
| F04 | Ingredient Analysis | Parse and inspect the entered ingredient list. |
| F05 | Scientific Evidence Retrieval | PubMed article metadata, including titles and links; **not** automatic full-paper appraisal. |
| F06 | Evidence Evaluation & Summary | Curated reviewed profiles for citric acid/E330, ascorbic acid/E300, and sodium benzoate/E211; other ingredients may be **unassessed**. |
| F07 | 1–100 Nutritional Score | Rule-based, reproducible prototype score; incomplete data affects interpretation. |
| F08 | Explainable Score Breakdown | Deterministic factors explain how the prototype score was calculated. |
| F09 | Product Comparison | Compare previously saved analyses using compatible serving bases. |
| F10 | Ingredient Question Answering | AI-generated ingredient explanations when a working LLM provider is configured. |
| F11 | Contextual Follow-Up Conversation | Product-aware, in-memory multi-turn AI chat, including session reset. |
| F12 | Analysis History / Saved Products | Local JSON save, load, list, and delete. |
| F13 | Alternative Recommendations | Compare **eligible previously saved products**; not an unrestricted live marketplace search. |
| F14 | Macro Calculator & Serving Adjustment | Scale available nutrient quantities for a custom compatible serving size. |

**Additional Stage 2 workflows:** product barcode lookup through Open Food Facts; ingredient-list risk screening; integrated PubMed + curated risk + optional AI explanation; a seven-field micronutrient atlas; label-data quality checks; styled HTML and text report export; system diagnostics; and an illustrative whole-banana sample.

## 5. Architecture and project structure

```text
src/main/java/ca/yorku/nutrilens/
  app/           Dependency assembly and provider selection
  controller/    Application orchestration
  external/      OCR, barcode, Open Food Facts, PubMed, OpenAI, Ollama adapters
  model/         Products, nutrient facts, analyses, research/risk models
  observer/      Analysis progress observers
  repository/    Local JSON persistence
  scoring/       Scoring engine and scoring strategy
  service/       Nutrition, ingredients, chat, comparison, reports, validation
  ui/            NutriLensGUI and NutriLensCLI
src/main/resources/   JavaFX CSS and original app icons
src/test/java/        Unit and offline integration tests
docs/                 Design notes, UML sources, verification, demo index
scripts/              Build and preflight checks
pom.xml               Maven configuration
stage2-report.pdf     Stage 2 report file (verify and finalize before submitting)
```

Architecture uses multiple design patterns, including **MVC**, **Facade**, **Strategy**, **Adapter**, and **Observer**. The Stage 2 report should describe the exact participating classes, methods, and reasons for each pattern. PlantUML sources are included under `docs/`.

## 6. Local data, external services, and limitations

- Saved analysis history is stored outside the repository at **`~/.nutrilens/analyses.json`**. It is personal local data and must not be copied to a public repository.
- OCR depends on image quality and may require manual correction; unsupported inputs should not be treated as complete label data.
- Open Food Facts and PubMed results depend on internet access and source availability. Open Food Facts data may be incomplete. PubMed search results are **article leads**, not verified conclusions.
- Reviewed ingredient risk coverage is intentionally limited to the curated profiles listed above. There is no validated overall ingredient-safety classification for arbitrary foods.
- The numerical score uses illustrative weights and assumptions and is **not** a medically validated nutrition or safety assessment. Scores from older algorithm versions may not be directly comparable; cross-unit comparisons are restricted.
- AI-generated replies depend on a live provider/model and are **not** independent scientific evidence. API keys, credit limits, network access, or a missing Ollama installation may prevent AI calls.
- Blank/unreported nutrients are not silently assumed to be zero. Inspect the **label quality** view for incomplete or inconsistent inputs.

## 7. Submission documentation

- **[Stage 2 Implementation Report](stage2-report.pdf)** — verify it contains final feature/class/pattern mappings, actual tests, updated UML, AI tool/model and token/cost information, weekly GitHub commit references, and demo URLs/timestamps. **The source package initially included a draft; replace or finalize it before submission.**
- **[Feature Demonstration Index](docs/FEATURE-DEMO-INDEX.md)** — fill in actual accessible links and start times for **every** implemented feature, including additions, plus GUI and CLI recordings.
- **[Final implementation notes](docs/FINAL-IMPLEMENTATION-REPORT.md)** and **[verification log](docs/VERIFICATION-LOG.md)** — supporting technical documentation; reconcile statements with real completed tests.
- **[Design diagrams](docs/implemented-uml.puml)** and **[sequence diagrams](docs/SEQUENCE-WORKFLOWS.puml)** — source UML diagrams to include/render in the final report as needed.

**GitHub requirement:** Submit the complete code to the **same public repository used for Stage 1** and preserve its existing history. Do not create artificial/backdated commits to claim the required historical activity. The course submission is the public repository URL, not only a ZIP.

**Before pushing:** Verify the actual working release on the target Mac; complete the report and video index; run `git status` and review every staged file; keep real API keys and local analysis data private. A `.gitignore` does not untrack secrets that have already been committed.

---

**Privacy and educational use:** The application may send ingredient queries or product context to external services when those features are used. It is intended for informational use, not individual medical advice.

## 8. Stage 3 testing and reproduction

The [profile](stage3/course-demo/requirement.md) selects **basic-safety-research** version **1**. The pinned KUMA SDK defaults to D1. A Case keeps one Java 21 process and one selected ingredient until reset or a change of subject. The [entry point](src/main/java/ca/yorku/nutrilens/eval/NutriLensEvalMain.java) accepts `java -jar my-agent.jar --eval-session`. The supplied Python runner provides one UTF-8 JSON line per turn with `id`, `input` and fresh `otlp` settings. Java flushes one matching response with `id`, `output` and `telemetry_export_ok`. Diagnostics go to stderr.

### Build the real evaluation image

Use Bash or Zsh from the repository root with JDK 21, Maven, Docker Desktop and Tesseract with English data. Follow section 1 to activate the OCR environment if Tesseract is absent from PATH. On macOS, if Docker Desktop is installed but `docker` is missing from PATH, use `export PATH="/Applications/Docker.app/Contents/Resources/bin:$PATH"`. The first build requires network access. The Dockerfile installs Python and `kuma-defuzex[otlp]==0.3.10`.

```bash
mvn clean test
mvn -DskipTests package
cp target/my-agent.jar stage3/course-demo/my-agent.jar
cd stage3/course-demo
mkdir -p results/nutrilens
docker build -t java-agent-eval:course .
unzip -p my-agent.jar META-INF/MANIFEST.MF
openssl dgst -sha256 ../../target/my-agent.jar my-agent.jar
docker run --rm --network none java-agent-eval:course sha256sum /workspace/my-agent.jar
```

Check that the three hashes agree for this build and that the main class is `ca.yorku.nutrilens.eval.NutriLensEvalMain`. Rebuild after changing the JAR, profile or runner. The Maven GUI and CLI commands remain available. The course calculator and guide are separate instructor resources, excluded from this public submission.

### Local checks without KUMA credits

Continue from `stage3/course-demo`. Always specify `python preflight.py` for a local check. The default image command invokes the hosted runner.

```bash
export PREFLIGHT_INPUTS='["assess citric acid","What about its risks?","/reset","What about its risks?","assess guar gum"]'
docker run --rm --network none -e PREFLIGHT_INPUTS \
  --mount "type=bind,source=$PWD/results/nutrilens,target=/results" \
  java-agent-eval:course python preflight.py
```

Expect five inputs in one JVM. The first two answers should match. After reset, the follow-up should request a subject, and guar gum should be unassessed. Inspect saved submissions under `results/nutrilens/.kuma/runs/`. A protocol pass alone does not validate answers or trace completeness. The [Case 01 replay](stage3/local-preflight-log.md#case-1-fix-and-local-retest) uses live PubMed. Its output may change. The [report](stage3/stage3-report.md#05--replay-and-verification) includes a replay using the shared input extract.

For an optional local model check, export `OPENAI_API_KEY` privately. `OPENAI_MODEL` defaults to `gpt-4.1-mini`. Provider usage may cost money. The Ollama adapter uses container loopback and needs a reachable running service there. Do not enable the calculator mock for NutriLens.

```bash
mkdir -p results/model-check
export PREFLIGHT_INPUTS='["Explain citric acid.","What about its risks?"]'
docker run --rm -e PREFLIGHT_INPUTS -e OPENAI_API_KEY -e OPENAI_MODEL \
  -e NUTRILENS_LLM_PROVIDER=openai \
  --mount "type=bind,source=$PWD/results/model-check,target=/results" \
  java-agent-eval:course python preflight.py
```

### Official evaluation — billable

**All ten original runs are complete. Do not run this command just to review the submission.** One invocation creates and judges a new Case. Privately export `KUMA_API_KEY` and the provider credential in the host shell. Confirm that the selected ID and version remain available using `kuma strategies list --output results/strategy-catalog-current.json` in an environment with the pinned SDK. Never put keys in source, logs or screenshots.

```bash
docker run --rm -e KUMA_API_KEY -e OPENAI_API_KEY -e OPENAI_MODEL \
  -e NUTRILENS_LLM_PROVIDER=openai -e KUMA_MAX_STEPS=3 \
  --mount "type=bind,source=$PWD/results,target=/results" \
  java-agent-eval:course python evaluate.py
```

Confirm `Run state: report_ready`. Pair `results/run_<id>-case.json` and `results/run_<id>.json` with `results/.kuma/runs/run_<id>/submissions/`. Count distinct run IDs, not turns. Keep the original verdicts, including issue and insufficient_evidence. Run `python3 ../audit_cases.py` here to count local pairs only. Raw results, keys, internal telemetry and JARs stay out of Git.

### Review the submitted evidence

Start with [the sanitized index](stage3/evidence/README.md). Each numbered Case contains exact test messages, submitted answers and trace summaries. Each corresponding Judge file separates KUMA findings from independent analysis. The [JUnit inventory](stage3/evidence/junit.json), [build fingerprints](stage3/evidence/build.json), [local retest](stage3/evidence/local-retest.json) and [evidence log](stage3/local-preflight-log.md) document the testing and improvement process.
