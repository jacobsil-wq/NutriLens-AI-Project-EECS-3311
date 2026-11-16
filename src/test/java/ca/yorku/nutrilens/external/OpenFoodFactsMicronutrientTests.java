package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.ServingUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OpenFoodFactsMicronutrientTests {
    @Test void standardizedGramFieldsConvertToMgAndMcg() throws Exception {
        String body = """
                {"status":1,"product":{"product_name":"Sample drink",
                "nutriments":{"energy-kcal_100ml":44,"vitamin-c_100ml":0.009,
                "vitamin-d_100ml":0.000002,"vitamin-b12_100ml":0.0000005,
                "potassium_100ml":0.45,"calcium_100ml":0.03,"iron_100ml":0}}}
                """;
        var n = OpenFoodFactsAdapter.parseProductJson(body).nutrition();
        assertEquals(ServingUnit.MILLILITRES, n.servingUnit());
        assertEquals(9.0, n.micronutrients().vitaminCMg());
        assertEquals(2.0, n.micronutrients().vitaminDMcg());
        assertEquals(0.5, n.micronutrients().vitaminB12Mcg());
        assertEquals(450.0, n.micronutrients().potassiumMg());
        assertEquals(30.0, n.micronutrients().calciumMg());
        assertEquals(0.0, n.micronutrients().ironMg());
        assertNull(n.micronutrients().magnesiumMg());
    }
}
