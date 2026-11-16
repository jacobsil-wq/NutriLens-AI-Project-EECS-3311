package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.IngredientRiskReport;
import ca.yorku.nutrilens.model.RiskFinding;
import ca.yorku.nutrilens.model.RiskReference;

import java.util.List;
import java.util.Locale;

/**
 * F06 (first slice): structured evidence appraisal from manually reviewed,
 * primary sources. No speculative risk label is assigned when evidence is absent.
 * This is intentionally separate from PubMed's unreviewed search results and the LLM.
 */
public final class IngredientRiskAssessmentService {

    public IngredientRiskReport assess(String ingredient) {
        if (ingredient == null || ingredient.isBlank()) {
            throw new IllegalArgumentException("Ingredient name cannot be empty.");
        }
        String name = ingredient.strip();
        if (name.length() > 120 || name.contains("\n") || name.contains("\r")) {
            throw new IllegalArgumentException("Enter a valid ingredient name.");
        }

        String normalized = name.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (normalized.equals("citric acid") || normalized.equals("e330")
                || normalized.equals("e 330") || normalized.equals("citric acid (e330)")) {
            return citricAcid();
        }

        if (normalized.equals("ascorbic acid") || normalized.equals("vitamin c")
                || normalized.equals("e300") || normalized.equals("e 300")) {
            return ascorbicAcid();
        }
        if (normalized.equals("sodium benzoate") || normalized.equals("e211")
                || normalized.equals("e 211")) {
            return sodiumBenzoate();
        }

        // Returning an unknown status is safer than grading an ingredient on
        // unrelated PubMed titles or making unsupported generic health claims.
        return new IngredientRiskReport(
                name, false, "UNASSESSED — no verified risk rating available",
                "No reviewed risk profile has been added for this ingredient. "
                        + "This is not evidence that the ingredient is safe or harmful.",
                List.of(new RiskFinding(
                        "Evidence availability", "Unknown", "Not reviewed",
                        "A scientific assessment requires source relevance, actual exposure, "
                                + "the finished product, and study quality—not just article titles.",
                        List.of())),
                List.of(),
                "No dose or product-specific exposure was assessed. Use Find Research to "
                        + "explore literature, but do not treat search results as a safety verdict.");
    }

    /** Reviewed using FDA and WHO/FAO regulatory evaluations, checked Nov 2026. */
    private static IngredientRiskReport ascorbicAcid() {
        return new IngredientRiskReport(
            "Ascorbic acid (vitamin C, E300)", true,
            "LOW CONCERN at customary food-additive use; product formulation matters",
            "Ascorbic acid is vitamin C and can be added as an antioxidant. FDA and WHO/FAO "
                + "evaluations support use under customary food manufacturing conditions. "
                + "Certain drink formulations warrant separate consideration.",
            List.of(
                new RiskFinding("Customary additive use", "Low concern under good manufacturing practice",
                    "High: FDA regulations and WHO/FAO JECFA evaluation",
                    "The FDA lists ascorbic acid as generally recognized as safe when used "
                        + "according to good manufacturing practice. JECFA gives the additive "
                        + "an ADI of 'not specified'; that is not permission for unlimited intake.",
                    List.of(1, 2)),
                new RiskFinding("Specific beverage formulations", "Context-dependent, not assumed for this product",
                    "FDA investigation of particular soft-drink formulations",
                    "In some beverages containing benzoate preservatives together with ascorbic acid, "
                        + "heat and light can promote trace benzene formation. A label alone "
                        + "does not show whether this occurred or at what concentration.",
                    List.of(3)),
                new RiskFinding("This product's actual exposure", "Unknown from an ingredient list",
                    "No measured concentration or exposure data",
                    "Cannot determine additive concentration, package storage, or individual "
                        + "consumption from the name alone.", List.of())
            ),
            List.of(
                new RiskReference("FDA / 21 CFR", "Ascorbic acid — 21 CFR 182.3013",
                    "https://www.ecfr.gov/current/title-21/section-182.3013"),
                new RiskReference("WHO/FAO JECFA", "Ascorbic acid (INS 300) — food additive evaluation",
                    "https://apps.who.int/food-additives-contaminants-jecfa-database/Home/Chemical/59"),
                new RiskReference("U.S. FDA", "Benzene occurrence in soft drinks — Q&A",
                    "https://www.fda.gov/food/environmental-contaminants-food/questions-and-answers-occurrence-benzene-soft-drinks-and-other-beverages")
            ),
            "Educational additive assessment only. The evidence concerns conditions of use, "
                + "not a measured safety rating for this particular product. Sources are curated, not live-checked."
        );
    }

