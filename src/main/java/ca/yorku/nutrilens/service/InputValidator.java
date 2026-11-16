package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Product;

public final class InputValidator {

    public void validate(Product product) {
        if (product.name() == null || product.name().isBlank()) {
            throw new IllegalArgumentException("Product name is required.");
        }
        NutritionFacts facts = product.nutrition();

        if (!Double.isFinite(facts.servingAmount())
                || facts.servingAmount() <= 0) {
            throw new IllegalArgumentException(
                    "Serving amount must be positive."
            );
        }

        if (facts.servingUnit() == null) {
            throw new IllegalArgumentException(
                    "Serving unit must be specified."
            );
        }

        requireNonnegative("calories", facts.calories());
        requireNonnegative("protein", facts.proteinG());
        requireNonnegative("carbohydrates", facts.carbohydratesG());
        requireNonnegative("fat", facts.fatG());
        requireNonnegative("fibre", facts.fibreG());
        requireNonnegative("added sugar", facts.addedSugarG());
        requireNonnegative("total sugar", facts.totalSugarG());
        if (facts.totalSugarG() != null && facts.addedSugarG() != null
                && facts.addedSugarG() > facts.totalSugarG() + 1e-9) {
            throw new IllegalArgumentException("Added sugar cannot exceed total sugar.");
        }
        if (facts.totalSugarG() != null && facts.carbohydratesG() != null
                && facts.totalSugarG() > facts.carbohydratesG() + 1e-9) {
            throw new IllegalArgumentException("Total sugar cannot exceed total carbohydrates.");
        }
        requireNonnegative("saturated fat", facts.saturatedFatG());
        requireNonnegative("sodium", facts.sodiumMg());
        requireNonnegative("selected micronutrient DV", facts.selectedMicronutrientsDvPercent());
        facts.micronutrients().validate();
    }

    private void requireNonnegative(String label, Double value) {
        if (value != null && (!Double.isFinite(value) || value < 0)) {
            throw new IllegalArgumentException(label + " must be nonnegative and finite.");
        }
    }
}
