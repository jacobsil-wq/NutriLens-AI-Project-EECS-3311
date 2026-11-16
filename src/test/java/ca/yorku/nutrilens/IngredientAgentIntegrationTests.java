package ca.yorku.nutrilens;

import ca.yorku.nutrilens.app.AppFactory;
import ca.yorku.nutrilens.external.LLMClient;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IngredientAgentIntegrationTests {

    @Test
    void controllerDelegatesToConfiguredAiClient() throws Exception {
        LLMClient fake = prompt -> "FAKE ANSWER: " + prompt;
        var controller = AppFactory.createController(fake);

        String explanation = controller.explainIngredient("Citric acid");
        assertTrue(explanation.contains("Citric acid"));

        var product = new Product("Test oats",
                new NutritionFacts(40, 160.0, 4.0, 26.0, 5.0,
                        2.0, null, 0.0, 80.0, null),
                "Oats, nuts");
        var analysis = controller.submitProduct(product);
        String response = controller.askAboutProduct(analysis, "What is the protein?");
        assertTrue(response.contains("Test oats"));
        assertTrue(response.contains("Oats, nuts"));
        assertTrue(response.contains("What is the protein?"));
    }
}
