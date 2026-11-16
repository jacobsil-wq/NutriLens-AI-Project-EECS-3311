package ca.yorku.nutrilens.model;

import java.util.List;
import java.util.Objects;

/**
 * A scoped, source-linked assessment. Not a medical diagnosis or a universal risk score.
 * assessed=false means no vetted profile exists; do not infer safety from this.
 */
public record IngredientRiskReport(
        String ingredient,
        boolean assessed,
        String overallAssessment,
        String summary,
        List<RiskFinding> findings,
        List<RiskReference> references,
        String limitations) {

    public IngredientRiskReport {
        Objects.requireNonNull(ingredient);
        Objects.requireNonNull(overallAssessment);
        Objects.requireNonNull(summary);
        findings = List.copyOf(Objects.requireNonNull(findings));
        references = List.copyOf(Objects.requireNonNull(references));
        Objects.requireNonNull(limitations);
    }

    /** One consistent presentation for both the CLI and the JavaFX output panel. */
    public String toPlainText() {
        StringBuilder text = new StringBuilder("--- INGREDIENT RISK ASSESSMENT ---\n")
                .append("Ingredient: ").append(ingredient).append('\n')
                .append("Status: ").append(assessed ? "Reviewed source profile" : "Not assessed")
                .append('\n')
                .append("Overall: ").append(overallAssessment).append("\n\n")
                .append(summary).append("\n");

        for (RiskFinding finding : findings) {
            text.append("\n").append(finding.topic()).append("\n")
                    .append("  Concern: ").append(finding.level()).append('\n')
                    .append("  Evidence: ").append(finding.evidenceStrength()).append('\n')
                    .append("  Detail: ").append(finding.explanation()).append('\n');
            if (!finding.sourceNumbers().isEmpty()) {
                text.append("  Sources: ").append(finding.sourceNumbers()).append('\n');
            }
        }

        if (!references.isEmpty()) {
            text.append("\nVERIFIABLE SOURCES\n");
            for (int i = 0; i < references.size(); i++) {
                RiskReference reference = references.get(i);
                text.append(i + 1).append(". ").append(reference.organization())
                        .append(" — ").append(reference.title()).append('\n')
                        .append("   ").append(reference.url()).append('\n');
            }
        }
        return text.append("\nLIMITATIONS\n")
                .append(limitations).append('\n').toString();
    }
}
