package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.NutritionFacts;
import java.util.Objects;

/**
 * Neutral, per-serving dashboard data. Fractions show the composition of
 * reported macro GRAMS only. They are not nutrition targets or health ratings.
 */
public record NutritionDashboardMetrics(
        int knownNutrients,
        int totalNutrients,
        Double proteinG,
        Double carbohydrateG,
        Double fatG,
        double proteinShare,
        double carbohydrateShare,
        double fatShare) {

    public static NutritionDashboardMetrics from(NutritionFacts facts) {
        Objects.requireNonNull(facts, "nutrition facts");
        Double[] reported = {
                facts.calories(), facts.proteinG(), facts.carbohydratesG(),
                facts.fatG(), facts.fibreG(), facts.totalSugarG(),
                facts.addedSugarG(), facts.saturatedFatG(), facts.sodiumMg(),
                facts.selectedMicronutrientsDvPercent()
        };
        int known = 0;
        for (Double value : reported) if (value != null) known++;
        double protein = positive(facts.proteinG());
        double carbs = positive(facts.carbohydratesG());
        double fat = positive(facts.fatG());
        double total = protein + carbs + fat;
        return new NutritionDashboardMetrics(
                known + facts.micronutrients().reportedCount(), reported.length + 7,
                facts.proteinG(), facts.carbohydratesG(), facts.fatG(),
                total > 0 ? protein / total : 0,
                total > 0 ? carbs / total : 0,
                total > 0 ? fat / total : 0);
    }

    private static double positive(Double value) {
        return value != null && Double.isFinite(value) && value > 0 ? value : 0;
    }
}
