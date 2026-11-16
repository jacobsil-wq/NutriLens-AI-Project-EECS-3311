
package ca.yorku.nutrilens;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ca.yorku.nutrilens.app.AppFactory;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.repository.AnalysisRepository;
import ca.yorku.nutrilens.repository.JsonAnalysisRepository;
import ca.yorku.nutrilens.repository.SavedAnalysis;

class AnalysisRepositoryTests {

    @Test
    void saveLoadAndDeleteAnalysis(@TempDir Path tempDir)
            throws IOException {

        // 1. Create a sample product
        Product product = new Product(
                "Granola Bar",
                new NutritionFacts(
                        40,
                        150.0,
                        5.0,
                        22.0,
                        5.0,
                        4.0,
                        3.0,
                        1.0,
                        125.0,
                        null
                ),
                "Oats, almonds, dried fruit"
        );

        // 2. Analyze the product
        ProductAnalysis analysis =
                AppFactory.createController()
                        .submitProduct(product);

        // 3. Create a temporary JSON repository
        Path file = tempDir.resolve("analyses.json");

        AnalysisRepository repository =
                new JsonAnalysisRepository(file);

        // 4. Save the analysis
        String id = repository.save(analysis);

        assertNotNull(id);
        assertEquals(1, repository.list().size());

        // 5. Load the analysis
        SavedAnalysis saved =
                repository.findById(id).orElseThrow();

        assertEquals("Granola Bar",
                saved.analysis().product().name());

        assertEquals(analysis, saved.analysis());

        // 6. Simulate reopening the application
        AnalysisRepository reopened =
                new JsonAnalysisRepository(file);

        assertTrue(reopened.findById(id).isPresent());

        // 7. Delete the analysis
        assertTrue(reopened.delete(id));

        assertTrue(reopened.findById(id).isEmpty());

        assertEquals(0, reopened.list().size());
    }
}
