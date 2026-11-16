package ca.yorku.nutrilens.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.Objects;

/** Nutrients per label serving; null means unreported, never zero. */
public record NutritionFacts(
        @JsonAlias("servingGrams") double servingAmount,
        Double calories,
        Double proteinG,
        Double carbohydratesG,
        Double fatG,
        Double fibreG,
        Double addedSugarG,
        Double saturatedFatG,
        Double sodiumMg,
        Double selectedMicronutrientsDvPercent,
        ServingUnit servingUnit,
        Double totalSugarG,
        Micronutrients micronutrients
) {
    public NutritionFacts {
        if (servingUnit == null) servingUnit = ServingUnit.GRAMS;
        if (micronutrients == null) micronutrients = Micronutrients.empty();
    }

    /** Pre-upgrade, gram-based constructor for older CLI/tests. */
    public NutritionFacts(double grams, Double calories, Double protein,
            Double carbs, Double fat, Double fibre, Double addedSugar,
            Double saturated, Double sodium, Double microDv) {
        this(grams, calories, protein, carbs, fat, fibre, addedSugar,
                saturated, sodium, microDv, ServingUnit.GRAMS, null, Micronutrients.empty());
    }

    /** Pre-upgrade constructor preserving the explicit unit. */
    public NutritionFacts(double amount, Double calories, Double protein,
            Double carbs, Double fat, Double fibre, Double addedSugar,
            Double saturated, Double sodium, Double microDv, ServingUnit unit) {
        this(amount, calories, protein, carbs, fat, fibre, addedSugar,
                saturated, sodium, microDv, unit, null, Micronutrients.empty());
    }

    /** Pre-upgrade constructor with ServingBasis. */
    public NutritionFacts(ServingBasis basis, Double calories, Double protein,
            Double carbs, Double fat, Double fibre, Double addedSugar,
            Double saturated, Double sodium, Double microDv) {
        this(basis, calories, protein, carbs, fat, fibre, addedSugar,
                saturated, sodium, microDv, null);
    }

    /** New constructor: both added sugar and total sugar are separate values. */
    public NutritionFacts(ServingBasis basis, Double calories, Double protein,
            Double carbs, Double fat, Double fibre, Double addedSugar,
            Double saturated, Double sodium, Double microDv, Double totalSugar) {
        this(Objects.requireNonNull(basis, "serving basis").amount(), calories,
                protein, carbs, fat, fibre, addedSugar, saturated, sodium,
                microDv, basis.unit(), totalSugar, Micronutrients.empty());
    }

    /** Preserve the old canonical 12-field constructor used in existing code/tests. */
    public NutritionFacts(double amount, Double calories, Double protein,
            Double carbs, Double fat, Double fibre, Double addedSugar,
            Double saturated, Double sodium, Double microDv,
            ServingUnit unit, Double totalSugar) {
        this(amount, calories, protein, carbs, fat, fibre, addedSugar,
                saturated, sodium, microDv, unit, totalSugar, Micronutrients.empty());
    }

    /** New typed micronutrient constructor used by GUI, CLI and imports. */
    public NutritionFacts(ServingBasis basis, Double calories, Double protein,
            Double carbs, Double fat, Double fibre, Double addedSugar,
            Double saturated, Double sodium, Double microDv, Double totalSugar,
            Micronutrients micronutrients) {
        this(Objects.requireNonNull(basis, "serving basis").amount(), calories,
                protein, carbs, fat, fibre, addedSugar, saturated, sodium,
                microDv, basis.unit(), totalSugar, micronutrients);
    }

    @JsonIgnore
    public ServingBasis servingBasis() {
        return new ServingBasis(servingAmount, servingUnit);
    }

    /** Legacy accessor; never interpret liquid volume as grams. */
    @JsonIgnore
    public double servingGrams() {
        if (servingUnit != ServingUnit.GRAMS)
            throw new IllegalStateException("This serving uses millilitres, not grams.");
        return servingAmount;
    }
}
