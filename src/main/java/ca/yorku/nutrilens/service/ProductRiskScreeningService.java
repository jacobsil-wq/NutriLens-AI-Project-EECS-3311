package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.Ingredient;
import ca.yorku.nutrilens.model.IngredientRiskReport;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.model.ProductRiskScreening;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** Evidence coverage across a product's ingredient list. No aggregate risk score. */
public final class ProductRiskScreeningService {
    private final IngredientRiskAssessmentService riskService;

    public ProductRiskScreeningService(IngredientRiskAssessmentService riskService) {
        this.riskService = Objects.requireNonNull(riskService);
    }

    public ProductRiskScreening screen(ProductAnalysis analysis) {
        Objects.requireNonNull(analysis, "analysis");
        List<IngredientRiskReport> results = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int reviewed = 0;
        for (Ingredient ingredient : analysis.ingredients()) {
            String name = ingredient.name().strip();
            if (name.isEmpty() || !seen.add(name.toLowerCase(Locale.ROOT))) continue;
            IngredientRiskReport report = riskService.assess(name);
            results.add(report);
            if (report.assessed()) reviewed++;
        }
        return new ProductRiskScreening(analysis.product().name(), results,
                reviewed, results.size() - reviewed);
    }
}
