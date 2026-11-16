#!/usr/bin/env bash
# Run from the unpacked project root on the target Mac.
set -euo pipefail
cd "$(dirname "$0")/.."
echo "NutriLens AI | final dependency and regression verification"
if ! command -v mvn >/dev/null; then echo "ERROR: Maven is missing from PATH" >&2; exit 1; fi
if ! command -v java >/dev/null; then echo "ERROR: Java is missing from PATH" >&2; exit 1; fi
java -version
if ! command -v tesseract >/dev/null; then
  echo "WARNING: Tesseract unavailable; activate nutrilens-ocr before running OCR tests" >&2
fi
# A full dependency-resolved build, not just placeholder compilation.
mvn clean test
printf '
PASS: Maven test command completed.
'
printf 'NEXT: Run mvn javafx:run and verify scanning, micronutrient display, history, export and AI separately.
'
