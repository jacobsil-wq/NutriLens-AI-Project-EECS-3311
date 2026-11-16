package ca.yorku.nutrilens.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExpandedRiskProfilesTests {
    private final IngredientRiskAssessmentService service = new IngredientRiskAssessmentService();

    @Test void recognizesVitaminCAliases() {
        var first = service.assess("Ascorbic acid");
        var second = service.assess("E300");
        assertTrue(first.assessed());
        assertEquals(first.overallAssessment(), second.overallAssessment());
        assertTrue(first.toPlainText().contains("https://"));
    }

    @Test void recognizesSodiumBenzoateAndShowsIntakeLimitContext() {
        var first = service.assess("Sodium benzoate");
        var second = service.assess("E211");
        assertTrue(first.assessed());
        assertEquals(first.overallAssessment(), second.overallAssessment());
        assertTrue(first.toPlainText().contains("0–20"));
    }

    @Test void productScreeningFlagsRelevantCombinationWithoutRiskVerdict() {
        var list = java.util.List.of(service.assess("Ascorbic acid"),
                service.assess("Sodium benzoate"));
        var screening = new ca.yorku.nutrilens.model.ProductRiskScreening("Example drink", list, 2, 0);
        String text = screening.toPlainText();
        assertTrue(text.contains("FORMULATION NOTE"));
        assertTrue(text.contains("does NOT establish"));
        assertTrue(text.contains("NOT an overall product safety rating"));
    }

    @Test void unknownIngredientIsStillUnassessed() {
        assertFalse(service.assess("Unreviewed sample ingredient").assessed());
    }
}
