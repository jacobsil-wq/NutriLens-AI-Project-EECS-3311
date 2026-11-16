
package ca.yorku.nutrilens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;

class ServingBasisTests {

    @Test
    void calculatesLiquidServingMultiplier() {

        ServingBasis serving = new ServingBasis(
            250, ServingUnit.MILLILITRES
        );

        double factor = serving.multiplierTo(
            100, ServingUnit.MILLILITRES
        );

        assertEquals(0.4, factor, 0.001);
        assertEquals(44.0, 110 * factor, 0.001);
    }

    @Test
    void calculatesSolidServingMultiplier() {

        ServingBasis serving = new ServingBasis(
            40, ServingUnit.GRAMS
        );

        double factor = serving.multiplierTo(
            100, ServingUnit.GRAMS
        );

        assertEquals(2.5, factor, 0.001);
    }

    @Test
    void rejectsIncompatibleUnits() {

        ServingBasis serving = new ServingBasis(
            250, ServingUnit.MILLILITRES
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> serving.multiplierTo(
                100, ServingUnit.GRAMS
            )
        );
    }

    @Test
    void rejectsInvalidServingSize() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new ServingBasis(
                -50, ServingUnit.GRAMS
            )
        );
    }
}
