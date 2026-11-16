package ca.yorku.nutrilens.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ca.yorku.nutrilens.model.ParsedNutritionLabel;
import ca.yorku.nutrilens.model.Micronutrients;

/**
 * Parses OCR text from English, single-column food labels. Results must be
 * reviewed before analysis.
 */
public final class NutritionParser {

    private static final String NUM
            = "(\\d+(?:[.,]\\d+)?)";

    private static final Pattern SERVING = Pattern.compile(
            "(?i)^\\s*(?:serving\\s*size|per\\s+serving|per\\s+portion|per)\\b[^\\r\\n]*?"
            + NUM + "\\s*(?:g|grams?)\\b"
    );

    private static final Pattern SERVING_ML = Pattern.compile(
            "(?i)^\\s*(?:serving\\s*size|per|pour)\\b[^\\r\\n]*?"
            + NUM + "\\s*(?:ml|millilit(?:er|re)s?)\\b"
    );

    private static final Pattern INGREDIENTS = Pattern.compile(
            "(?i)^\\s*ingredients?\\s*[:\\-]?\\s*(.*)$"
    );

    private static final Pattern ADDED_INCLUDES = Pattern.compile(
            "(?i)\\bincludes\\s+" + NUM
            + "\\s*g\\s+added\\s+sugars?\\b"
    );

    private static final Pattern SODIUM = Pattern.compile(
            "(?i)^\\s*sodium\\s*[:\\-]?\\s*"
            + NUM + "\\s*(mg|g)\\b"
    );

    public ParsedNutritionLabel parse(String rawText) {

        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException(
                    "OCR text is empty."
            );
        }

        Double serving = null;
        Double servingMl = null;
        Double calories = null;
        Double protein = null;
        Double carbs = null;
        Double fat = null;
        Double fibre = null;
        Double addedSugar = null;
        Double saturated = null;
        Double sodium = null;
        Double totalSugar = null;
        Double vitaminC = null, vitaminD = null, calcium = null, iron = null;
        Double potassium = null, magnesium = null, vitaminB12 = null;

        StringBuilder ingredients = new StringBuilder();
        boolean inIngredients = false;

        // Process one extracted line at a time.
        for (String originalLine : rawText.split("\\R")) {

            String line = originalLine.trim();

            if (line.isEmpty()) {
                continue;
            }

            // Detect ingredient list.
            Matcher ingredientHeading
                    = INGREDIENTS.matcher(line);

            if (ingredientHeading.find()) {
                inIngredients = true;
                appendIngredient(
                        ingredients,
                        ingredientHeading.group(1)
                );
                continue;
            }

            if (inIngredients) {
                if (line.matches(
                        "(?i)^(?:contains|allergen(?:s)?|nutrition facts|distributed by)\\b.*"
                )) {
                    inIngredients = false;
                } else {
                    appendIngredient(ingredients, line);
                    continue;
                }
            }

            // Extract serving size.
            if (serving == null) {
                serving = extract(SERVING, line);
            }

            if (servingMl == null) {
                servingMl = extract(SERVING_ML, line);
            }

            // Extract calories and macronutrients.
            if (calories == null) {
                calories = amount(
                        line, "(?:calories|energy)", "(?:kcal)?"
                );
            }

            if (protein == null) {
                protein = amount(line, "protein", "g");
            }

            if (carbs == null) {
                carbs = amount(
                        line, "(?:total\\s+)?carbohydrates?", "g"
                );
            }

            if (fat == null) {
                fat = amount(
                        line, "(?:total\\s+)?fat", "g"
                );
            }

            if (fibre == null) {
                fibre = amount(
                        line, "(?:(?:dietary|total)\\s+)?fib(?:re|er)", "g"
                );
            }

            if (saturated == null) {
                saturated = amount(
                        line,
                        "(?:saturated(?:\\s+fat)?|saturates)",
                        "g"
                );
            }

            // Added sugar is different from total sugar.
            if (addedSugar == null) {
                addedSugar = amount(
                        line, "added\\s+sugars?", "g"
                );

                if (addedSugar == null) {
                    addedSugar = extract(
                            ADDED_INCLUDES, line
                    );
                }
            }

            if (totalSugar == null) {
                totalSugar = amount(
                        line,
                        "(?:total\\s+)?sugars?",
                        "g"
                );
            }

            // Recognize literal amounts only. A printed %DV alone is NOT
            // silently converted to mg/mcg (jurisdiction can differ).
            if (vitaminC == null) vitaminC = amount(line, "(?:vitamin\\s*c|ascorbic\\s+acid)", "mg");
            if (vitaminD == null) vitaminD = amount(line, "vitamin\\s*d", "(?:mcg|µg|μg|ug)");
            if (calcium == null) calcium = amount(line, "calcium", "mg");
            if (iron == null) iron = amount(line, "iron", "mg");
            if (potassium == null) potassium = amount(line, "potassium", "mg");
            if (magnesium == null) magnesium = amount(line, "magnesium", "mg");
            if (vitaminB12 == null) vitaminB12 = amount(line, "vitamin\\s*b\\s*12", "(?:mcg|µg|μg|ug)");

            // Convert sodium grams to milligrams if needed.
            if (sodium == null) {

                Matcher sodiumMatch = SODIUM.matcher(line);

                if (sodiumMatch.find()) {
                    sodium = parseNumber(
                            sodiumMatch.group(1)
                    );

                    if (sodiumMatch.group(2)
                            .equalsIgnoreCase("g")) {
                        sodium *= 1000;
                    }
                }
            }
        }

        return new ParsedNutritionLabel(
                serving,
                calories,
                protein,
                carbs,
                fat,
                fibre,
                addedSugar,
                saturated,
                sodium,
                ingredients.toString(),
                servingMl,
                totalSugar,
                new Micronutrients(vitaminC, vitaminD, calcium, iron,
                        potassium, magnesium, vitaminB12)
        );

    }

    private static Double amount(
            String line,
            String label,
            String unit) {

        // Supports English and bilingual labels such as:
        // "Protein 2 g"
        // "Protein / Protéines 2 g"
        // "Fat / Lipides 0 g"
        Pattern pattern = Pattern.compile(
                "^\\s*(?:" + label + ")"
                + "\\s*(?:/\\s*[\\p{L}]+(?:\\s+[\\p{L}]+)*)?"
                + "\\s*[:\\-]?\\s*"
                + NUM + "\\s*" + unit + "\\b",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
        );

        return extract(pattern, line);
    }

    private static Double extract(
            Pattern pattern, String text) {

        Matcher matcher = pattern.matcher(text);

        return matcher.find()
                ? parseNumber(matcher.group(1))
                : null;
    }

    private static Double parseNumber(String number) {
        return Double.valueOf(
                number.replace(',', '.')
        );
    }

    private static void appendIngredient(
            StringBuilder result, String text) {

        if (text == null || text.isBlank()) {
            return;
        }

        if (!result.isEmpty()) {
            result.append(' ');
        }

        result.append(text.trim());
    }
}
