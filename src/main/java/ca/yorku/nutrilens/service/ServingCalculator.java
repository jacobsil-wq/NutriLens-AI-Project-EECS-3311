package ca.yorku.nutrilens.service;

import java.util.Objects;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;

/**
 * Adjusts nutritional values for a requested serving. Supports grams and
 * millilitres without converting between incompatible units.
 */
public final class ServingCalculator {

    /**
     * Original method for compatibility with existing gram-based GUI, CLI and
     * controller code.
     */
    public NutritionFacts calculateForServing(
            NutritionFacts facts,
            double requestedGrams) {

        return calculateForServing(
                facts,
                requestedGrams,
                ServingUnit.GRAMS
        );
    }

    /**
     * New method supporting both grams and millilitres.
     */
    public NutritionFacts calculateForServing(
            NutritionFacts facts,
            double requestedAmount,
            ServingUnit requestedUnit) {

        Objects.requireNonNull(facts, "Nutrition facts");
        Objects.requireNonNull(requestedUnit, "Serving unit");

        // Ensures both quantities use compatible units.
        double factor = facts.servingBasis().multiplierTo(
                requestedAmount,
                requestedUnit
        );

        return new NutritionFacts(
                new ServingBasis(
                        requestedAmount,
                        requestedUnit
                ),
                scale(facts.calories(), factor),
                scale(facts.proteinG(), factor),
                scale(facts.carbohydratesG(), factor),
                scale(facts.fatG(), factor),
                scale(facts.fibreG(), factor),
                scale(facts.addedSugarG(), factor),
                scale(facts.saturatedFatG(), factor),
                scale(facts.sodiumMg(), factor),
                scale(facts.selectedMicronutrientsDvPercent(), factor),
                scale(facts.totalSugarG(), factor),
                facts.micronutrients().scale(factor)
        );
    }

    /**
     * Missing nutrients remain unavailable.
     */
    private Double scale(Double value, double factor) {
        return value == null ? null : value * factor;
    }
}
