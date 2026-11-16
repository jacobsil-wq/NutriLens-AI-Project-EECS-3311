package ca.yorku.nutrilens;

import ca.yorku.nutrilens.model.*;
import ca.yorku.nutrilens.scoring.StandardScoringStrategy;
import ca.yorku.nutrilens.service.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

class NutritionConsistencyTests {
    @Test void scoreDoesNotDependOnLabelServingAmount() {
        var original = new NutritionFacts(new ServingBasis(50, ServingUnit.GRAMS),
                100.0, 3.0, 20.0, 4.0, 2.0, 1.0, 1.0, 50.0, 5.0, 7.0);
        var doubled = new ServingCalculator().calculateForServing(original, 100, ServingUnit.GRAMS);
        var engine = new StandardScoringStrategy();
        int a = engine.score(new Product("A", original, "oats"), List.of()).score();
        int b = engine.score(new Product("B", doubled, "oats"), List.of()).score();
        assertEquals(a, b);
    }

    @Test void totalSugarsAreDistinctAndScaleAcrossLiquidServings() {
        var juice = new NutritionFacts(new ServingBasis(250, ServingUnit.MILLILITRES),
                110.0, 2.0, 26.0, 0.0, 0.0, null, 0.0, 0.0, null, 22.0);
        var smaller = new ServingCalculator().calculateForServing(juice, 100, ServingUnit.MILLILITRES);
        assertEquals(8.8, smaller.totalSugarG(), 0.0001);
        assertNull(smaller.addedSugarG());
        assertEquals(22.0, juice.totalSugarG());
    }

    @Test void validationRejectsInconsistentOrNegativeSugar() {
        var invalid = new NutritionFacts(new ServingBasis(100, ServingUnit.GRAMS),
                100.0, 2.0, 10.0, 0.0, 0.0, 11.0, 0.0, 0.0, null, 12.0);
        assertThrows(IllegalArgumentException.class,
                () -> new InputValidator().validate(new Product("Invalid", invalid, "")));
        var negative = new NutritionFacts(new ServingBasis(100, ServingUnit.GRAMS),
                100.0, 2.0, 10.0, 0.0, 0.0, null, 0.0, 0.0, null, -1.0);
        assertThrows(IllegalArgumentException.class,
                () -> new InputValidator().validate(new Product("Invalid", negative, "")));
    }
    @Test void parsedLiquidLabelCreatesCorrectUnitAndSugar() {
        var parsed = new ParsedNutritionLabel(null, 110.0, 2.0, 26.0, 0.0,
                0.0, null, 0.0, 0.0, "Water, fruit juice", 250.0, 22.0);
        Product result = parsed.toProduct("Juice");
        assertEquals(ServingUnit.MILLILITRES, result.nutrition().servingUnit());
        assertEquals(250.0, result.nutrition().servingAmount());
        assertEquals(22.0, result.nutrition().totalSugarG());
    }
}
