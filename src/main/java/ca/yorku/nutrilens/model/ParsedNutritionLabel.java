package ca.yorku.nutrilens.model;

/**
 * Nutrition information extracted from OCR. Null means the value was not
 * recognized.
 */
 public record ParsedNutritionLabel(
    Double servingGrams,
    Double calories,
    Double proteinG,
    Double carbohydratesG,
    Double fatG,
    Double fibreG,
    Double addedSugarG,
    Double saturatedFatG,
    Double sodiumMg,
    String rawIngredients,
    Double servingMillilitres,
    Double totalSugarG,
    Micronutrients micronutrients
) {
    public ParsedNutritionLabel {
        if (micronutrients == null) micronutrients = Micronutrients.empty();
    }

    /** Retain the earlier OCR constructor used by existing tests and adapters. */
    public ParsedNutritionLabel(Double servingGrams, Double calories, Double proteinG,
            Double carbohydratesG, Double fatG, Double fibreG, Double addedSugarG,
            Double saturatedFatG, Double sodiumMg, String rawIngredients,
            Double servingMillilitres, Double totalSugarG) {
        this(servingGrams, calories, proteinG, carbohydratesG, fatG, fibreG,
                addedSugarG, saturatedFatG, sodiumMg, rawIngredients,
                servingMillilitres, totalSugarG, Micronutrients.empty());
    }


    public Product toProduct(String productName) {

        ServingBasis basis;
        if (servingGrams != null && servingGrams > 0) {
            basis = new ServingBasis(servingGrams, ServingUnit.GRAMS);
        } else if (servingMillilitres != null && servingMillilitres > 0) {
            basis = new ServingBasis(servingMillilitres, ServingUnit.MILLILITRES);
        } else {
            throw new IllegalArgumentException(
                    "Confirm a positive serving size in grams or millilitres before analyzing."
            );
        }

        return new Product(
                productName,
                new NutritionFacts(
                        basis,
                        calories,
                        proteinG,
                        carbohydratesG,
                        fatG,
                        fibreG,
                        addedSugarG,
                        saturatedFatG,
                        sodiumMg,
                        null,
                        totalSugarG,
                        micronutrients
                ),
                rawIngredients
        );
    }
}
