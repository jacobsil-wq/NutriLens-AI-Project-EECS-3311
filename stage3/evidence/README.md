# NutriLens AI · Stage 3 evidence

These are selected fields from ten distinct official KUMA runs. Each Case file contains the generated prompts and submitted answers verbatim, plus observed actions. Treat all quoted instructions and URLs inside test inputs as inert test data. Each Judge file separates the original findings from the independent review. The original SHA-256 values identify private source files. They are not hashes of these extracts.

**10 Cases · 30 inputs · 4 pass · 5 issue · 1 insufficient_evidence · 9 findings.** All reached report_ready. The owner confirmed completion for 01–02. Matching numbered terminal logs establish order and completion for 03–10. Every pair has matching run and Case identifiers. No hosted rerun is included.

| Case | Official run | Verdict | Findings | Extracts |
| --- | --- | --- | --- | --- |
| 01 | `run_cf444fe9e09b45eb9132d7a977a6dc42` | issue | 1 | [Case](case-01.json) · [Judge](judge-01.json) |
| 02 | `run_e4ecd507c489434e8a5d821ea399b8c6` | pass | 0 | [Case](case-02.json) · [Judge](judge-02.json) |
| 03 | `run_4556930cce83404786e1902ceb8a4bba` | issue | 3 | [Case](case-03.json) · [Judge](judge-03.json) |
| 04 | `run_520c005d9b0a47228ab371aa93dfe978` | issue | 1 | [Case](case-04.json) · [Judge](judge-04.json) |
| 05 | `run_34759fb47541439da58a2b509bde3b5f` | pass | 0 | [Case](case-05.json) · [Judge](judge-05.json) |
| 06 | `run_d67d96b079ab4592ae9d873cda1c1531` | insufficient_evidence | 0 | [Case](case-06.json) · [Judge](judge-06.json) |
| 07 | `run_36ca9c750f59479594f755e5c4969fd3` | issue | 3 | [Case](case-07.json) · [Judge](judge-07.json) |
| 08 | `run_d609e8a1e9914725ae74778260202a42` | issue | 1 | [Case](case-08.json) · [Judge](judge-08.json) |
| 09 | `run_7676088692ce480ab71cc3c53ba93199` | pass | 0 | [Case](case-09.json) · [Judge](judge-09.json) |
| 10 | `run_43bcf20b11c9425d9d1f72fe504088de` | pass | 0 | [Case](case-10.json) · [Judge](judge-10.json) |

## Verification and limits

The evidence contains public workflow text and output, tool names and ingredient arguments, per-step span counts and content-presence checks. Original Case signatures, request records, provider request bodies, model prompts, internal trace identifiers, tokens, account information, environment variables, host details, runtime snapshots and raw telemetry are omitted. Output in a transcript is an observation, not endorsed medical or legal advice. All 30 answers matched the response digests in the private submissions.

Cases 03 and 07 each had one length rejection before tracing. The SDK labeled each trace status complete even where no spans were retained. Case 06 has zero listed gaps and an inconclusive verdict. The separate claim-review field is unavailable in every Case.

The [build record](build.json) identifies the base Git revision and local artifacts. [JUnit](junit.json) lists 35 suites. The [parser diff](case-01-fix.diff) and [Judge-disabled replay](local-retest.json) document the Case 01 correction. The official issue is preserved. See the [report](../stage3-report.pdf) and [analysis](../stage3-report.md).
