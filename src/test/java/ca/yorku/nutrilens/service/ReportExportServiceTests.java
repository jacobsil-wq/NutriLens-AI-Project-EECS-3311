package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ReportExportServiceTests {
    @TempDir Path tempDir;
    private final ReportExportService service = new ReportExportService();

    @Test
    void writesUtf8Report() throws Exception {
        Path file = tempDir.resolve("report.txt");
        assertEquals(file.toAbsolutePath(), service.exportText("Citric acid — reviewed", file));
        assertEquals("Citric acid — reviewed", Files.readString(file));
    }

    @Test
    void rejectsEmptyReport() {
        assertThrows(IllegalArgumentException.class,
                () -> service.exportText("  ", tempDir.resolve("empty.txt")));
    }

    @Test
    void formatsServingUnitAndKeepsSugarTypesDistinct() {
        var facts = new NutritionFacts(new ServingBasis(250, ServingUnit.MILLILITRES),
                110.0, 2.0, 26.0, 0.0, 0.0, null, 0.0, 0.0, null, 22.0);
        var analysis = new ProductAnalysis(
                new Product("Juice", facts, "Water, orange juice"),
                java.util.List.of(), facts,
                new ScoreBreakdown(68, Map.of("example", -2), true, "Limited information"));
        String report = service.formatAnalysis(analysis);
        assertTrue(report.contains("250.0 mL"));
        assertTrue(report.contains("Total sugars: 22.0 g"));
        assertTrue(report.contains("Added sugar: Unavailable"));
        assertTrue(report.contains("Prototype score: 68/100"));
    }
}
