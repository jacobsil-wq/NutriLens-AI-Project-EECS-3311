package ca.yorku.nutrilens.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import ca.yorku.nutrilens.model.ComparisonResult;
import ca.yorku.nutrilens.model.Ingredient;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ProductAnalysis;

/**
 * Deterministic comparison of two product analyses.
 */
public final class ComparisonService {

    public ComparisonResult compare(
            ProductAnalysis first,
            ProductAnalysis second) {

        Objects.requireNonNull(first, "first analysis");
        Objects.requireNonNull(second, "second analysis");

        // Do not compare historical scores produced by a different scoring
        // model as if their numerical values represented the same formula.
        String firstVersion = scoringVersion(first);
        String secondVersion = scoringVersion(second);
        if (!firstVersion.equals("unknown") && !secondVersion.equals("unknown")
                && !firstVersion.equals(secondVersion)) {
            throw new IllegalArgumentException(
                    "These analyses were scored with different prototype versions. "
                    + "Reopen each product and analyze again with the current model "
                    + "before comparing their scores.");
        }

        // Use normalized nutrition values for a fair comparison.
        NutritionFacts a = first.nutritionPer100g();
        NutritionFacts b = second.nutritionPer100g();
        if (a.servingUnit() != b.servingUnit()) {
            throw new IllegalArgumentException(
                    "Cannot compare products using different "
                    + "serving units (g versus mL) without "
                    + "additional conversion information."
            );
        }

        Map<String, ComparisonResult.NutrientPair> nutrients
                = new LinkedHashMap<>();

        add(nutrients, "Calories (kcal)", a.calories(), b.calories());
        add(nutrients, "Protein (g)", a.proteinG(), b.proteinG());
        add(nutrients, "Carbohydrates (g)",
                a.carbohydratesG(), b.carbohydratesG());
        add(nutrients, "Fat (g)", a.fatG(), b.fatG());
        add(nutrients, "Fibre (g)", a.fibreG(), b.fibreG());
        add(nutrients, "Total sugars (g)", a.totalSugarG(), b.totalSugarG());
        add(nutrients, "Added sugar (g)",
                a.addedSugarG(), b.addedSugarG());
        add(nutrients, "Saturated fat (g)",
                a.saturatedFatG(), b.saturatedFatG());
        add(nutrients, "Sodium (mg)", a.sodiumMg(), b.sodiumMg());

        for (String key : a.micronutrients().amounts().keySet()) {
            add(nutrients, key, a.micronutrients().amounts().get(key),
                    b.micronutrients().amounts().get(key));
        }

        // Compare ingredient lists.
        Map<String, String> namesA = ingredientNames(first);
        Map<String, String> namesB = ingredientNames(second);

        List<String> shared = namesA.entrySet().stream()
                .filter(e -> namesB.containsKey(e.getKey()))
                .map(Map.Entry::getValue)
                .toList();

        List<String> onlyA = namesA.entrySet().stream()
                .filter(e -> !namesB.containsKey(e.getKey()))
                .map(Map.Entry::getValue)
                .toList();

        List<String> onlyB = namesB.entrySet().stream()
                .filter(e -> !namesA.containsKey(e.getKey()))
                .map(Map.Entry::getValue)
                .toList();

        return new ComparisonResult(
                first.product().name(),
                second.product().name(),
                first.scoreBreakdown().score(),
                second.scoreBreakdown().score(),
                a.servingUnit(),
                nutrients,
                shared,
                onlyA,
                onlyB
        );
    }

    private static String scoringVersion(ProductAnalysis analysis) {
        var parts = analysis.scoreBreakdown().contributions();
        if (analysis.scoreBreakdown().limitation().contains("Prototype v3")) return "v3";
        if (parts.containsKey("Starting point")) return "v2";
        if (parts.containsKey("Base")) return "v1";
        return "unknown";
    }

    private void add(
            Map<String, ComparisonResult.NutrientPair> result,
            String label, Double a, Double b) {

        result.put(label,
                new ComparisonResult.NutrientPair(a, b));
    }

    private Map<String, String> ingredientNames(
            ProductAnalysis analysis) {

        Map<String, String> names = new LinkedHashMap<>();

        for (Ingredient ingredient : analysis.ingredients()) {
            String name = ingredient.name().trim();

            if (!name.isEmpty()) {
                names.putIfAbsent(
                        name.toLowerCase(Locale.ROOT), name);
            }
        }

        return names;
    }
}
