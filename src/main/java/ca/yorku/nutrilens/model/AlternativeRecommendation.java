package ca.yorku.nutrilens.model;

import java.util.List;
import java.util.Objects;

/** A nutrition-profile comparison of an EXISTING SAVED product, not a
 * universal recommendation or a market search. */
public record AlternativeRecommendation(
        String savedAnalysisId,
        String productName,
        ServingUnit unit,
        int matchedNutrientFields,
        List<String> differences,
        String caution) {
    public AlternativeRecommendation {
        Objects.requireNonNull(savedAnalysisId);
        Objects.requireNonNull(productName);
        Objects.requireNonNull(unit);
        differences = List.copyOf(differences);
        Objects.requireNonNull(caution);
    }

    public String toPlainText() {
        return productName + " (" + matchedNutrientFields + " common nutrient fields per 100 "
                + unit.symbol() + ")\n  " + String.join("\n  ", differences)
                + "\n  Note: " + caution;
    }
}
