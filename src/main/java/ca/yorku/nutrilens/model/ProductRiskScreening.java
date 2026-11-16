package ca.yorku.nutrilens.model;

import java.util.List;

/** Review coverage report for the ingredients present in one analyzed product. */
public record ProductRiskScreening(
        String productName, List<IngredientRiskReport> ingredientReports,
        int reviewed, int unassessed) {
    public ProductRiskScreening { ingredientReports = List.copyOf(ingredientReports); }

    public String toPlainText() {
        StringBuilder out = new StringBuilder("--- PRODUCT INGREDIENT EVIDENCE SCREEN ---\n")
            .append("Product: ").append(productName).append('\n')
            .append("Reviewed ingredient profiles: ").append(reviewed).append('\n')
            .append("Unassessed ingredient profiles: ").append(unassessed).append("\n\n");
        for (IngredientRiskReport report : ingredientReports) {
            out.append(report.ingredient()).append(": ")
                .append(report.overallAssessment()).append('\n');
            if (report.assessed()) {
                out.append("  ").append(report.summary()).append('\n');
                for (RiskReference source : report.references())
                    out.append("  Source: ").append(source.url()).append('\n');
            }
        }
        boolean hasAscorbic = ingredientReports.stream()
            .anyMatch(report -> report.assessed() &&
                report.ingredient().startsWith("Ascorbic acid"));
        boolean hasBenzoate = ingredientReports.stream()
            .anyMatch(report -> report.assessed() &&
                report.ingredient().startsWith("Sodium benzoate"));
        if (hasAscorbic && hasBenzoate) {
            out.append("\nFORMULATION NOTE — sodium benzoate and ascorbic acid are both listed.\n")
                .append("FDA reports that some beverages containing benzoates and vitamin C "
                    + "can form trace benzene under heat/light conditions. Listing both "
                    + "ingredients does NOT establish that this product contains benzene, "
                    + "or at what level. Source: "
                    + "https://www.fda.gov/food/environmental-contaminants-food/"
                    + "questions-and-answers-occurrence-benzene-soft-drinks-and-other-beverages\n");
        }
        return out.append("\nCoverage is NOT an overall product safety rating. "
                + "Unreviewed ingredients are unknown, not unsafe or safe. "
                + "Ingredient amounts, formulation, and individual context were not assessed.\n")
                .toString();
    }
}
