
package ca.yorku.nutrilens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;

class NutritionFactsUnitTests {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void supportsLiquidServing() {

        NutritionFacts juice = new NutritionFacts(
            new ServingBasis(
                250, ServingUnit.MILLILITRES
            ),
            110.0,
            2.0,
            26.0,
            0.0,
            0.0,
            null,
            0.0,
            0.0,
            null
        );

        assertEquals(250.0, juice.servingAmount());

        assertEquals(
            ServingUnit.MILLILITRES,
            juice.servingUnit()
        );

        assertThrows(
            IllegalStateException.class,
            juice::servingGrams
        );
    }

    @Test
    void existingGramConstructorStillWorks() {

        NutritionFacts food = new NutritionFacts(
            40, 150.0, 5.0, 22.0, 5.0,
            4.0, 3.0, 1.0, 125.0, null
        );

        assertEquals(40.0, food.servingGrams());
        assertEquals(ServingUnit.GRAMS, food.servingUnit());
    }

    @Test
    void readsLegacyJson() throws Exception {

        String oldJson = """
            {
                "servingGrams": 40,
                "calories": 150,
                "proteinG": 5
            }
            """;

        NutritionFacts food = mapper.readValue(
            oldJson, NutritionFacts.class
        );

        assertEquals(40.0, food.servingAmount());
        assertEquals(ServingUnit.GRAMS, food.servingUnit());
    }

    @Test
    void preservesLiquidUnitAfterSaving() throws Exception {

        NutritionFacts original = new NutritionFacts(
            new ServingBasis(
                250, ServingUnit.MILLILITRES
            ),
            110.0, 2.0, 26.0, 0.0, 0.0,
            null, 0.0, 0.0, null
        );

        String json = mapper.writeValueAsString(original);

        NutritionFacts restored = mapper.readValue(
            json, NutritionFacts.class
        );

        assertEquals(original, restored);
    }
    @Test
    void oldJsonStillLoadsWithUnknownTotalSugar() throws Exception {
        var old = mapper.readValue("""
            {"servingGrams": 100, "calories": 120, "servingUnit": "GRAMS"}
            """, NutritionFacts.class);
        assertNull(old.totalSugarG());
        assertEquals(100.0, old.servingAmount());
    }

    @Test
    void totalSugarSurvivesJsonRoundTrip() throws Exception {
        var juice = new NutritionFacts(new ServingBasis(250, ServingUnit.MILLILITRES),
                110.0, 2.0, 26.0, 0.0, 0.0, null, 0.0, 0.0, null, 22.0);
        var restored = mapper.readValue(mapper.writeValueAsString(juice), NutritionFacts.class);
        assertEquals(22.0, restored.totalSugarG());
        assertNull(restored.addedSugarG());
        assertEquals(ServingUnit.MILLILITRES, restored.servingUnit());
    }
}
