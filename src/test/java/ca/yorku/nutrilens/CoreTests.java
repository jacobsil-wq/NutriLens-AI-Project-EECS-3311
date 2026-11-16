package ca.yorku.nutrilens;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ca.yorku.nutrilens.app.AppFactory;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ScoreBreakdown;
import ca.yorku.nutrilens.scoring.ScoringEngine;
import ca.yorku.nutrilens.scoring.StandardScoringStrategy;
import ca.yorku.nutrilens.service.IngredientParser;
import ca.yorku.nutrilens.service.ServingCalculator;

class CoreTests {

    private static Product sample() {
        return new Product("Food", new NutritionFacts(50, 200.0, 5.0, 20.0, 6.0,
                3.0, 2.0, 1.0, 100.0, null), "Oats, almonds, fruit");
    }

    @Test
    void servingMathPreservesOriginalAndUnavailable() {
        var f = sample().nutrition();
        var doubled = new ServingCalculator().calculateForServing(f, 100);
        assertEquals(400.0, doubled.calories());
        assertNull(doubled.selectedMicronutrientsDvPercent());
        assertEquals(200.0, f.calories());
    }

    @Test
    void parserDoesNotSplitNestedIngredients() {
        var parts = new IngredientParser().parseIngredients("Oil (olive, sunflower), salt");
        assertEquals(2, parts.size());
        assertEquals("Oil (olive, sunflower)", parts.getFirst().name());
    }

    @Test
    void facadeNotifiesAndScores() {
        var ctrl = AppFactory.createController();
        List<String> events = new ArrayList<>();
        ctrl.facade().addObserver(events::add);
        var result = ctrl.submitProduct(sample());
        assertEquals(4, events.size());
        assertTrue(result.scoreBreakdown().score() >= 1 && result.scoreBreakdown().score() <= 100);
        assertEquals(10.0, result.nutritionPer100g().proteinG());
    }

    @Test
    void invalidServingRejected() {
        var ctrl = AppFactory.createController();
        var bad = new Product("Bad", new NutritionFacts(0, null, null, null, null,
                null, null, null, null, null), "");
        assertThrows(IllegalArgumentException.class, () -> ctrl.submitProduct(bad));
    }

    @Test
    void strategyIsActuallyDelegated() {
        var engine = new ScoringEngine(new StandardScoringStrategy());
        engine.setStrategy((product, ingredients) -> new ScoreBreakdown(73, Map.of("Test", 73), true, "Test"));
        assertEquals(73, engine.calculateScore(sample(), List.of()).score());
    }
}
