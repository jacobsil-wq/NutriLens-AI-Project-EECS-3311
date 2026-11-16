package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.AlternativeRecommendation;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.repository.SavedAnalysis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** F13, offline first slice: discover possible alternatives ONLY among products
 * the user has already saved. Nutrition similarity is not a safety or health score. */
public final class SavedProductRecommendationService {
    private static final int MAX_RESULTS = 5;
    private static final String LIMITATIONS = "Suggestions come only from your saved analyses; "
            + "they are not market-wide or equivalent products. Nutrient similarity "
            + "does not establish suitability, ingredient safety, or overall healthfulness.";

    public List<AlternativeRecommendation> recommend(
            ProductAnalysis target, List<SavedAnalysis> saved) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(saved, "saved");
        NutritionFacts base = target.nutritionPer100g();
        List<Candidate> matches = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        String targetName = target.product().name().strip().toLowerCase(Locale.ROOT);

        for (SavedAnalysis entry : saved) {
            if (entry == null || entry.analysis() == null) continue;
            ProductAnalysis analysis = entry.analysis();
            String name = analysis.product().name();
            String key = name.strip().toLowerCase(Locale.ROOT);
            if (key.isEmpty() || key.equals(targetName) || visited.contains(key)) continue;
            NutritionFacts candidate = analysis.nutritionPer100g();
            if (base.servingUnit() != candidate.servingUnit()) continue;

            // This is a descriptive comparison, not a nutritional risk ranking.
            double[] baseValues = values(base);
            double[] candidateValues = values(candidate);
            String[] names = {"Calories (kcal)", "Protein (g)", "Carbohydrates (g)",
                    "Fat (g)", "Fibre (g)", "Total sugars (g)", "Sodium (mg)"};
            int common = 0;
            boolean hasCoreNutrient = false;
            double distance = 0;
            List<String> differences = new ArrayList<>();
            for (int i = 0; i < baseValues.length; i++) {
                double a = baseValues[i], b = candidateValues[i];
                if (Double.isNaN(a) || Double.isNaN(b)) continue;
                common++;
                if (i <= 2) hasCoreNutrient = true;
                distance += Math.min(1.0, Math.abs(a - b) / Math.max(1.0, Math.max(a, b)));
                if (Math.abs(a-b) > 0.001)
                    differences.add(names[i] + ": " + format(b) + " vs " + format(a)
                            + " in analyzed product");
            }
            if (common < 3 || !hasCoreNutrient) continue; // insufficient evidence for comparison
            visited.add(key);
            if (differences.isEmpty()) differences.add("Same reported values in the common nutrient fields");
            matches.add(new Candidate(
                new AlternativeRecommendation(entry.id(), name, candidate.servingUnit(),
                        common, differences, LIMITATIONS),
                distance / common));
        }
        // Similarity only helps find a comparable saved nutrition profile.
        matches.sort(Comparator.comparingDouble(Candidate::distance)
                .thenComparing(c -> c.recommendation().productName(), String.CASE_INSENSITIVE_ORDER));
        return matches.stream().limit(MAX_RESULTS).map(Candidate::recommendation).toList();
    }

    private static double[] values(NutritionFacts n) {
        return new double[]{safe(n.calories()), safe(n.proteinG()), safe(n.carbohydratesG()),
                safe(n.fatG()), safe(n.fibreG()), safe(n.totalSugarG()), safe(n.sodiumMg())};
    }

    private static double safe(Double n) { return n == null ? Double.NaN : n; }
    private static String format(double n) { return String.format(Locale.ROOT, "%.1f", n); }
    private record Candidate(AlternativeRecommendation recommendation, double distance) { }
}
