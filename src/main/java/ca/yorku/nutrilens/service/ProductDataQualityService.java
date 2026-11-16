package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ServingUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Checks label completeness and internal consistency; this is NOT a safety rating. */
public final class ProductDataQualityService {
    public enum Level { INFORMATION, REVIEW, ERROR }
    public record Finding(Level level, String heading, String explanation) {
        public Finding {
            Objects.requireNonNull(level);
            Objects.requireNonNull(heading);
            Objects.requireNonNull(explanation);
        }
    }
    public record Review(int present, int possible, List<Finding> findings) {
        public Review { findings = List.copyOf(findings); }
        public boolean hasErrors() { return findings.stream().anyMatch(f -> f.level() == Level.ERROR); }
        public String status() { return hasErrors() ? "NEEDS CORRECTION" : findings.stream()
                .anyMatch(f -> f.level() == Level.REVIEW) ? "REVIEW ADVISED" : "READY"; }
        public String toPlainText() {
            StringBuilder b = new StringBuilder("NUTRITION LABEL QUALITY CHECK\n")
                .append("Status: ").append(status()).append("\nReported: ")
                .append(present).append(" of ").append(possible).append(" fields\n")
                .append("This is a data-quality check, not a food safety assessment.\n\n");
            for (Finding f : findings) b.append('[').append(f.level()).append("] ")
                .append(f.heading()).append(" — ").append(f.explanation()).append('\n');
            return b.toString();
        }
    }

    public Review review(Product product) {
        Objects.requireNonNull(product, "product");
        NutritionFacts n = Objects.requireNonNull(product.nutrition(), "nutrition facts");
        List<Finding> issues = new ArrayList<>();
        Double[] values = {n.calories(), n.proteinG(), n.carbohydratesG(), n.fatG(),
            n.fibreG(), n.totalSugarG(), n.addedSugarG(), n.saturatedFatG(),
            n.sodiumMg(), n.selectedMicronutrientsDvPercent()};
        int known = 0;
        for (Double value : values) if (value != null) known++;
        known += n.micronutrients().reportedCount();
        int possible = values.length + 7;
        if (product.name() == null || product.name().isBlank())
            add(issues, Level.ERROR, "Product name", "Enter a product name before analyzing.");
        if (!Double.isFinite(n.servingAmount()) || n.servingAmount() <= 0)
            add(issues, Level.ERROR, "Serving amount", "Serving amount must be positive and finite.");
        if (n.calories() == null)
            add(issues, Level.REVIEW, "Calories unavailable", "Verify the calorie line or leave it explicitly unknown.");
        if (known < 5)
            add(issues, Level.REVIEW, "Limited nutrient coverage", "Only " + known + " of " + possible + " values were reported; the prototype score may omit important factors.");
        if (product.rawIngredients() == null || product.rawIngredients().isBlank())
            add(issues, Level.REVIEW, "Ingredients unavailable", "Ingredient research and product screening cannot be complete without a list.");
        if (n.totalSugarG() != null && n.addedSugarG() == null)
            add(issues, Level.INFORMATION, "Added sugars unknown", "Total sugar is not automatically added sugar; keep them separate.");
        if (n.addedSugarG() != null && n.totalSugarG() == null)
            add(issues, Level.INFORMATION, "Total sugars unknown", "Added sugar does not establish the total sugar amount.");
        if (greater(n.totalSugarG(), n.carbohydratesG()))
            add(issues, Level.ERROR, "Sugars exceed carbohydrates", "Check label transcription and serving units.");
        if (greater(n.addedSugarG(), n.carbohydratesG()))
            add(issues, Level.ERROR, "Added sugars exceed carbohydrates", "Check that the added-sugar and carbohydrate quantities use the same serving basis.");
        if (greater(n.addedSugarG(), n.totalSugarG()))
            add(issues, Level.ERROR, "Added sugars exceed total sugars", "Check that the two sugar fields were not swapped.");
        if (greater(n.saturatedFatG(), n.fatG()))
            add(issues, Level.ERROR, "Saturated fat exceeds total fat", "Verify the fat values.");
        if (n.servingUnit() == ServingUnit.GRAMS && n.servingAmount() > 0) {
            if (n.proteinG() != null && n.carbohydratesG() != null && n.fatG() != null
                    && n.proteinG() + n.carbohydratesG() + n.fatG() > n.servingAmount() * 1.05)
                add(issues, Level.ERROR, "Macros exceed serving mass", "Check grams, serving quantity and OCR transcription.");
        }
        for (var entry : n.micronutrients().amounts().entrySet()) {
            Double v = entry.getValue();
            if (v != null && (!Double.isFinite(v) || v < 0))
                add(issues, Level.ERROR, "Invalid " + entry.getKey(), "Micronutrient quantity must be nonnegative and finite.");
        }
        for (int i = 0; i < values.length; i++) {
            Double v = values[i];
            if (v != null && (!Double.isFinite(v) || v < 0)) {
                add(issues, Level.ERROR, "Invalid nutrient value", "Field " + (i + 1) + " contains a negative or non-finite quantity.");
                break;
            }
        }
        if (issues.isEmpty())
            add(issues, Level.INFORMATION, "No obvious inconsistencies", "Reported values passed the basic checks; this does not verify the original label.");
        return new Review(known, possible, issues);
    }

    private static boolean greater(Double a, Double b) {
        return a != null && b != null && a > b + 0.001;
    }
    private static void add(List<Finding> issues, Level level, String title, String text) {
        issues.add(new Finding(level, title, text));
    }
}
