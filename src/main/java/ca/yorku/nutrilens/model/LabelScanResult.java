
package ca.yorku.nutrilens.model;

/**
 * Contains the original OCR result and the
 * structured nutritional information.
 */
public record LabelScanResult(
        OCRResult ocr,
        ParsedNutritionLabel parsed
) {}
