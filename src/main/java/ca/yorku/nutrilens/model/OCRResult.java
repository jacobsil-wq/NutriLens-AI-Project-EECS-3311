package ca.yorku.nutrilens.model;

import java.util.Objects;

public record OCRResult(
        String rawText,
        double confidence
        ) {

    public OCRResult {
        Objects.requireNonNull(rawText, "OCR text");

        if (!Double.isFinite(confidence)
                || confidence < 0 || confidence > 100) {
            throw new IllegalArgumentException(
                    "Confidence must be between 0 and 100."
            );
        }
    }

    public boolean lowConfidence() {
        return rawText.isBlank() || confidence < 70;
    }
}
