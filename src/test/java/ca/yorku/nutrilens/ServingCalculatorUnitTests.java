package ca.yorku.nutrilens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;
import ca.yorku.nutrilens.service.ServingCalculator;

class ServingCalculatorUnitTests {

    private final ServingCalculator calculator
            = new ServingCalculator();

    private NutritionFacts sampleJuice() {

        return new NutritionFacts(
                new ServingBasis(
                        250, ServingUnit.MILLILITRES
                ),
                110.0, // Calories
                2.0, // Protein
                26.0, // Carbohydrates
                0.0, // Fat
                0.0, // Fibre
                null, // Added sugar unavailable
                0.0, // Saturated fat
                0.0, // Sodium
                null
        );
    }

    @Test
    void calculatesNutritionPer100Ml() {

        NutritionFacts juice = sampleJuice();

        NutritionFacts result
                = calculator.calculateForServing(
                        juice,
                        100,
                        ServingUnit.MILLILITRES
                );

        assertEquals(100.0, result.servingAmount());

        assertEquals(
                ServingUnit.MILLILITRES,
                result.servingUnit()
        );

        assertEquals(44.0, result.calories(), 0.001);
        assertEquals(0.8, result.proteinG(), 0.001);
        assertEquals(10.4, result.carbohydratesG(), 0.001);

        // Missing nutrients must remain unavailable.
        assertNull(result.addedSugarG());

        // The original label must not be modified.
        assertEquals(250.0, juice.servingAmount());
        assertEquals(110.0, juice.calories());
    }

    @Test
    void rejectsIncorrectUnitConversion() {

        NutritionFacts juice = sampleJuice();

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateForServing(
                        juice,
                        100,
                        ServingUnit.GRAMS
                )
        );

        // The old grams-only method must not silently
        // interpret a liquid serving as grams.
        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateForServing(
                        juice, 100
                )
        );
    }

    @Test
    void preservesOriginalGramFunctionality() {

        NutritionFacts cereal = new NutritionFacts(
                40,
                160.0,
                4.0,
                20.0,
                6.0,
                3.0,
                null,
                1.0,
                80.0,
                null
        );

        NutritionFacts result
                = calculator.calculateForServing(cereal, 100);

        assertEquals(400.0, result.calories(), 0.001);
        assertEquals(10.0, result.proteinG(), 0.001);
        assertEquals(ServingUnit.GRAMS, result.servingUnit());
    }
}
