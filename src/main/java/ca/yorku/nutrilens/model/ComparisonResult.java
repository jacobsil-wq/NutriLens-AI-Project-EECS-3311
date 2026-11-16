
package ca.yorku.nutrilens.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Represents a comparison of two analyzed products. */
public record ComparisonResult(
        String firstProduct,
        String secondProduct,
        int firstScore,
        int secondScore,
        ServingUnit normalizationUnit,
        Map<String, NutrientPair> nutrientsPer100g,
        List<String> sharedIngredients,
        List<String> onlyInFirst,
        List<String> onlyInSecond) {

    public ComparisonResult {
        java.util.Objects.requireNonNull(normalizationUnit);
        nutrientsPer100g = Collections.unmodifiableMap(
                new LinkedHashMap<>(nutrientsPer100g));
        sharedIngredients = List.copyOf(sharedIngredients);
        onlyInFirst = List.copyOf(onlyInFirst);
        onlyInSecond = List.copyOf(onlyInSecond);
    }

    /** Unit of the comparison is determined by the analyses; use the
     * original analyses for labels if the result was loaded from old code. */

    // Missing nutrient values remain null, not zero.
    public record NutrientPair(Double first, Double second) {}
}
