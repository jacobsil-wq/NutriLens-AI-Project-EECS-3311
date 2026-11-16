package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProductDataQualityServiceTests {
    private final ProductDataQualityService service = new ProductDataQualityService();

    @Test void catchesSugarAndCarbInconsistency() {
        var food = new Product("Fruit sample", new NutritionFacts(40, 150.0, 3.0, 11.0,
                5.0, 1.0, 12.0, 1.0, 40.0, null), "fruit");
        var review = service.review(food);
        assertTrue(review.hasErrors());
        assertEquals("NEEDS CORRECTION", review.status());
        assertTrue(review.toPlainText().contains("Sugars exceed carbohydrates")
                || review.toPlainText().contains("Added sugars exceed"));
    }

    @Test void distinguishesAddedSugarUnknownFromTotalSugar() {
        var n = new NutritionFacts(new ServingBasis(250, ServingUnit.MILLILITRES),
                110.0, 2.0, 26.0, 0.0, 0.0, null, 0.0, 0.0, null, 22.0);
        var review = service.review(new Product("Juice", n, "Water, juice"));
        assertFalse(review.hasErrors());
        assertTrue(review.toPlainText().contains("Added sugars unknown"));
        assertEquals(8, review.present());
    }

    @Test void doesNotConfuseMillilitresWithGrams() {
        var n = new NutritionFacts(new ServingBasis(100, ServingUnit.MILLILITRES),
                400.0, 60.0, 60.0, 60.0, null, null, null, null, null);
        var review = service.review(new Product("Drink", n, "Milk"));
        assertFalse(review.toPlainText().contains("Macros exceed serving mass"));
    }
}
