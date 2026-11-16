package ca.yorku.nutrilens.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Per-label-serving micronutrient quantities, as printed on the label.
 * Each nullable field means NOT REPORTED, never zero. Do not infer amounts
 * from %DV without an applicable label jurisdiction and reference value.
 */
public record Micronutrients(
        Double vitaminCMg,
        Double vitaminDMcg,
        Double calciumMg,
        Double ironMg,
        Double potassiumMg,
        Double magnesiumMg,
        Double vitaminB12Mcg) {

    public static Micronutrients empty() {
        return new Micronutrients(null, null, null, null, null, null, null);
    }

    public int reportedCount() {
        int n = 0;
        for (Double value : amounts().values()) if (value != null) n++;
        return n;
    }

    /** Labels include the unit; insertion order is stable for reports and GUI. */
    public Map<String, Double> amounts() {
        Map<String, Double> values = new LinkedHashMap<>();
        values.put("Vitamin C (mg)", vitaminCMg);
        values.put("Vitamin D (mcg)", vitaminDMcg);
        values.put("Calcium (mg)", calciumMg);
        values.put("Iron (mg)", ironMg);
        values.put("Potassium (mg)", potassiumMg);
        values.put("Magnesium (mg)", magnesiumMg);
        values.put("Vitamin B12 (mcg)", vitaminB12Mcg);
        return values;
    }

    public Micronutrients scale(double factor) {
        validate();
        if (!Double.isFinite(factor) || factor <= 0)
            throw new IllegalArgumentException("Serving multiplier must be positive and finite.");
        return new Micronutrients(
                scale(vitaminCMg, factor), scale(vitaminDMcg, factor),
                scale(calciumMg, factor), scale(ironMg, factor),
                scale(potassiumMg, factor), scale(magnesiumMg, factor),
                scale(vitaminB12Mcg, factor));
    }

    private static Double scale(Double value, double factor) {
        return value == null ? null : value * factor;
    }

    public void validate() {
        for (var entry : amounts().entrySet()) {
            Double value = entry.getValue();
            if (value != null && (!Double.isFinite(value) || value < 0))
                throw new IllegalArgumentException(entry.getKey() + " must be nonnegative and finite.");
        }
    }

    /**
     * Approximate normalized prototype bonus, never a recommended intake.
     * Canadian label reference DVs (general population column), with each
     * reported micronutrient contributing at most 2 points and 8 overall.
     * Ref: https://www.canada.ca/en/health-canada/services/technical-documents-labelling-requirements/table-daily-values/nutrition-labelling.html
     */
    public int cappedReferenceBonus() {
        validate();
        double sum = fraction(vitaminCMg, 90.0) + fraction(vitaminDMcg, 20.0)
                + fraction(calciumMg, 1300.0) + fraction(ironMg, 18.0)
                + fraction(potassiumMg, 3400.0) + fraction(magnesiumMg, 420.0)
                + fraction(vitaminB12Mcg, 2.4);
        return Math.min(8, (int) Math.round(2.0 * sum));
    }

    /** A reference percentage is not a personalized requirement or health advice. */
    private static double fraction(Double value, double reference) {
        return value == null ? 0.0 : Math.min(1.0, value / (reference * 0.20));
    }
}
