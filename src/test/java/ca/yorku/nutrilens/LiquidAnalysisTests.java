package ca.yorku.nutrilens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import ca.yorku.nutrilens.app.AppFactory;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;
import ca.yorku.nutrilens.service.ComparisonService;

class LiquidAnalysisTests {

    @Test
    void analyzesLiquidUsing100MlBasis() {

        Product juice = new Product(
                "Sample Juice",
                new NutritionFacts(
                        new ServingBasis(
                                250, ServingUnit.MILLILITRES
                        ),
                        110.0,
                        2.0,
                        26.0,
                        0.0,
                        0.0,
                        null,
                        0.0,
                        0.0,
                        null
                ),
                "Water, fruit juice"
        );

        var controller = AppFactory.createController();

        ProductAnalysis analysis
                = controller.submitProduct(juice);

        NutritionFacts normalized
                = analysis.nutritionPer100g();

        assertEquals(
                ServingUnit.MILLILITRES,
                normalized.servingUnit()
        );

        assertEquals(100.0, normalized.servingAmount());
        assertEquals(44.0, normalized.calories(), 0.001);
        assertEquals(0.8, normalized.proteinG(), 0.001);
        assertEquals(10.4, normalized.carbohydratesG(), 0.001);

        // Original values remain unchanged.
        assertEquals(250.0,
                analysis.product().nutrition().servingAmount());
    }

    @Test
    void rejectsComparisonBetweenGramsAndMillilitres() {

        var controller = AppFactory.createController();

        Product cereal = new Product(
                "Cereal",
                new NutritionFacts(
                        40, 160.0, 4.0, 20.0, 6.0,
                        3.0, null, 1.0, 80.0, null
                ),
                "Oats"
        );

        Product juice = new Product(
                "Juice",
                new NutritionFacts(
                        new ServingBasis(
                                250, ServingUnit.MILLILITRES
                        ),
                        110.0, 2.0, 26.0, 0.0, 0.0,
                        null, 0.0, 0.0, null
                ),
                "Fruit juice"
        );

        var first = controller.submitProduct(cereal);
        var second = controller.submitProduct(juice);

        assertThrows(
                IllegalArgumentException.class,
                () -> new ComparisonService()
                        .compare(first, second)
        );
    }
}
