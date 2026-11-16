package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.ServingUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OpenFoodFactsAdapterLiquidTests {
    @Test void importsLiquidOnlyWhen100MlNutrientsAreAvailable() throws Exception {
        String json = """
        {"status":1,"product":{"product_name":"Juice","ingredients_text":"Water, fruit",
          "nutriments":{"energy-kcal_100ml":44,"proteins_100ml":0.8,"carbohydrates_100ml":10.4,
            "fat_100ml":0,"sugars_100ml":8.8,"sodium_100ml":0.01}}}
        """;
        var result = OpenFoodFactsAdapter.parseProductJson(json);
        assertEquals(ServingUnit.MILLILITRES, result.nutrition().servingUnit());
        assertEquals(44.0, result.nutrition().calories());
        assertEquals(10.0, result.nutrition().sodiumMg());
        assertNull(result.nutrition().addedSugarG());
        assertEquals(8.8, result.nutrition().totalSugarG());
    }
    @Test void retainsGramsWhenOnly100gNutrientsExist() throws Exception {
        String json = """
        {"status":1,"product":{"product_name":"Cereal", "nutriments":{"energy-kcal_100g":400,"fat_100g":9}}}
        """;
        var result = OpenFoodFactsAdapter.parseProductJson(json);
        assertEquals(ServingUnit.GRAMS, result.nutrition().servingUnit());
        assertEquals(400.0, result.nutrition().calories());
    }
}
