package ca.yorku.nutrilens.service;

import java.util.Objects;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ServingUnit;

public final class NutritionAnalyzer {

    private final ServingCalculator calculator;

    public NutritionAnalyzer(ServingCalculator calculator) {
        this.calculator = Objects.requireNonNull(calculator);
    }

    /**
     * Normalizes nutrition per 100 units: - 100 g for solid foods - 100 mL for
     * liquid foods
     */
    public NutritionFacts normalizePer100(
            NutritionFacts original) {

        Objects.requireNonNull(original);

        return calculator.calculateForServing(
                original,
                100.0,
                original.servingUnit()
        );
    }

    /**
     * Retained for compatibility with existing gram-based code.
     */
    public NutritionFacts normalizePer100g(
            NutritionFacts original) {

        if (original.servingUnit() != ServingUnit.GRAMS) {
            throw new IllegalArgumentException(
                    "normalizePer100g requires a gram-based serving."
            );
        }

        return normalizePer100(original);
    }
}
