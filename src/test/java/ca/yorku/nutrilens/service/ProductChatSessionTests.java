package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.external.LLMClient;
import ca.yorku.nutrilens.model.*;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ProductChatSessionTests {

    private ProductAnalysis sample(String name, String ingredients) {
        var facts = new NutritionFacts(40, 160.0, 4.0, 24.0, 5.0,
                2.0, null, 1.0, 75.0, null);
        var product = new Product(name, facts, ingredients);
        return new ProductAnalysis(product, List.of(), facts,
                new ScoreBreakdown(70, Map.of(), true, "Prototype rating"));
    }

    @Test void remembersFollowUpAndKeepsUnknownNutrientsUnknown() throws Exception {
        AtomicReference<String> prompt = new AtomicReference<>();
        AtomicInteger calls = new AtomicInteger();
        LLMClient fake = p -> { prompt.set(p); return "Response " + calls.incrementAndGet(); };
        var session = new ProductChatSession(fake);
        var product = sample("Cereal", "Oats");
        assertEquals("Response 1", session.ask(product, "What is its protein?"));
        assertEquals("Response 2", session.ask(product, "What about its sugar?"));
        assertTrue(prompt.get().contains("What is its protein?"));
        assertTrue(prompt.get().contains("Response 1"));
        assertTrue(prompt.get().contains("Added sugars: unknown"));
        assertEquals(2, session.history().size());
    }

    @Test void newProductResetsConversation() throws Exception {
        AtomicReference<String> prompt = new AtomicReference<>();
        var session = new ProductChatSession(p -> { prompt.set(p); return "fine"; });
        session.ask(sample("A", "Oats"), "First product question");
        session.ask(sample("B", "Rice"), "Second product question");
        assertFalse(prompt.get().contains("First product question"));
        assertEquals(1, session.history().size());
    }

    @Test void failedApiCallDoesNotPolluteHistory() throws Exception {
        var session = new ProductChatSession(p -> { throw new IOException("HTTP 429"); });
        assertThrows(IOException.class, () -> session.ask(sample("A", "Oats"), "Question"));
        assertTrue(session.history().isEmpty());
    }

    @Test void limitsStoredHistoryToSixTurns() throws Exception {
        var session = new ProductChatSession(p -> "answer");
        var product = sample("A", "Oats");
        for (int i = 0; i < 8; i++) session.ask(product, "Question " + i);
        assertEquals(6, session.history().size());
        assertEquals("Question 2", session.history().get(0).question());
        session.reset();
        assertTrue(session.history().isEmpty());
    }

    @Test void includesReviewedProfileOnlyForNamedIngredient() throws Exception {
        AtomicReference<String> prompt = new AtomicReference<>();
        var session = new ProductChatSession(p -> { prompt.set(p); return "yes"; });
        session.ask(sample("Soda", "Water, citric acid"), "What about acid?");
        assertTrue(prompt.get().contains("REVIEWED INGREDIENT EVIDENCE"));
        assertTrue(prompt.get().contains("Citric acid"));
        session.ask(sample("Soda", "Water, sugar"), "What about risk?");
        assertTrue(prompt.get().contains("None attached"));
    }

    @Test void attachesAdditionalReviewedProfilesWhenListed() throws Exception {
        AtomicReference<String> prompt = new AtomicReference<>();
        var session = new ProductChatSession(p -> { prompt.set(p); return "yes"; });
        session.ask(sample("Drink", "Water, ascorbic acid, sodium benzoate"), "Which are reviewed?");
        assertTrue(prompt.get().contains("Sodium benzoate (E211)"));
        assertTrue(prompt.get().contains("Ascorbic acid (vitamin C, E300)"));
    }

    @Test void rejectsBlankAndOverlongQuestions() {
        var session = new ProductChatSession(p -> "answer");
        var product = sample("A", "Oats");
        assertThrows(IllegalArgumentException.class, () -> session.ask(product, "  "));
        assertThrows(IllegalArgumentException.class, () -> session.ask(product, "a".repeat(501)));
    }
}
