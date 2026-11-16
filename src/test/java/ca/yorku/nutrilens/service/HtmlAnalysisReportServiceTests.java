package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;

class HtmlAnalysisReportServiceTests {
    @Test void escapesProductNamesAndIncludesDataQualityContext() {
        var p = new Product("Cookies <script>alert(1)</script>",
                new NutritionFacts(new ServingBasis(40, ServingUnit.GRAMS),
                170.0, 3.0, 20.0, 8.0, 1.0, null, 2.0, 120.0, null, 12.0),
                "Wheat & cocoa");
        var analysis = new ProductAnalysis(p, List.of(), p.nutrition(),
                new ScoreBreakdown(61, Map.of("Fibre", 2), true, "Prototype score only"));
        String html = new HtmlAnalysisReportService().render(analysis);
        assertTrue(html.contains("Cookies &lt;script&gt;alert(1)&lt;/script&gt;"));
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("Wheat &amp; cocoa"));
        assertTrue(html.contains("Total sugars"));
        assertTrue(html.contains("Not reported"));
        assertTrue(html.contains("/ 100"));
        assertTrue(html.contains("Print this page to PDF"));
    }
}
