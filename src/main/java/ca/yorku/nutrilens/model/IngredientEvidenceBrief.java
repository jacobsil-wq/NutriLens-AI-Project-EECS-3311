package ca.yorku.nutrilens.model;

import java.util.List;
import java.util.Objects;

/**
 * Combined report, with a strict separation between reviewed reference
 * findings, unreviewed literature-search leads, and optional AI prose.
 */
public record IngredientEvidenceBrief(
        IngredientRiskReport reviewedRisk,
        List<ResearchCitation> pubMedLeads,
        String pubMedStatus,
        String aiSummary,
        String aiStatus) {

    public IngredientEvidenceBrief {
        Objects.requireNonNull(reviewedRisk, "Reviewed risk report");
        pubMedLeads = List.copyOf(Objects.requireNonNull(pubMedLeads));
        Objects.requireNonNull(pubMedStatus);
        Objects.requireNonNull(aiStatus);
    }

    public String toPlainText() {
        StringBuilder out = new StringBuilder("=== INTEGRATED INGREDIENT EVIDENCE BRIEF ===\n")
                .append("Sections are different kinds of information; do not treat them as equivalent.\n\n")
                .append("1. REVIEWED RISK PROFILE (curated references)\n")
                .append(reviewedRisk.toPlainText())
                .append("\n2. LIVE PUBMED SEARCH LEADS (NOT independently appraised)\n")
                .append("Search status: ").append(pubMedStatus).append('\n');
        if (pubMedLeads.isEmpty()) {
            out.append("No article listings available. This is not evidence of safety or harm.\n");
        } else {
            for (int i = 0; i < pubMedLeads.size(); i++) {
                ResearchCitation article = pubMedLeads.get(i);
                out.append(i + 1).append(". ").append(article.title()).append('\n')
                        .append("   ").append(article.journal()).append(" (")
                        .append(article.publicationDate()).append(")\n")
                        .append("   PMID: ").append(article.pmid()).append(" — ")
                        .append(article.url()).append('\n');
            }
            out.append("Article titles are discovery leads only. They do NOT prove a safety claim.\n");
        }
        out.append("\n3. OPTIONAL AI SYNTHESIS\n")
                .append("AI status: ").append(aiStatus).append('\n');
        if (aiSummary != null && !aiSummary.isBlank()) {
            out.append(aiSummary).append('\n');
        }
        return out.append("\nNot medical advice. Product dose, formulation, and individual exposure ")
                .append("must be considered separately.\n").toString();
    }
}
