package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.*;
import ca.yorku.nutrilens.repository.SavedAnalysis;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SavedProductRecommendationServiceTests {
    private ProductAnalysis analyzed(String name, double amount, ServingUnit unit,
            Double calories, Double protein, Double carbs, Double sugar, Double sodium) {
        NutritionFacts facts = new NutritionFacts(new ServingBasis(amount, unit),
                calories, protein, carbs, 1.0, 2.0, null, 0.0, sodium, null, sugar);
        NutritionFacts normalized = new NutritionAnalyzer(new ServingCalculator()).normalizePer100(facts);
        return new ProductAnalysis(new Product(name, facts, ""), List.of(), normalized,
                new ScoreBreakdown(50, Map.of("Base", 50), true, "prototype"));
    }
    private SavedAnalysis saved(String id, ProductAnalysis a) {
        return new SavedAnalysis(id, "2026-11-14", a);
    }

    @Test void returnsOnlySavedSameUnitAndNotCurrentProduct() {
        ProductAnalysis current = analyzed("Juice A", 250, ServingUnit.MILLILITRES,
                110.0, 2.0, 26.0, 22.0, 0.0);
        ProductAnalysis similar = analyzed("Juice B", 100, ServingUnit.MILLILITRES,
                46.0, 0.7, 10.0, 8.5, 0.0);
        ProductAnalysis solid = analyzed("Cereal", 100, ServingUnit.GRAMS,
                46.0, 0.7, 10.0, 8.5, 0.0);
        var results = new SavedProductRecommendationService().recommend(current, List.of(
                saved("current", current), saved("solid", solid), saved("similar", similar)));
        assertEquals(1, results.size());
        assertEquals("similar", results.getFirst().savedAnalysisId());
        assertTrue(results.getFirst().toPlainText().contains("saved analyses"));
    }

    @Test void rejectsInsufficientInformationAndDoesNotRankByHealth() {
        ProductAnalysis complete = analyzed("Target", 100, ServingUnit.GRAMS,
                100.0, 2.0, 26.0, 10.0, 50.0);
        ProductAnalysis sparse = analyzed("Sparse", 100, ServingUnit.GRAMS,
                null, null, null, null, 50.0);
        assertTrue(new SavedProductRecommendationService().recommend(complete,
                List.of(saved("s", sparse))).isEmpty());
    }

    @Test void sortsBySimilarityAndLimitsToFive() {
        ProductAnalysis target = analyzed("Current", 100, ServingUnit.GRAMS,
                120.0, 2.0, 26.0, 10.0, 100.0);
        var history = new java.util.ArrayList<SavedAnalysis>();
        for (int i=0; i<8; i++) {
            history.add(saved("id"+i, analyzed("Candidate " + i, 100, ServingUnit.GRAMS,
                120.0+i*10, 2.0, 26.0, 10.0, 100.0)));
        }
        var output = new SavedProductRecommendationService().recommend(target, history);
        assertEquals(5, output.size());
        assertEquals("Candidate 0", output.getFirst().productName());
    }
}
