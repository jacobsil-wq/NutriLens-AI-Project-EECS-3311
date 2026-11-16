
package ca.yorku.nutrilens.model;

import java.util.Objects;

/**
 * Represents the quantity and unit used on a
 * product's Nutrition Facts label.
 */
public record ServingBasis(
        double amount,
        ServingUnit unit
) {

    public ServingBasis {

        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException(
                "Serving amount must be positive."
            );
        }

        Objects.requireNonNull(unit, "Serving unit");
    }

    /**
     * Calculate the multiplier for another amount
     * expressed in the SAME unit.
     */
    public double multiplierTo(
            double requestedAmount,
            ServingUnit requestedUnit) {

        if (!Double.isFinite(requestedAmount)
                || requestedAmount <= 0) {
            throw new IllegalArgumentException(
                "Requested serving must be positive."
            );
        }

        if (unit != requestedUnit) {
            throw new IllegalArgumentException(
                "Cannot convert between g and mL "
                + "without product density."
            );
        }

        return requestedAmount / amount;
    }

    public String display() {
        return amount + " " + unit.symbol();
    }
}
