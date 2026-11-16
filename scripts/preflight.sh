#!/usr/bin/env bash
set -uo pipefail
cd "$(dirname "$0")/.."
printf '\nNutriLens / Submission Preflight\n===============================\n'
if command -v java >/dev/null; then java -version 2>&1 | head -1; else echo 'MISSING: Java 21'; fi
if command -v mvn >/dev/null; then mvn -version | head -3; else echo 'MISSING: Maven in PATH'; fi
if command -v tesseract >/dev/null; then tesseract --version 2>&1 | head -1; else echo 'OCR unavailable: activate nutrilens-ocr / check TESSERACT_PATH'; fi
if [ -n "${OPENAI_API_KEY:-}" ]; then echo 'OpenAI API key: configured (hidden)'; else echo 'OpenAI API key: not configured'; fi
echo "LLM provider: ${NUTRILENS_LLM_PROVIDER:-openai}"
if [ -f stage2-report.pdf ]; then echo 'stage2-report.pdf: present (verify placeholders)'; else echo 'stage2-report.pdf: missing'; fi
if [ -f docs/FEATURE-DEMO-INDEX.md ]; then echo 'Demo index: template present (actual URLs required)'; fi
if command -v git >/dev/null && git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "Git branch: $(git branch --show-current)"
  echo "Git changes: $(git status --porcelain | wc -l | tr -d ' ') files"
  echo 'Check public push and historical commit windows separately.'
else echo 'No .git folder found in this ZIP. Copy into your existing Stage 1 GitHub clone to preserve history.'; fi
if command -v mvn >/dev/null; then
  echo 'Running real Maven tests...'
  mvn clean test
else
  echo 'Skipped Maven tests: executable unavailable.'
fi
