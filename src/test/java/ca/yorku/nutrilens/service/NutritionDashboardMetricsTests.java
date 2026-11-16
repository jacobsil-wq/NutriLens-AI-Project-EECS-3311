package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.NutritionFacts;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NutritionDashboardMetricsTests {
    @Test void countsZeroAsReportedButNotNull() {
        var facts = new NutritionFacts(40, 0.0, 0.0, null, null,
                null, null, null, null, null);
        var result = NutritionDashboardMetrics.from(facts);
        assertEquals(2, result.knownNutrients());
        assertEquals(17, result.totalNutrients());
        assertEquals(0.0, result.proteinShare());
    }

    @Test void showsSharesOfReportedMacroGrams() {
        var facts = new NutritionFacts(40, 180.0, 5.0, 20.0, 5.0,
                3.0, null, 1.0, 75.0, null);
        var result = NutritionDashboardMetrics.from(facts);
        assertEquals(5.0 / 30.0, result.proteinShare());
        assertEquals(20.0 / 30.0, result.carbohydrateShare());
        assertEquals(5.0 / 30.0, result.fatShare());
        assertEquals(7, result.knownNutrients());
    }

    @Test void missingMacrosDoNotProduceInvalidPercentages() {
        var facts = new NutritionFacts(40, null, null, null, null,
                null, null, null, null, null);
        var result = NutritionDashboardMetrics.from(facts);
        assertEquals(0, result.knownNutrients());
        assertEquals(0.0, result.proteinShare());
        assertEquals(0.0, result.carbohydrateShare());
        assertEquals(0.0, result.fatShare());
    }
}
