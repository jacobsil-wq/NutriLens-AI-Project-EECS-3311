package ca.yorku.nutrilens;

import ca.yorku.nutrilens.model.*;
import ca.yorku.nutrilens.scoring.StandardScoringStrategy;
import ca.yorku.nutrilens.service.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MicronutrientPipelineTests {
    private static Micronutrients sample() {
        return new Micronutrients(8.7, null, 5.0, 0.26, 358.0, 27.0, null);
    }

    private static NutritionFacts banana(Micronutrients m, Double legacyDv) {
        return new NutritionFacts(new ServingBasis(100, ServingUnit.GRAMS),
                89.0, 1.1, 22.8, 0.3, 2.6, null, 0.1, 1.0,
                legacyDv, 12.2, m);
    }

    @Test void preservesAbsentVsZero() {
        var m = new Micronutrients(0.0, null, 30.0, null, null, null, null);
        assertEquals(2, m.reportedCount());
        assertEquals(0.0, m.vitaminCMg());
        assertNull(m.vitaminDMcg());
        assertEquals(0, Micronutrients.empty().reportedCount());
    }

    @Test void servingCalculatorScalesAllSevenAndKeepsMissingUnknown() {
        var original = banana(sample(), null);
        var per200 = new ServingCalculator().calculateForServing(original, 200);
        assertEquals(716.0, per200.micronutrients().potassiumMg());
        assertEquals(17.4, per200.micronutrients().vitaminCMg());
        assertEquals(0.52, per200.micronutrients().ironMg());
        assertNull(per200.micronutrients().vitaminDMcg());
        assertEquals(358.0, original.micronutrients().potassiumMg());
    }

    @Test void parserReadsBilingualAmountsWithoutGuessingDailyValues() {
        var parsed = new NutritionParser().parse("""
                Nutrition Facts
                Per 1 cup (250 mL)
                Calories 110
                Potassium 450 mg 13%
                Calcium 30 mg 2%
                Iron / Fer 0 mg 0%
                Vitamin C / Vitamine C 9 mg
                Vitamin D 2 mcg
                Magnesium 15 mg
                Vitamin B12 0.5 µg
                """);
        assertEquals(450.0, parsed.micronutrients().potassiumMg());
        assertEquals(30.0, parsed.micronutrients().calciumMg());
        assertEquals(0.0, parsed.micronutrients().ironMg());
        assertEquals(9.0, parsed.micronutrients().vitaminCMg());
        assertEquals(2.0, parsed.micronutrients().vitaminDMcg());
        assertEquals(15.0, parsed.micronutrients().magnesiumMg());
        assertEquals(0.5, parsed.micronutrients().vitaminB12Mcg());
        assertEquals(250.0, parsed.servingMillilitres());
        assertEquals(7, parsed.toProduct("Juice").nutrition().micronutrients().reportedCount());
    }

    @Test void percentOnlyDoesNotInventMassQuantity() {
        var parsed = new NutritionParser().parse("Vitamin C 35%\nCalcium 2%\nCalories 100");
        assertNull(parsed.micronutrients().vitaminCMg());
        assertNull(parsed.micronutrients().calciumMg());
    }

    @Test void validationRejectsInvalidAmounts() {
        var invalid = new Micronutrients(Double.NaN, null, null, null, null, null, null);
        assertThrows(IllegalArgumentException.class, invalid::validate);
        assertThrows(IllegalArgumentException.class,
                () -> new Micronutrients(null, null, null, -3.0, null, null, null).validate());
    }

    @Test void typedMicrosAreNotStackedWithLegacyAggregate() {
        var standard = new StandardScoringStrategy();
        var typed = new Product("Banana", banana(sample(), null), "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        var both = new Product("Banana", banana(sample(), 99.0), "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        var scoreTyped = standard.score(typed, List.of());
        var scoreBoth = standard.score(both, List.of());
        assertEquals(scoreTyped.score(), scoreBoth.score());
        assertTrue(scoreBoth.contributions().get("Reported micronutrients contribution") >= 0);
        assertTrue(scoreBoth.provisional());
        assertTrue(scoreTyped.score() >= 80);
    }

    @Test void completenessIncludesMicronutrients() {
        var metrics = NutritionDashboardMetrics.from(banana(sample(), null));
        assertEquals(17, metrics.totalNutrients());
        assertEquals(5, sample().reportedCount());
        assertEquals(13, metrics.knownNutrients());
    }

    @Test void htmlAndPlainTextIncludeReportedMicronutrients() {
        var product = new Product("Banana", banana(sample(), null), "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        var analysis = new ProductAnalysisFacade(new InputValidator(), new IngredientParser(),
                new NutritionAnalyzer(new ServingCalculator()),
                new ca.yorku.nutrilens.scoring.ScoringEngine(new StandardScoringStrategy()))
                .analyzeProduct(product);
        String html = new HtmlAnalysisReportService().render(analysis);
        String text = new ReportExportService().formatAnalysis(analysis);
        assertTrue(html.contains("Micronutrient atlas"));
        assertTrue(html.contains("Potassium"));
        assertTrue(text.contains("Potassium (mg): 358.0"));
        assertTrue(text.contains("Vitamin D (mcg): Unavailable"));
    }

    @Test void comparisonKeepsAmountUnitsAndRejectsOldScoringVersion() {
        var f = banana(sample(), null);
        var product = new Product("Banana", f, "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        var analyzer = new NutritionAnalyzer(new ServingCalculator());
        var score = new StandardScoringStrategy().score(product, List.of());
        var current = new ProductAnalysis(product, List.of(), analyzer.normalizePer100(f), score);
        var previous = new ProductAnalysis(product, List.of(), analyzer.normalizePer100(f),
                new ScoreBreakdown(80, java.util.Map.of("Starting point", 62), true, "Prototype v2"));
        assertThrows(IllegalArgumentException.class, () -> new ComparisonService().compare(current, previous));
        var result = new ComparisonService().compare(current, current);
        assertTrue(result.nutrientsPer100g().containsKey("Vitamin C (mg)"));
    }
}
