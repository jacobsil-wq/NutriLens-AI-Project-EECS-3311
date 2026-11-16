package ca.yorku.nutrilens.scoring;

import ca.yorku.nutrilens.model.*;
import ca.yorku.nutrilens.service.NutritionAnalyzer;
import ca.yorku.nutrilens.service.ServingCalculator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Transparent, educational version-2 prototype. Not Nutri-Score or a validated
 * measure of health, food safety, or a person's dietary needs.
 *
 * A fixed 100 g / 100 mL basis makes the result serving-size-independent.
 * Whole foods can have natural sugars; only REPORTED added sugar is penalized.
 * Context points require explicit user category selection. Ingredient count and
 * calories do not trigger automatic penalties.
 */
public final class StandardScoringStrategy implements ScoringStrategy {
    private static final int BASE = 62;

    @Override
    public ScoreBreakdown score(Product product, List<Ingredient> ingredients) {
        NutritionFacts n = new NutritionAnalyzer(new ServingCalculator())
                .normalizePer100(product.nutrition());
        Map<String, Integer> parts = new LinkedHashMap<>();
        parts.put("Starting point", BASE);
        parts.put("Declared food context", product.foodCategory().contextPoints());
        parts.put("Fibre contribution", points(n.fibreG(), 3.5, 12));
        parts.put("Protein contribution", points(n.proteinG(), 0.9, 8));
        // Prefer named, measured micronutrients; never stack them with the
        // legacy aggregate %DV field, whose meaning was never well-defined.
        boolean namedMicros = n.micronutrients().reportedCount() > 0;
        parts.put("Reported micronutrients contribution", namedMicros
                ? n.micronutrients().cappedReferenceBonus()
                : points(n.selectedMicronutrientsDvPercent(), 0.09, 8));
        parts.put("Reported added sugars deduction", -points(n.addedSugarG(), 1.5, 20));
        parts.put("Sodium deduction", -points(n.sodiumMg(), 0.018, 12));
        parts.put("Saturated fat deduction", -points(n.saturatedFatG(), 1.7, 9));

        int total = parts.values().stream().mapToInt(Integer::intValue).sum();
        int bounded = Math.max(1, Math.min(100, total));
        long measuredFactors = java.util.stream.Stream.of(n.fibreG(), n.proteinG(),
                n.addedSugarG(), n.sodiumMg(), n.saturatedFatG())
                .filter(java.util.Objects::nonNull).count();
        if (measuredFactors < 3) {
            // Prevent a very sparse label from showing an implausibly precise high value.
            bounded = Math.min(bounded, 65);
        }
        boolean incomplete = n.fibreG() == null || n.proteinG() == null
                || n.addedSugarG() == null || n.sodiumMg() == null
                || n.saturatedFatG() == null
                || (namedMicros ? n.micronutrients().reportedCount() < 7
                                  : n.selectedMicronutrientsDvPercent() == null);
        String limitation = "Prototype v3, not a validated dietary rating. Scores use a per-100 "
                + n.servingUnit().symbol() + " basis. Category: "
                + product.foodCategory().displayName() + " (selected by the user; never inferred). "
                + "Naturally occurring total sugars are not treated as added sugars. "
                + "Neither calories nor ingredient-list length automatically lower the score. "
                + "Specific reported micronutrients use a small capped contribution using Canadian label reference values, "
                + "not personalized dietary requirements. Legacy aggregate %DV is used only when no named amounts are available. "
                + "Scoring is approximate and may not compare fairly across different food categories. "
                + (incomplete ? "PROVISIONAL: some reported fields are missing and omitted, not assumed zero. " : "")
                + (measuredFactors < 3 ? "Low evidence coverage: score capped at 65 until at least three core factors are reported. " : "")
                + "A single score cannot determine a food's suitability, nutritional completeness, or safety.";
        return new ScoreBreakdown(bounded, parts, incomplete, limitation);
    }

    private static int points(Double value, double multiplier, int max) {
        if (value == null) return 0;
        if (!Double.isFinite(value) || value < 0) throw new IllegalArgumentException("Invalid nutrient value");
        return Math.min(max, (int) Math.round(value * multiplier));
    }
}
