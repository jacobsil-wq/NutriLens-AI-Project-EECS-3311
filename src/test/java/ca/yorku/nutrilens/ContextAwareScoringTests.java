package ca.yorku.nutrilens;

import ca.yorku.nutrilens.model.*;
import ca.yorku.nutrilens.scoring.StandardScoringStrategy;
import ca.yorku.nutrilens.service.ServingCalculator;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Scoring remains an educational heuristic, NOT a nutrition recommendation. */
class ContextAwareScoringTests {
    private static NutritionFacts banana() {
        return new NutritionFacts(100, 89.0, 1.1, 22.8, 0.3,
                2.6, null, 0.1, 1.0, null, ServingUnit.GRAMS, 12.2);
    }
    private final StandardScoringStrategy strategy = new StandardScoringStrategy();

    @Test void bananaIllustrationReceivesHighProvisionalScoreWithExplicitWholeFoodContext() {
        Product example = new Product("Sample banana", banana(), "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        ScoreBreakdown result = strategy.score(example, List.of());
        assertTrue(result.score() >= 80);
        assertTrue(result.provisional());
        assertEquals(18, result.contributions().get("Declared food context"));
        assertEquals(0, result.contributions().get("Reported added sugars deduction"));
        assertTrue(result.limitation().contains("Naturally occurring total sugars"));
    }

    @Test void naturalTotalSugarsDoNotTriggerAddedSugarDeduction() {
        NutritionFacts n = banana();
        NutritionFacts highNaturalSugar = new NutritionFacts(
                100, 89.0, 1.1, 22.8, 0.3, 2.6, null, 0.1, 1.0, null,
                ServingUnit.GRAMS, 17.0);
        Product base = new Product("A", n, "Fruit", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        Product alternative = new Product("B", highNaturalSugar, "Fruit", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        assertEquals(strategy.score(base, List.of()).score(), strategy.score(alternative, List.of()).score());
    }

    @Test void reportedAddedSugarsAndSodiumHaveTransparentDeductions() {
        Product low = new Product("A", new NutritionFacts(100, 100.0, 1.0, 15.0, 1.0,
                1.0, 0.0, 0.1, 10.0, null), "ingredients");
        Product high = new Product("B", new NutritionFacts(100, 100.0, 1.0, 15.0, 1.0,
                1.0, 10.0, 0.1, 650.0, null), "ingredients");
        assertTrue(strategy.score(low, List.of()).score() > strategy.score(high, List.of()).score());
    }

    @Test void ingredientCountDoesNotDecreaseScore() {
        Product n = new Product("Example", banana(), "many ingredients");
        assertEquals(strategy.score(n, List.of()).score(),
                strategy.score(n, java.util.Collections.nCopies(20, new Ingredient("test", "test"))).score());
    }

    @Test void labelServingSizeCannotChangeScore() {
        NutritionFacts base = banana();
        NutritionFacts scaled = new ServingCalculator().calculateForServing(base, 200);
        Product a = new Product("A", base, "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        Product b = new Product("B", scaled, "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        assertEquals(strategy.score(a, List.of()).score(), strategy.score(b, List.of()).score());
    }

    @Test void sparseLabelIsCappedAndMarkedProvisional() {
        Product empty = new Product("Minimal fields",
                new NutritionFacts(100, null, null, null, null,
                        null, null, null, null, null),
                "", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        ScoreBreakdown result = strategy.score(empty, List.of());
        assertTrue(result.score() <= 65);
        assertTrue(result.provisional());
        assertTrue(result.limitation().contains("Low evidence coverage"));
    }

    @Test void scoreVersionsCannotBeMixedInSavedComparison() {
        Product product = new Product("Test food", banana(), "Banana");
        var normalized = new ca.yorku.nutrilens.service.NutritionAnalyzer(
                new ServingCalculator()).normalizePer100(banana());
        ProductAnalysis oldAnalysis = new ProductAnalysis(product, List.of(), normalized,
                new ScoreBreakdown(54, java.util.Map.of("Base", 50), true, "old formula"));
        ProductAnalysis newAnalysis = new ProductAnalysis(product, List.of(), normalized,
                strategy.score(product, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new ca.yorku.nutrilens.service.ComparisonService().compare(oldAnalysis, newAnalysis));
    }

    @Test void categoriesAreNotInferredFromProductName() {
        Product notClassified = new Product("Banana", banana(), "Banana");
        assertEquals(FoodCategory.UNSPECIFIED, notClassified.foodCategory());
        assertTrue(strategy.score(notClassified, List.of()).score()
                < strategy.score(new Product("Banana", banana(), "Banana",
                    FoodCategory.WHOLE_FRUIT_VEGETABLE), List.of()).score());
    }
}
