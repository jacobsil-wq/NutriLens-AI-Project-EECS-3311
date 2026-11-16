package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.ProductAnalysis;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Self-contained, accessible, non-executable report suitable for browser print-to-PDF. */
public final class HtmlAnalysisReportService {
    private final ProductDataQualityService quality = new ProductDataQualityService();

    public Path export(ProductAnalysis analysis, Path destination) throws IOException {
        Objects.requireNonNull(destination, "destination");
        if (destination.getParent() != null) Files.createDirectories(destination.toAbsolutePath().getParent());
        Files.writeString(destination, render(analysis), StandardCharsets.UTF_8);
        return destination;
    }

    public String render(ProductAnalysis analysis) {
        Objects.requireNonNull(analysis, "analysis");
        NutritionFacts n = analysis.product().nutrition();
        var review = quality.review(analysis.product());
        StringBuilder html = new StringBuilder(10000);
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
            .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
            .append("<title>NutriLens · ").append(escape(analysis.product().name())).append("</title>")
            .append("<style>")
            .append("*{box-sizing:border-box}body{margin:0;background:#080e1d;color:#e9efff;font:15px system-ui,Arial,sans-serif;line-height:1.5}")
            .append(".wrap{max-width:940px;margin:auto;padding:36px 26px}.hero{background:linear-gradient(120deg,#24285d,#146375);padding:34px;border-radius:24px}")
            .append(".brand{letter-spacing:.24em;font-size:11px;color:#8ff7df;font-weight:800}h1{font-size:38px;margin:12px 0}h2{font-size:22px;margin:0 0 12px}")
            .append(".two{display:grid;grid-template-columns:1fr 1fr;gap:16px}.card{padding:22px;border:1px solid #2f3f60;border-radius:18px;background:#131e35;margin:16px 0}")
            .append(".score{font-size:58px;font-weight:800;color:#7fecdd}.muted{color:#a3b8d4}.pill{padding:5px 11px;border-radius:30px;background:#263557;display:inline-block}")
            .append("table{width:100%;border-collapse:collapse}td,th{text-align:left;padding:9px 8px;border-bottom:1px solid #2b3950}th{color:#9dc0e8}")
            .append(".warning{padding:10px 13px;border-left:3px solid #f5c17a;background:#273046;margin:9px 0;border-radius:7px}")
            .append("footer{font-size:12px;color:#9cacc6;padding-top:12px}@media(max-width:680px){.two{grid-template-columns:1fr}h1{font-size:27px}}")
            .append("@media print{body{background:white;color:#172238}.hero{background:#eaf2fa!important;color:#172238}.card{background:white;color:#172238;border:1px solid #bac7d9}.muted{color:#566575}.score{color:#176f77}.brand{color:#176f77}.warning{background:#f4f0e8}.wrap{padding:12px}.card{break-inside:avoid}}")
            .append("</style></head><body><main class=\"wrap\">");
        html.append("<header class=\"hero\"><div class=\"brand\">NUTRILENS / PRODUCT INTELLIGENCE</div><h1>")
            .append(escape(analysis.product().name())).append("</h1><p>Nutrition facts, transparent scoring, and data quality.</p>")
            .append("<span class=\"pill\">Serving ").append(fmt(n.servingAmount())).append(' ')
            .append(escape(n.servingUnit().symbol())).append("</span> &nbsp; <span class=\"pill\">Context: ")
            .append(escape(analysis.product().foodCategory().displayName())).append("</span></header>");
        html.append("<div class=\"two\"><section class=\"card\"><h2>Prototype score</h2><div class=\"score\">")
            .append(analysis.scoreBreakdown().score()).append("<small style=\"font-size:18px\"> / 100</small></div>")
            .append("<p class=\"muted\">Heuristic only; not a medical, safety, or moral judgment on food. Explicit whole-food context and reported added sugars are considered separately from total sugars.</p></section>")
            .append("<section class=\"card\"><h2>Label quality</h2><div class=\"score\" style=\"font-size:37px\">")
            .append(review.present()).append(" / ").append(review.possible()).append("</div><p>")
            .append(escape(review.status())).append("</p></section></div>");
        html.append("<section class=\"card\"><h2>Nutrition per label serving</h2><table><thead><tr><th>Nutrient</th><th>Amount</th></tr></thead><tbody>");
        entry(html, "Calories", n.calories(), "kcal"); entry(html, "Protein", n.proteinG(), "g");
        entry(html, "Carbohydrate", n.carbohydratesG(), "g"); entry(html, "Fat", n.fatG(), "g");
        entry(html, "Fibre", n.fibreG(), "g"); entry(html, "Total sugars", n.totalSugarG(), "g");
        entry(html, "Added sugars", n.addedSugarG(), "g"); entry(html, "Saturated fat", n.saturatedFatG(), "g");
        entry(html, "Sodium", n.sodiumMg(), "mg");
        html.append("</tbody></table><p class=\"muted\">Blank values in the source are shown as 'Not reported', not as zero.</p></section>");
        html.append("<section class=\"card\"><h2>Micronutrient atlas</h2><p class=\"muted\">Reported amounts per label serving. These are not personalized daily targets; unreported values stay unknown.</p><table><tbody>");
        n.micronutrients().amounts().forEach((label, amount) -> entry(html, label, amount, ""));
        html.append("</tbody></table></section>");
        html.append("<section class=\"card\"><h2>Scoring breakdown</h2><table><tbody>");
        analysis.scoreBreakdown().contributions().forEach((key,value)->
            html.append("<tr><td>").append(escape(key)).append("</td><td>").append(value).append("</td></tr>"));
        html.append("</tbody></table><p class=\"muted\">").append(escape(analysis.scoreBreakdown().limitation())).append("</p></section>");
        html.append("<section class=\"card\"><h2>Ingredients</h2><p>")
            .append(escape(analysis.product().rawIngredients().isBlank() ? "Not supplied" : analysis.product().rawIngredients()))
            .append("</p></section>");
        html.append("<section class=\"card\"><h2>Review checklist</h2>");
        for (var finding : review.findings()) html.append("<div class=\"warning\"><strong>")
            .append(escape(finding.heading())).append("</strong> · ")
            .append(escape(finding.explanation())).append("</div>");
        html.append("</section><footer>Generated by NutriLens AI. Values may originate from manual input, OCR, or an external database. Verify against the original product label. Print this page to PDF using your browser.</footer></main></body></html>");
        return html.toString();
    }

    private static void entry(StringBuilder b, String label, Double val, String unit) {
        b.append("<tr><td>").append(escape(label)).append("</td><td>")
            .append(val == null ? "Not reported" : fmt(val) + " " + escape(unit)).append("</td></tr>");
    }
    private static String fmt(double d) { return Double.toString(d); }
    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
