package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ProductRiskScreeningServiceTests {
    @Test void countsOnlyReviewedProfilesWithoutInventingProductSafety() {
        Product p = new Product("Sample", new NutritionFacts(50, null, null, null, null,
                null, null, null, null, null), "Citric acid, oats, E330, oats");
        var ingredients = new IngredientParser().parseIngredients(p.rawIngredients());
        var analysis = new ProductAnalysis(p, ingredients, p.nutrition(),
                new ScoreBreakdown(50, Map.of("Base",50), true, "prototype"));
        var report = new ProductRiskScreeningService(new IngredientRiskAssessmentService()).screen(analysis);
        assertEquals(2, report.reviewed());  // both names recognized; distinct label entries
        assertEquals(1, report.unassessed()); // oats deduplicated
        assertEquals(3, report.ingredientReports().size());
        assertTrue(report.toPlainText().contains("NOT an overall product safety rating"));
        assertTrue(report.toPlainText().contains("ecfr.gov"));
    }

    @Test void missingIngredientsCannotBeCalledSafe() {
        Product p = new Product("No list", new NutritionFacts(50, null,null,null,null,null,null,null,null,null), "");
        var report = new ProductRiskScreeningService(new IngredientRiskAssessmentService()).screen(
                new ProductAnalysis(p, List.of(), p.nutrition(),
                    new ScoreBreakdown(50, Map.of(), true, "prototype")));
        assertEquals(0, report.reviewed());
        assertEquals(0, report.unassessed());
    }
}
