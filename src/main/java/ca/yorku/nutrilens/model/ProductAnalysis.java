package ca.yorku.nutrilens.model;

import java.util.List;

public record ProductAnalysis(Product product, List<Ingredient> ingredients,
                              NutritionFacts nutritionPer100g, ScoreBreakdown scoreBreakdown) {
    public ProductAnalysis {
        ingredients = List.copyOf(ingredients);
    }
}