    /** Regulatory conditions and 2021 JECFA group ADI; not an exposure calculation. */
    private static IngredientRiskReport sodiumBenzoate() {
        return new IngredientRiskReport(
            "Sodium benzoate (E211)", true,
            "REGULATED PRESERVATIVE; cannot grade this product without concentration and context",
            "Sodium benzoate is a food preservative. Regulatory authorities specify conditions "
                + "of use, and WHO/FAO JECFA has evaluated group intake of benzoic acid and benzoates.",
            List.of(
                new RiskFinding("Permitted food uses", "Regulated for specified use conditions",
                    "High: FDA regulation",
                    "21 CFR 184.1733 describes antimicrobial and flavour-related uses of sodium "
                        + "benzoate and limits use to good manufacturing practice. Its described "
                        + "current usage results in a maximum level of 0.1% in food.", List.of(1)),
                new RiskFinding("Dietary exposure threshold", "Cannot assess from the ingredient listing",
                    "WHO/FAO JECFA 2021 evaluation",
                    "JECFA revised the group acceptable daily intake to 0–20 mg per kg body "
                        + "weight, expressed as benzoic acid equivalents. This group limit is NOT "
                        + "the measured amount of sodium benzoate in this product.", List.of(2)),
                new RiskFinding("Certain acidic drinks", "Formulation- and storage-dependent",
                    "FDA beverage survey and investigation",
                    "Some beverages containing benzoate salts and ascorbic acid can form trace "
                        + "benzene under heat/light conditions. The FDA's surveyed beverage levels "
                        + "did not represent a consumer safety concern overall; a label cannot "
                        + "establish this product's benzene concentration.", List.of(3))
            ),
            List.of(
                new RiskReference("FDA / 21 CFR", "Sodium benzoate — 21 CFR 184.1733",
                    "https://www.ecfr.gov/current/title-21/section-184.1733"),
                new RiskReference("WHO/FAO JECFA", "Sodium benzoate (INS 211) — evaluation (2021)",
                    "https://apps.who.int/food-additives-contaminants-jecfa-database/Home/Chemical/1098"),
                new RiskReference("U.S. FDA", "Benzene occurrence in soft drinks — Q&A",
                    "https://www.fda.gov/food/environmental-contaminants-food/questions-and-answers-occurrence-benzene-soft-drinks-and-other-beverages")
            ),
            "This is a curated summary of additive evaluations, not a dose estimate or a "
                + "universal safety score. Concentration, product type and use are not measured here."
        );
    }

    private static IngredientRiskReport citricAcid() {
        return new IngredientRiskReport(
                "Citric acid (E330)", true,
                "LOW CONCERN at customary food-additive use levels; context matters",
                "Citric acid helps adjust acidity and flavour. Regulatory evaluations "
                        + "support its customary food use, while frequent contact with "
                        + "highly acidic beverages can be relevant to dental enamel erosion.",
                List.of(
                        new RiskFinding(
                                "General food-additive safety",
                                "Low concern at typical food-use levels",
                                "High: FDA regulation and WHO/FAO expert evaluation",
                                "U.S. rules recognize citric acid for use under good "
                                        + "manufacturing practice. JECFA's acceptable daily "
                                        + "intake is reported as 'not limited'; this is NOT "
                                        + "a statement that any dose or use is risk-free.",
                                List.of(1, 2)),
                        new RiskFinding(
                                "Dental enamel erosion",
                                "Context-dependent: increased concern with frequent acidic drink exposure",
                                "Relevant clinical evidence and ADA scientific guidance",
                                "Frequently drinking acidic beverages can contribute to "
                                        + "enamel erosion. A label listing citric acid does "
                                        + "not by itself establish a product's pH or erosive "
                                        + "potential; acidity and frequency of exposure matter.",
                                List.of(3, 4)),
                        new RiskFinding(
                                "Risk from this particular product or individual use",
                                "Cannot determine from ingredient name alone",
                                "Insufficient product-specific information",
                                "The ingredient list does not provide citric-acid concentration, "
                                        + "finished-product pH, consumption frequency, or "
                                        + "individual medical and dental circumstances.",
                                List.of())
                ),
                List.of(
                        new RiskReference(
                                "U.S. FDA / 21 CFR", "Citric acid — 21 CFR 184.1033",
                                "https://www.ecfr.gov/current/title-21/section-184.1033"),
                        new RiskReference(
                                "WHO/FAO JECFA", "Citric acid (INS 330) — expert evaluation",
                                "https://apps.who.int/food-additives-contaminants-jecfa-database/Home/Chemical/3594"),
                        new RiskReference(
                                "American Dental Association", "Dental erosion — evidence and risk factors",
                                "https://www.ada.org/resources/ada-library/oral-health-topics/dental-erosion"),
                        new RiskReference(
                                "PubMed (2022)", "Effect of pH and titratable acidity on enamel and dentine erosion",
                                "https://pubmed.ncbi.nlm.nih.gov/35588021/")
                ),
                "Educational assessment of typical food use, not a diagnosis or a "
                        + "measured risk for this product. A regulatory finding is about "
                        + "conditions of use, not a guarantee of zero risk. Sources are "
                        + "manually curated; they are not live-checked when this report runs.");
    }
}
