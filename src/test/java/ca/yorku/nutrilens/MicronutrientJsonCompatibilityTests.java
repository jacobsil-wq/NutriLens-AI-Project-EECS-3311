package ca.yorku.nutrilens;

import ca.yorku.nutrilens.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MicronutrientJsonCompatibilityTests {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test void olderSavedFactsDefaultToUnreportedMicronutrients() throws Exception {
        NutritionFacts old = mapper.readValue("""
                {"servingGrams":40,"calories":150,"proteinG":5}
                """, NutritionFacts.class);
        assertEquals(0, old.micronutrients().reportedCount());
        assertEquals(ServingUnit.GRAMS, old.servingUnit());
    }

    @Test void serializesNamedAmountsWithoutChangingMissingToZero() throws Exception {
        NutritionFacts original = new NutritionFacts(
                new ServingBasis(250, ServingUnit.MILLILITRES),
                110.0,2.0,26.0,0.0,0.0,null,0.0,0.0,null,22.0,
                new Micronutrients(9.0,null,30.0,0.0,450.0,null,0.5));
        String json = mapper.writeValueAsString(original);
        NutritionFacts restored = mapper.readValue(json, NutritionFacts.class);
        assertEquals(original,restored);
        assertNull(restored.micronutrients().vitaminDMcg());
        assertEquals(0.0,restored.micronutrients().ironMg());
    }
}
