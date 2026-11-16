package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ProductAnalysis;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Exports a user-selected NutriLens report as readable UTF-8 text. */
public final class ReportExportService {

    public Path exportText(String report, Path target) throws IOException {
        Objects.requireNonNull(target, "Target file");
        if (report == null || report.isBlank()) {
            throw new IllegalArgumentException("There is no report to export.");
        }
        Path destination = target.toAbsolutePath().normalize();
        Files.writeString(destination, report, StandardCharsets.UTF_8);
        return destination;
    }

    /** Portable text representation for CLI users without a GUI output pane. */
    public String formatAnalysis(ProductAnalysis analysis) {
        Objects.requireNonNull(analysis, "Analysis");
        NutritionFacts facts = analysis.product().nutrition();
        StringBuilder out = new StringBuilder("NUTRILENS AI — PRODUCT REPORT\n\n")
                .append("Product: ").append(analysis.product().name()).append('\n')
                .append("Serving: ").append(facts.servingAmount()).append(' ')
                .append(facts.servingUnit().symbol()).append('\n')
                .append("Prototype score: ").append(analysis.scoreBreakdown().score())
                .append("/100\n\n")
                .append("NUTRITION PER SERVING\n")
                .append("Calories: ").append(display(facts.calories(), "")).append('\n')
                .append("Protein: ").append(display(facts.proteinG(), "g")).append('\n')
                .append("Carbohydrates: ").append(display(facts.carbohydratesG(), "g")).append('\n')
                .append("Fat: ").append(display(facts.fatG(), "g")).append('\n')
                .append("Fibre: ").append(display(facts.fibreG(), "g")).append('\n')
                .append("Total sugars: ").append(display(facts.totalSugarG(), "g")).append('\n')
                .append("Added sugar: ").append(display(facts.addedSugarG(), "g")).append('\n')
                .append("Sodium: ").append(display(facts.sodiumMg(), "mg")).append("\n\n")
                .append("MICRONUTRIENTS PER LABEL SERVING\n");
        facts.micronutrients().amounts().forEach((key, value) ->
                out.append(key).append(": ").append(display(value, "")).append('\n'));
        out.append("Missing amounts remain unreported; %DV is not inferred.\n\n")
                .append("Ingredients: ").append(analysis.product().rawIngredients()).append("\n\n")
                .append("SCORE BREAKDOWN\n");
        analysis.scoreBreakdown().contributions().forEach((factor, points) ->
                out.append(factor).append(": ")
                        .append(points >= 0 ? "+" : "").append(points).append('\n'));
        return out.append('\n').append(analysis.scoreBreakdown().limitation())
                .append("\nEducational, prototype scoring only; not medical advice.\n")
                .toString();
    }

    private static String display(Double value, String unit) {
        return value == null ? "Unavailable" : value + (unit.isEmpty() ? "" : " " + unit);
    }
}
