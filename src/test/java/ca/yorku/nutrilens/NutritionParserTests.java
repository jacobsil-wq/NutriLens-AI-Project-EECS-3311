package ca.yorku.nutrilens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import ca.yorku.nutrilens.model.ParsedNutritionLabel;
import ca.yorku.nutrilens.service.NutritionParser;

class NutritionParserTests {

    private final NutritionParser parser = new NutritionParser();

    @Test
    void parsesCompleteNutritionLabel() {

        String text = """
                Nutrition Facts
                Serving Size 40 g
                Calories 250
                Total Fat 8 g
                Saturated Fat 2 g
                Carbohydrates 35 g
                Fibre 5 g
                Added Sugars 4 g
                Protein 10 g
                Sodium 120 mg
                Ingredients: Oats, almonds, honey
                """;

        ParsedNutritionLabel result = parser.parse(text);

        assertEquals(40.0, result.servingGrams());
        assertEquals(250.0, result.calories());
        assertEquals(8.0, result.fatG());
        assertEquals(2.0, result.saturatedFatG());
        assertEquals(35.0, result.carbohydratesG());
        assertEquals(5.0, result.fibreG());
        assertEquals(4.0, result.addedSugarG());
        assertEquals(10.0, result.proteinG());
        assertEquals(120.0, result.sodiumMg());

        assertEquals(
                "Oats, almonds, honey",
                result.rawIngredients()
        );
    }

    @Test
    void handlesAlternativeFormatsAndUnits() {

        String text = """
                Serving Size: 50 g
                Calories: 200
                Dietary Fiber 6 g
                Total Sugars 12 g
                Includes 5 g Added Sugars
                Sodium 0.25 g
                """;

        ParsedNutritionLabel result = parser.parse(text);

        assertEquals(50.0, result.servingGrams());
        assertEquals(200.0, result.calories());
        assertEquals(6.0, result.fibreG());
        assertEquals(5.0, result.addedSugarG());

        // Convert 0.25 g sodium to 250 mg.
        assertEquals(250.0, result.sodiumMg());
    }

    @Test
    void preservesMissingNutrients() {

        String text = """
                Serving Size 30 g
                Calories 120
                Protein 4 g
                Total Sugars 10 g
                """;

        ParsedNutritionLabel result = parser.parse(text);

        assertEquals(120.0, result.calories());
        assertEquals(4.0, result.proteinG());

        // Total sugars are NOT the same as added sugars.
        assertNull(result.addedSugarG());

        // Missing nutrients are not invented.
        assertNull(result.fatG());
        assertNull(result.fibreG());
        assertNull(result.sodiumMg());
    }

    @Test
    void rejectsInvalidInput() {

        assertThrows(
                IllegalArgumentException.class,
                () -> parser.parse("")
        );

        ParsedNutritionLabel incomplete
                = parser.parse("Calories 200");

        assertNull(incomplete.servingGrams());

        // A serving size must be confirmed first.
        assertThrows(
                IllegalArgumentException.class,
                () -> incomplete.toProduct("Unknown Food")
        );
    }

    @Test
    void parsesCanadianBilingualLabel() {

        String text = """
        Nutrition Facts
        Per 1 cup (250 mL)
        Calories 110
        Fat / Lipides 0 g
        Saturated / saturés 0g
        Carbohydrate / Glucides 26 g
        Fibre / Fibres 0 g
        Sugars / Sucres 22 g
        Protein / Protéines 2 g
        Sodium 0 mg
        """;

        ParsedNutritionLabel result = parser.parse(text);

        assertEquals(110.0, result.calories());
        assertEquals(0.0, result.fatG());
        assertEquals(0.0, result.saturatedFatG());
        assertEquals(26.0, result.carbohydratesG());
        assertEquals(0.0, result.fibreG());
        assertEquals(2.0, result.proteinG());
        assertEquals(0.0, result.sodiumMg());


        // Total sugar does not establish added sugar.
        assertNull(result.addedSugarG());

        // mL must not be interpreted as grams.
        assertNull(result.servingGrams());


assertEquals(22.0, result.totalSugarG());

// Total sugar does not necessarily equal added sugar.
assertNull(result.addedSugarG());

    }

    @Test
    void recognizesLiquidServingSize() {

        String text = """
        Nutrition Facts
        Per 1 cup (250 mL)
        Calories 110
        Protein / Protéines 2 g
        Carbohydrate / Glucides 26 g
        Sodium 0 mg
        """;

        ParsedNutritionLabel result = parser.parse(text);

        assertEquals(250.0, result.servingMillilitres());
        assertNull(result.servingGrams());

        assertEquals(110.0, result.calories());
        assertEquals(2.0, result.proteinG());
        assertEquals(26.0, result.carbohydratesG());
    }

}
