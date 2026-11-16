package ca.yorku.nutrilens;

import ca.yorku.nutrilens.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FoodCategoryCompatibilityTests {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test void oldSavedProductWithoutCategoryDefaultsToUnspecified() throws Exception {
        String json = """
            {
              "name":"Legacy cereal",
              "nutrition":{
                "servingAmount":40,
                "calories":160,
                "proteinG":4,
                "carbohydratesG":25,
                "fatG":3,
                "fibreG":3,
                "servingUnit":"GRAMS"
              },
              "rawIngredients":"Oats"
            }
            """;
        Product restored = mapper.readValue(json, Product.class);
        assertEquals(FoodCategory.UNSPECIFIED, restored.foodCategory());
        assertEquals(40.0, restored.nutrition().servingAmount());
    }

    @Test void newCategorySurvivesSerialization() throws Exception {
        Product banana = new Product("Example fruit",
                new NutritionFacts(100, 89.0, 1.1, 22.8, 0.3,
                        2.6, null, 0.1, 1.0, null),
                "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        Product restored = mapper.readValue(mapper.writeValueAsString(banana), Product.class);
        assertEquals(FoodCategory.WHOLE_FRUIT_VEGETABLE, restored.foodCategory());
        assertEquals(banana, restored);
    }
}
