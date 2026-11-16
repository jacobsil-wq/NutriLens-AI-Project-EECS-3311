package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Micronutrients;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

/** Open Food Facts lookup with explicit per-100-g / per-100-mL normalization. */
public final class OpenFoodFactsAdapter implements ProductLookupTool {
    private final HttpClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public OpenFoodFactsAdapter() {
        client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();
    }

    @Override
    public Product lookup(String barcode) throws IOException, InterruptedException {
        if (barcode == null || !barcode.matches("\\d{8,14}"))
            throw new IllegalArgumentException("Invalid retail barcode.");
        String url = "https://world.openfoodfacts.org/api/v2/product/" + barcode + ".json";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "NutriLensAI/0.2 (academic packaged-food label study)")
                .timeout(Duration.ofSeconds(25)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200)
            throw new IOException("Open Food Facts HTTP " + response.statusCode());
        return parseProductJson(response.body());
    }

    /** Also used for offline regression tests against representative API JSON. */
    public static Product parseProductJson(String json) throws IOException {
        JsonNode root = new ObjectMapper().readTree(json);
        if (root.path("status").asInt() != 1)
            throw new IOException("Product not found in Open Food Facts.");
        JsonNode product = root.path("product");
        JsonNode n = product.path("nutriments");
        String name = product.path("product_name").asText("").strip();
        if (name.isBlank()) name = product.path("product_name_en").asText("").strip();
        if (name.isBlank()) name = "Unknown product";
        String ingredients = product.path("ingredients_text").asText("").strip();
        if (ingredients.isBlank()) ingredients = product.path("ingredients_text_en").asText("").strip();

        // Only declare mL when the source actually provides _100ml nutrients.
        // A beverage category or a serving-size string alone does not justify
        // assuming grams and millilitres are interchangeable.
        boolean volume = numeric(n, "energy-kcal_100ml") != null
                || numeric(n, "proteins_100ml") != null
                || numeric(n, "carbohydrates_100ml") != null
                || numeric(n, "fat_100ml") != null;
        String suffix = volume ? "_100ml" : "_100g";
        Double sodiumGrams = numeric(n, "sodium" + suffix);
        NutritionFacts facts = new NutritionFacts(
                new ServingBasis(100, volume ? ServingUnit.MILLILITRES : ServingUnit.GRAMS),
                numeric(n, "energy-kcal" + suffix),
                numeric(n, "proteins" + suffix),
                numeric(n, "carbohydrates" + suffix),
                numeric(n, "fat" + suffix),
                numeric(n, "fiber" + suffix),
                null, // OFF total sugar cannot be treated as added sugar.
                numeric(n, "saturated-fat" + suffix),
                sodiumGrams == null ? null : sodiumGrams * 1000,
                null,
                numeric(n, "sugars" + suffix),
                new Micronutrients(
                    milli(numeric(n, "vitamin-c" + suffix)),
                    micro(numeric(n, "vitamin-d" + suffix)),
                    milli(numeric(n, "calcium" + suffix)),
                    milli(numeric(n, "iron" + suffix)),
                    milli(numeric(n, "potassium" + suffix)),
                    milli(numeric(n, "magnesium" + suffix)),
                    micro(numeric(n, "vitamin-b12" + suffix))));
        return new Product(name, facts, ingredients);
    }

    /** OFF normalized quantity keys are in grams, even for vitamins/minerals. */
    private static Double milli(Double grams) {
        return grams == null ? null : grams * 1000.0;
    }
    private static Double micro(Double grams) {
        return grams == null ? null : grams * 1_000_000.0;
    }

    private static Double numeric(JsonNode n, String key) {
        JsonNode v = n.get(key);
        if (v == null || v.isNull()) return null;
        double number;
        if (v.isNumber()) number = v.doubleValue();
        else {
            String text = v.asText("").strip();
            if (text.isEmpty()) return null;
            try { number = Double.parseDouble(text); }
            catch (NumberFormatException e) { return null; }
        }
        return Double.isFinite(number) && number >= 0 ? number : null;
    }
}
