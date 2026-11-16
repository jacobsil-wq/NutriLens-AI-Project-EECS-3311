# Integrated ingredient evidence workflow

## What was added

The **Integrated Research + Risk + AI** action brings together three existing
services. It is available in JavaFX as a single button and in the CLI as option
**15**. The action first validates the ingredient name, then retrieves a
curated risk profile and live PubMed search leads, then **optionally** asks the
configured language model to summarize only the curated, reviewed profile.

| Layer | Source | Meaning |
|---|---|---|
| Reviewed risk profile | Manually curated risk references | Findings linked to a reviewed reference list; currently **citric acid/E330 only** |
| PubMed leads | Live NCBI E-utilities article metadata | Unreviewed leads for further reading, **not evidence of safety or harm** |
| Optional AI synthesis | OpenAI via `LLMClient` | Explanation of reviewed findings, not a replacement for study appraisal |

For unsupported ingredients, the risk report is **UNASSESSED** and AI
risk synthesis is intentionally skipped. A missing PubMed connection leaves
reviewed findings intact; an OpenAI 429 leaves both the reviewed findings and
PubMed leads intact. Entering `E330` automatically uses `citric acid` in the
research search.

## To run

Extract the project ZIP and open its root in VS Code. With Java 21, Maven and
Conda configured, run:

```sh
conda activate nutrilens-ocr
mvn clean test
mvn javafx:run
```

Choose **Integrated Research + Risk + AI**, enter **Citric acid**, then choose
**Evidence only**. This produces a report without an OpenAI charge. You can
choose **Include AI** when the API key and credits are available. The OpenAI
request is optional and may fail with HTTP 429 if credits or limits are reached.

CLI:

```sh
mvn compile exec:java -Dexec.mainClass=ca.yorku.nutrilens.ui.NutriLensCLI
```

Choose **15**, enter the ingredient name, and select `N` for an evidence-only
report or `y` to request the optional AI summary.

## Verification and limitations

The seven focused `IntegratedIngredientEvidenceTests` use fake source and AI
adapters, so they do not require network access or API credits. They check
source separation, outage fallback, 429 handling, unavailable profiles,
explicit AI opt-in, input validation and interruption behavior.

The code was locally compiled with Java 21 using placeholders only for
third-party dependencies, and the seven tests passed a local JUnit-compatible
test harness. **Full Maven/JavaFX tests and live PubMed/OpenAI calls were not
available in this environment; run them locally.** The bundled ingredient risk
profile is a manually reviewed snapshot, not an automatically revalidated
scientific assessment, and no product-dose-specific or personalized safety
claim is made.
