package ca.yorku.nutrilens.model;

import java.util.Objects;

/**
 * Product HAS nutrition facts, ingredient text and optional food-category context.
 * The category is provided by the user, not guessed from the product name.
 * Previous 3-field records and API imports remain compatible.
 */
public record Product(String name, NutritionFacts nutrition, String rawIngredients,
                      FoodCategory foodCategory) {
    public Product {
        Objects.requireNonNull(nutrition, "nutrition");
        rawIngredients = rawIngredients == null ? "" : rawIngredients;
        foodCategory = foodCategory == null ? FoodCategory.UNSPECIFIED : foodCategory;
    }

    public Product(String name, NutritionFacts nutrition, String rawIngredients) {
        this(name, nutrition, rawIngredients, FoodCategory.UNSPECIFIED);
    }
}
