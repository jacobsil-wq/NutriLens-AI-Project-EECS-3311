package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.OCRResult;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class TesseractSelectionTests {
    @Test void extractsTsvWordsAndConfidence() {
        var lines = List.of("level\tpage_num\tblock_num\tpar_num\tline_num\tword_num\tleft\ttop\twidth\theight\tconf\ttext",
            "5\t1\t1\t1\t1\t1\t0\t0\t5\t8\t90\tProtein",
            "5\t1\t1\t1\t1\t2\t6\t0\t5\t8\t80\t2g",
            "5\t1\t1\t1\t2\t1\t0\t10\t5\t8\t70\tSodium");
        OCRResult result = TesseractOCRAdapter.parseTsv(lines);
        assertTrue(result.rawText().contains("Protein 2g\nSodium"));
        assertEquals(80.0, result.confidence());
    }
    @Test void scoresRelevantNutrientKeywords() {
        assertTrue(TesseractOCRAdapter.keywordHits("Calories 120\nCarbohydrate 27g\nProtein 2g") >= 3);
        assertEquals(0, TesseractOCRAdapter.keywordHits("This is not a product label"));
    }
}
