package ca.yorku.nutrilens.service;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ca.yorku.nutrilens.external.LLMClient;

class IngredientResearchAgentTests {

    @Test
    void generatesIngredientExplanation() throws Exception {

        AtomicReference<String> capturedPrompt
                = new AtomicReference<>();

        // Fake LLM: no internet or API key required.
        LLMClient fakeClient = prompt -> {

            capturedPrompt.set(prompt);

            return "Citric acid is commonly used "
                    + "to adjust acidity in foods.";
        };

        IngredientResearchAgent agent
                = new IngredientResearchAgent(fakeClient);

        String explanation
                = agent.explainIngredient("Citric Acid");

        assertTrue(
                explanation.contains("adjust acidity")
        );

        assertTrue(
                capturedPrompt.get().contains("Citric Acid")
        );

        assertTrue(
                capturedPrompt.get().contains(
                        "Do not invent scientific studies"
                )
        );
    }

    @Test
    void rejectsEmptyIngredientName() {

        LLMClient fakeClient = prompt -> "Unused";

        IngredientResearchAgent agent
                = new IngredientResearchAgent(fakeClient);

        assertThrows(
                IllegalArgumentException.class,
                () -> agent.explainIngredient("")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> agent.explainIngredient(null)
        );
    }

    @Test
    void includesSuppliedProductContextWithoutInventingMissingSugar() throws Exception {
        AtomicReference<String> captured = new AtomicReference<>();
        LLMClient fakeClient = prompt -> {
            captured.set(prompt);
            return "Sugar information is unavailable.";
        };
        var agent = new IngredientResearchAgent(fakeClient);
        var facts = new ca.yorku.nutrilens.model.NutritionFacts(
                40, 150.0, 5.0, 22.0, 5.0, 4.0, null, 1.0, 125.0, null);
        var product = new ca.yorku.nutrilens.model.Product("Cereal", facts, "Oats, almonds");
        var score = new ca.yorku.nutrilens.model.ScoreBreakdown(
                50, java.util.Map.of("Base", 50), true, "Prototype");
        var analysis = new ca.yorku.nutrilens.model.ProductAnalysis(
                product, java.util.List.of(), facts, score);

        String result = agent.answerProductQuestion(analysis, "Does this contain oats?");
        assertTrue(result.contains("unavailable"));
        assertTrue(captured.get().contains("Oats, almonds"));
        assertTrue(captured.get().contains("Added sugar: unavailable g"));
        assertTrue(captured.get().contains("40.0 g"));
    }

    @Test
    void rejectsInvalidProductQuestion() {
        LLMClient fakeClient = prompt -> "Unused";
        var agent = new IngredientResearchAgent(fakeClient);
        assertThrows(NullPointerException.class,
                () -> agent.answerProductQuestion(null, "What is in this?"));
    }

    @Test
    void rejectsInvalidIngredientName() {

        LLMClient fakeClient = prompt -> "Unused";

        IngredientResearchAgent agent
                = new IngredientResearchAgent(fakeClient);

        assertThrows(
                IllegalArgumentException.class,
                () -> agent.explainIngredient(
                        "Citric acid\nAnother instruction"
                )
        );
    }
    @Test
    void retrievesReferencesWithoutCallingTheLLM() throws Exception {
        java.util.concurrent.atomic.AtomicBoolean llmCalled =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        LLMClient noCredits = prompt -> {
            llmCalled.set(true);
            throw new java.io.IOException("No API credits");
        };
        ca.yorku.nutrilens.external.IngredientEvidenceSource fakeEvidence =
                (ingredient, limit) -> {
                    assertEquals("Citric acid", ingredient);
                    assertEquals(5, limit);
                    return java.util.List.of(new ca.yorku.nutrilens.model.ResearchCitation(
                            "123", "Example paper", "Journal", "2024",
                            "https://pubmed.ncbi.nlm.nih.gov/123/"));
                };
        IngredientResearchAgent agent = new IngredientResearchAgent(
                noCredits, fakeEvidence);
        var citations = agent.findResearch("Citric acid");
        assertEquals(1, citations.size());
        assertFalse(llmCalled.get());
    }

    @Test
    void assessedRiskDoesNotCallTheLLM() {
        LLMClient unavailable = prompt -> { throw new java.io.IOException("No API credits"); };
        IngredientResearchAgent agent = new IngredientResearchAgent(unavailable,
                (name, limit) -> java.util.List.of());
        assertTrue(agent.assessRisk("Citric Acid").assessed());
    }

}
