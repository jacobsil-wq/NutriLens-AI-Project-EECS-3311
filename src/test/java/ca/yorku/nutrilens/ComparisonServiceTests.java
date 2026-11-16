
package ca.yorku.nutrilens;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

import ca.yorku.nutrilens.app.AppFactory;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.service.ComparisonService;

class ComparisonServiceTests {

    @Test
    void comparesNutritionAndIngredients() {

        var controller = AppFactory.createController();

        // Product A: 40 g serving
        Product granola = new Product(
            "Granola Bar",
            new NutritionFacts(
                40,
                160.0,  // Calories
                4.0,    // Protein
                20.0,   // Carbohydrates
                6.0,    // Fat
                3.0,    // Fibre
                null,   // Added sugar unavailable
                1.0,    // Saturated fat
                80.0,   // Sodium
                null
            ),
            "Oats, Almonds"
        );

        // Product B: 50 g serving
        Product cereal = new Product(
            "Protein Cereal",
            new NutritionFacts(
                50,
                200.0,
                10.0,
                25.0,
                5.0,
                4.0,
                3.0,
                1.0,
                100.0,
                null
            ),
            "oats, Whey Protein"
        );

        var first = controller.submitProduct(granola);
        var second = controller.submitProduct(cereal);

        var comparison = new ComparisonService()
                .compare(first, second);

        // Verify product identities
        assertEquals("Granola Bar",
                comparison.firstProduct());

        assertEquals("Protein Cereal",
                comparison.secondProduct());

        // Verify normalized protein per 100 g
        var protein = comparison.nutrientsPer100g()
                .get("Protein (g)");

        assertEquals(10.0, protein.first(), 0.001);
        assertEquals(20.0, protein.second(), 0.001);

        // Verify both products have 400 kcal per 100 g
        var calories = comparison.nutrientsPer100g()
                .get("Calories (kcal)");

        assertEquals(400.0, calories.first(), 0.001);
        assertEquals(400.0, calories.second(), 0.001);

        // Missing values must remain unavailable
        var sugar = comparison.nutrientsPer100g()
                .get("Added sugar (g)");

        assertNull(sugar.first());
        assertEquals(6.0, sugar.second(), 0.001);

        // Verify ingredient comparisons
        assertEquals(List.of("Oats"),
                comparison.sharedIngredients());

        assertEquals(List.of("Almonds"),
                comparison.onlyInFirst());

        assertEquals(List.of("Whey Protein"),
                comparison.onlyInSecond());

        // Verify the original scores are preserved
        assertEquals(first.scoreBreakdown().score(),
                comparison.firstScore());

        assertEquals(second.scoreBreakdown().score(),
                comparison.secondScore());
    }
}
