package ca.yorku.nutrilens.ui;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;

import ca.yorku.nutrilens.app.AppFactory;
import ca.yorku.nutrilens.model.ComparisonResult;
import ca.yorku.nutrilens.model.Ingredient;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Micronutrients;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.model.ResearchCitation;
import ca.yorku.nutrilens.model.ServingUnit;
import ca.yorku.nutrilens.model.FoodCategory;

public final class NutriLensCLI {

    private final Scanner scanner = new Scanner(System.in);
    private ProductAnalysis last;
    private final ca.yorku.nutrilens.controller.ProductAnalysisController controller = AppFactory.createController();

    // Local type marker removed by build script; helps keep this file independent of JavaFX.
    public static void main(String[] args) {
        new NutriLensCLI().run();
    }

    private void run() {
        controller.facade().addObserver(message -> System.out.println("  [Progress] " + message));
        while (true) {
            System.out.println("\nNutriLens AI — Food Analysis");
            System.out.println("1) Enter and analyze a food label");
            System.out.println("2) Calculate nutrition for a custom serving");
            System.out.println("3) Display last analysis");
            System.out.println("4) Look up product by barcode");
            System.out.println("5) Save current analysis");
            System.out.println("6) View saved history");
            System.out.println("7) Compare saved products");
            System.out.println("8) Scan barcode from image");
            System.out.println("9) Explain an ingredient (AI)");
            System.out.println("10) Ask AI about last analyzed product");
            System.out.println("11) Find ingredient research (PubMed, no OpenAI key)");
            System.out.println("12) Assess ingredient risk (reviewed evidence, no OpenAI key)");
            System.out.println("13) Find alternatives among saved products (offline)");
            System.out.println("14) Screen product ingredients (evidence coverage)");
            System.out.println("15) Integrated ingredient research + risk + optional AI");
            System.out.println("16) Export last analysis as a text file");
            System.out.println("17) Product Chat (AI, follow-up questions)");
            System.out.println("18) Review last product label quality (offline)");
            System.out.println("19) Export designed HTML analysis report");
            System.out.println("20) Check local services / API setup");
            System.out.println("21) Try the whole-banana sample (illustrative)");
            System.out.println("0) Quit");
            String choice = ask("Choice");
            try {
                switch (choice) {
                    case "1" ->
                        manualEntry();
                    case "2" ->
                        serving();
                    case "3" -> {
                        if (last == null) {
                            System.out.println("Analyze something first.");
                        } else {
                            print(last);

                        }
                    }
                    case "4" ->
                        barcodeLookup();
                    case "5" ->
                        saveCurrentAnalysis();
                    case "6" ->
                        viewSavedHistory();

                    case "7" ->
                        compareSavedProducts();

                    case "8" ->
                        barcodeImageLookup();
                    case "9" ->
                        explainIngredientWithAI();
                    case "10" ->
                        askAboutCurrentProductWithAI();
                    case "11" ->
                        findIngredientResearch();
                    case "12" ->
                        assessIngredientRisk();
                    case "13" ->
                        recommendSavedAlternatives();
                    case "14" ->
                        screenProductIngredients();
                    case "15" ->
                        investigateIngredient();
                    case "16" ->
                        exportLastAnalysis();
                    case "17" ->
                        productChat();
                    case "18" ->
                        reviewLastProduct();
                    case "19" ->
                        exportHtmlAnalysis();
                    case "20" ->
                        System.out.println(new ca.yorku.nutrilens.service.ServiceDiagnostics().toPlainText());
                    case "21" -> bananaDemo();

                    case "0" -> {
                        return;
                    }
                    default ->
                        System.out.println("Choose a listed option.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Input error: " + e.getMessage());
            }
        }
    }

    private void reviewLastProduct() {
        if (last == null) {
            System.out.println("Analyze a product first.");
            return;
        }
        System.out.println(controller.reviewLabel(last.product()).toPlainText());
    }

    private void exportHtmlAnalysis() {
        if (last == null) {
            System.out.println("Analyze a product first.");
            return;
        }
        String filename = ask("Destination HTML path (e.g. nutrilens-report.html)");
        try {
            if (filename.isBlank()) throw new IllegalArgumentException("Destination path required.");
            java.nio.file.Path target = java.nio.file.Path.of(filename);
            new ca.yorku.nutrilens.service.HtmlAnalysisReportService().export(last, target);
            System.out.println("Report exported to " + target.toAbsolutePath());
            System.out.println("Open in a browser and choose Print to save it as PDF.");
        } catch (java.io.IOException | java.nio.file.InvalidPathException e) {
            System.out.println("Export failed: " + e.getMessage());
        }
    }

    private String ask(String label) {
        System.out.print(label + ": ");
        return scanner.nextLine().trim();
    }

    private Double optionalNumber(String label) {
        String raw = ask(label + " (blank = unavailable)");
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " needs a number.");
        }
    }

    private void manualEntry() {
        String name = ask("Product name");
        double amount = Double.parseDouble(ask("Serving amount"));
        String rawUnit = ask("Serving unit (g or mL)");
        ServingUnit unit = "ml".equalsIgnoreCase(rawUnit)
                ? ServingUnit.MILLILITRES : ServingUnit.GRAMS;
        if (!rawUnit.equalsIgnoreCase("g") && !rawUnit.equalsIgnoreCase("ml"))
            throw new IllegalArgumentException("Use g or mL as the serving unit.");
        Double calories = optionalNumber("Calories");
        Double protein = optionalNumber("Protein g");
        Double carbs = optionalNumber("Carbohydrates g");
        Double fat = optionalNumber("Fat g");
        Double fibre = optionalNumber("Fibre g");
        Double totalSugar = optionalNumber("Total sugars g");
        Double sugar = optionalNumber("Added sugar g");
        Double saturated = optionalNumber("Saturated fat g");
        Double sodium = optionalNumber("Sodium mg");
        System.out.println("Optional micronutrient amounts per label serving (blank = unknown):");
        Double vitC = optionalNumber("Vitamin C mg");
        Double vitD = optionalNumber("Vitamin D mcg");
        Double calcium = optionalNumber("Calcium mg");
        Double iron = optionalNumber("Iron mg");
        Double potassium = optionalNumber("Potassium mg");
        Double magnesium = optionalNumber("Magnesium mg");
        Double b12 = optionalNumber("Vitamin B12 mcg");
        Double micros = optionalNumber("Legacy summary %DV (optional, ignored when named amounts entered)");
        String ingredients = ask("Comma-separated ingredients");
        FoodCategory category = chooseFoodCategory();
        var facts = new NutritionFacts(
                new ca.yorku.nutrilens.model.ServingBasis(amount, unit),
                calories, protein, carbs, fat, fibre, sugar,
                saturated, sodium, micros, totalSugar,
                new Micronutrients(vitC, vitD, calcium, iron, potassium, magnesium, b12));
        last = controller.submitProduct(new Product(name, facts, ingredients, category));
        print(last);
    }

    /** Explicit rather than name-based category classification. */
    private FoodCategory chooseFoodCategory() {
        System.out.println("Optional food context (not inferred from product name):");
        System.out.println("0) Unspecified / mixed product");
        System.out.println("1) Whole fruit or vegetable");
        System.out.println("2) Whole grain or legume");
        System.out.println("3) Nuts or seeds");
        System.out.println("4) Other packaged food");
        String choice = ask("Category [0]");
        return switch (choice) {
            case "", "0" -> FoodCategory.UNSPECIFIED;
            case "1" -> FoodCategory.WHOLE_FRUIT_VEGETABLE;
            case "2" -> FoodCategory.WHOLE_GRAIN_LEGUME;
            case "3" -> FoodCategory.NUTS_SEEDS;
            case "4" -> FoodCategory.OTHER;
            default -> throw new IllegalArgumentException("Select 0–4 as food category.");
        };
    }

    private void bananaDemo() {
        var nutrition = new NutritionFacts(100, 89.0, 1.1, 22.8, 0.3,
                2.6, null, 0.1, 1.0, null, ServingUnit.GRAMS, 12.2,
                new Micronutrients(8.7, null, 5.0, 0.26, 358.0, 27.0, null));
        last = controller.submitProduct(new Product(
                "Banana (illustrative values)", nutrition, "Banana",
                FoodCategory.WHOLE_FRUIT_VEGETABLE));
        System.out.println("Sample values are illustrative per 100 g, not an OCR result.");
        print(last);
    }

    private void barcodeLookup() {
        String barcode = ask("Enter product barcode");

        try {
            System.out.println("Searching Open Food Facts...");

            last = controller.analyzeBarcode(barcode);

            System.out.println("Product found!");
            print(last);

        } catch (java.io.IOException e) {
            System.out.println("Could not retrieve product: "
                    + e.getMessage());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Product lookup interrupted.");
        }
    }

    private void saveCurrentAnalysis() {

        if (last == null) {
            System.out.println("Analyze a product first.");
            return;
        }

        try {
            String id = controller.saveAnalysis(last);

            System.out.println(
                    "Successfully saved: " + last.product().name()
            );
            System.out.println("Analysis ID: " + id);

        } catch (java.io.IOException e) {
            System.out.println(
                    "Failed to save analysis: " + e.getMessage()
            );
        }
    }

    private void viewSavedHistory() {

        try {
            var saved = controller.listSavedAnalyses();

            if (saved.isEmpty()) {
                System.out.println("No saved products found.");
                return;
            }

            System.out.println("\n--- SAVED PRODUCTS ---");

            // Display products with selectable numbers
            for (int i = 0; i < saved.size(); i++) {

                var record = saved.get(i);

                System.out.println(
                        (i + 1) + ") "
                        + record.analysis().product().name()
                );

                System.out.println(
                        "   Score: "
                        + record.analysis().scoreBreakdown().score()
                        + "/100"
                );

                System.out.println(
                        "   Saved: " + record.savedAt() + "\n"
                );
            }

            // Ask which product the user wants
            String selection = ask(
                    "Enter product number (blank to return)"
            );

            if (selection.isEmpty()) {
                return;
            }

            int index;

            try {
                index = Integer.parseInt(selection) - 1;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
                return;
            }

            if (index < 0 || index >= saved.size()) {
                System.out.println("Invalid product number.");
                return;
            }

            var selected = saved.get(index);

            System.out.println("\nSelected: "
                    + selected.analysis().product().name());

            System.out.println("1) Open analysis");
            System.out.println("2) Delete analysis");
            System.out.println("0) Cancel");

            String action = ask("Action");

            switch (action) {

                case "1" -> {
                    // Restore the saved analysis
                    last = selected.analysis();

                    System.out.println(
                            "\n--- REOPENED ANALYSIS ---"
                    );

                    print(last);
                }

                case "2" -> {
                    String confirmation = ask(
                            "Type DELETE to confirm"
                    );

                    if (confirmation.equals("DELETE")) {

                        boolean deleted
                                = controller.deleteSavedAnalysis(
                                        selected.id()
                                );

                        if (deleted) {
                            System.out.println(
                                    "Product deleted successfully."
                            );
                        } else {
                            System.out.println(
                                    "Product was not found."
                            );
                        }

                    } else {
                        System.out.println("Deletion cancelled.");
                    }
                }

                default ->
                    System.out.println("Cancelled.");
            }

        } catch (java.io.IOException e) {
            System.out.println(
                    "History error: " + e.getMessage()
            );
        }
    }

    private void compareSavedProducts() {

        try {
            var saved = controller.listSavedAnalyses();

            if (saved.size() < 2) {
                System.out.println(
                        "You need at least two saved analyses to compare."
                );
                return;
            }

            System.out.println("\n--- SELECT PRODUCTS TO COMPARE ---");

            // Display all saved products
            for (int i = 0; i < saved.size(); i++) {
                var record = saved.get(i);

                System.out.println(
                        (i + 1) + ") "
                        + record.analysis().product().name()
                        + " | Score: "
                        + record.analysis().scoreBreakdown().score()
                        + "/100"
                );
            }

            // Select first product
            int firstIndex = Integer.parseInt(
                    ask("Enter first product number")
            ) - 1;

            // Select second product
            int secondIndex = Integer.parseInt(
                    ask("Enter second product number")
            ) - 1;

            // Validate selections
            if (firstIndex < 0 || firstIndex >= saved.size()
                    || secondIndex < 0 || secondIndex >= saved.size()) {

                System.out.println("Invalid product selection.");
                return;
            }

            if (firstIndex == secondIndex) {
                System.out.println(
                        "Please select two different saved products."
                );
                return;
            }

            // Retrieve the selected analysis IDs
            String firstId = saved.get(firstIndex).id();
            String secondId = saved.get(secondIndex).id();

            // Ask the controller to compare them
            ComparisonResult comparison
                    = controller.compareSavedAnalyses(firstId, secondId);

            // Display comparison results
            System.out.println("\n========== PRODUCT COMPARISON ==========");

            System.out.println(
                    "Product A: " + comparison.firstProduct()
                    + " | Score: " + comparison.firstScore() + "/100"
            );

            System.out.println(
                    "Product B: " + comparison.secondProduct()
                    + " | Score: " + comparison.secondScore() + "/100"
            );

            System.out.println("\n--- NUTRITION PER 100 "
                    + comparison.normalizationUnit().symbol()
                    + " ---");

            System.out.printf(
                    "%-25s %12s %12s%n",
                    "Nutrient", "Product A", "Product B"
            );

            comparison.nutrientsPer100g().forEach((name, pair) -> {
                System.out.printf(
                        "%-25s %12s %12s%n",
                        name,
                        fmt(pair.first()),
                        fmt(pair.second())
                );
            });

            System.out.println("\n--- INGREDIENT COMPARISON ---");

            System.out.println(
                    "Shared ingredients: " + comparison.sharedIngredients()
            );

            System.out.println(
                    "Only in Product A: " + comparison.onlyInFirst()
            );

            System.out.println(
                    "Only in Product B: " + comparison.onlyInSecond()
            );

        } catch (java.io.IOException e) {
            System.out.println(
                    "Comparison error: " + e.getMessage()
            );

        } catch (NumberFormatException e) {
            System.out.println(
                    "Please enter valid product numbers."
            );
        }
    }

    private void serving() {
        if (last == null) {
            System.out.println("Analyze something first.");
            return;
        }
        ServingUnit unit = last.product().nutrition().servingUnit();
        double amount = Double.parseDouble(ask("Requested serving size (" + unit.symbol() + ")"));
        var result = controller.calculateForServing(last, amount, unit);
        System.out.printf("For %.1f %s: %s calories, %s g protein, %s g carbohydrates, %s g fat%n",
                amount, unit.symbol(), fmt(result.calories()), fmt(result.proteinG()),
                fmt(result.carbohydratesG()), fmt(result.fatG()));
    }

    private void barcodeImageLookup() {

        String input = ask("Enter barcode image file path");

        if (input.isBlank()) {
            System.out.println("No file path provided.");
            return;
        }

        try {
            Path imagePath = Path.of(input);

            // Step 1: Recognize the barcode.
            String barcode = controller.scanBarcode(imagePath);

            System.out.println("Detected barcode: " + barcode);

            // Step 2: Retrieve and analyze the product.
            System.out.println("Searching Open Food Facts...");

            ProductAnalysis analysis
                    = controller.analyzeBarcode(barcode);

            // Step 3: Store and display the analysis.
            last = analysis;

            System.out.println("Product found!");
            print(last);

        } catch (IOException e) {

            System.out.println(
                    "Barcode scan or lookup failed: "
                    + e.getMessage()
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.out.println("Product lookup interrupted.");

        } catch (InvalidPathException e) {

            System.out.println(
                    "Invalid image file path: " + e.getMessage()
            );
        }
    }

    private void explainIngredientWithAI() {
        String ingredient = ask("Ingredient to explain");
        try {
            System.out.println("Requesting AI explanation (not verified research)...");
            System.out.println("\n" + controller.explainIngredient(ingredient));
        } catch (IOException e) {
            System.out.println("AI unavailable: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("AI request interrupted.");
        }
    }

    /** Conversation remains in memory for the current product only. */
    private void productChat() {
        if (last == null) {
            System.out.println("Analyze or reopen a product first.");
            return;
        }
        controller.selectChatProduct(last);
        System.out.println("\n--- PRODUCT CHAT: " + last.product().name() + " ---");
        System.out.println("Commands: /reset clears the chat, /back returns to the menu.");
        System.out.println("Live AI requests require API access; unsuccessful requests aren't saved.");
        while (true) {
            String question = ask("You");
            if (question.equalsIgnoreCase("/back")) return;
            if (question.equalsIgnoreCase("/reset")) {
                controller.resetProductChat();
                controller.selectChatProduct(last);
                System.out.println("Conversation cleared.");
                continue;
            }
            if (question.isBlank()) continue;
            try {
                System.out.println("NutriLens: " + controller.chatAboutProduct(last, question));
                System.out.println("[Model-generated response; verify factual claims independently.]\n");
            } catch (IOException e) {
                System.out.println("AI unavailable: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Chat interrupted.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Input error: " + e.getMessage());
            }
        }
    }

    private void askAboutCurrentProductWithAI() {
        if (last == null) {
            System.out.println("Analyze or reopen a product first.");
            return;
        }
        String question = ask("Question about " + last.product().name());
        try {
            System.out.println("Requesting AI explanation (not verified research)...");
            System.out.println("\n" + controller.askAboutProduct(last, question));
        } catch (IOException e) {
            System.out.println("AI unavailable: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("AI request interrupted.");
        }
    }

    private void findIngredientResearch() {
        String ingredient = ask("Ingredient to search in PubMed");
        try {
            System.out.println("Searching PubMed (article metadata, not a safety verdict)...");
            var citations = controller.findIngredientResearch(ingredient);
            if (citations.isEmpty()) {
                System.out.println("No matching food-related PubMed articles found. "
                        + "This does not establish that an ingredient is safe or unsafe.");
                return;
            }
            int index = 1;
            for (ResearchCitation citation : citations) {
                System.out.printf("%d. %s%n   %s (%s)%n   PMID: %s%n   %s%n",
                        index++, citation.title(), citation.journal(),
                        citation.publicationDate(), citation.pmid(), citation.url());
            }
            System.out.println("PubMed lists published records; titles alone do not "
                    + "verify a health or safety claim. Review the actual studies.");
        } catch (IOException e) {
            System.out.println("PubMed research lookup unavailable: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("PubMed lookup interrupted.");
        }
    }

    private void assessIngredientRisk() {
        String ingredient = ask("Ingredient to assess (try Citric acid)");
        try {
            System.out.println(controller.assessIngredientRisk(ingredient).toPlainText());
        } catch (IllegalArgumentException error) {
            System.out.println("Risk assessment input error: " + error.getMessage());
        }
    }

    private void recommendSavedAlternatives() {
        if (last == null) {
            System.out.println("Analyze or reopen a product first.");
            return;
        }
        try {
            var suggestions = controller.recommendSavedAlternatives(last);
            System.out.println("\n--- ALTERNATIVES IN YOUR SAVED HISTORY ---");
            if (suggestions.isEmpty()) {
                System.out.println("No saved products with enough comparable nutrients in the same unit.");
            } else {
                for (int i = 0; i < suggestions.size(); i++)
                    System.out.println((i + 1) + ") " + suggestions.get(i).toPlainText());
            }
        } catch (IOException e) {
            System.out.println("Could not read history: " + e.getMessage());
        }
    }

    private void screenProductIngredients() {
        if (last == null) {
            System.out.println("Analyze or reopen a product first.");
            return;
        }
        System.out.println(controller.screenProductIngredients(last).toPlainText());
    }

    /** Combine reviewed findings, current search leads, and an opt-in AI synthesis. */
    private void investigateIngredient() {
        String ingredient = ask("Ingredient to investigate (try Citric acid)");
        boolean includeAi = ask("Include AI summary? Requires API credits (y/N)")
                .equalsIgnoreCase("y");
        System.out.println("Preparing reviewed risk profile and PubMed search...");
        try {
            var brief = controller.investigateIngredient(ingredient, includeAi);
            System.out.println(brief.toPlainText());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Ingredient investigation interrupted.");
        }
    }

    private void exportLastAnalysis() {
        if (last == null) {
            System.out.println("Analyze or reopen a product first.");
            return;
        }
        String path = ask("Destination text file (for example /Users/you/Downloads/report.txt)");
        if (path.isBlank()) return;
        try {
            var exporter = new ca.yorku.nutrilens.service.ReportExportService();
            var saved = exporter.exportText(exporter.formatAnalysis(last), Path.of(path));
            System.out.println("Exported to " + saved);
        } catch (IOException | IllegalArgumentException error) {
            System.out.println("Could not export: " + error.getMessage());
        }
    }

    private void print(ProductAnalysis a) {
        System.out.printf("\n%s — prototype score %d/100%s%n", a.product().name(),
                a.scoreBreakdown().score(), a.scoreBreakdown().provisional() ? " (partial data)" : "");
        System.out.println("Ingredients: " + a.ingredients().stream().map(Ingredient::name).toList());
        System.out.println("Total sugars per label serving: " + fmt(a.product().nutrition().totalSugarG()) + " g");
        System.out.println("Micronutrients per label serving (not personalized targets):");
        a.product().nutrition().micronutrients().amounts().forEach((key, value) ->
                System.out.println("  " + key + ": " + fmt(value)));
        System.out.printf("Per 100 %s: protein %s g, carbohydrates %s g, fat %s g%n",
                a.nutritionPer100g().servingUnit().symbol(),
                fmt(a.nutritionPer100g().proteinG()), fmt(a.nutritionPer100g().carbohydratesG()),
                fmt(a.nutritionPer100g().fatG()));
        a.scoreBreakdown().contributions().forEach((key, value)
                -> System.out.printf("  %-32s %+d%n", key, value));
        System.out.println(a.scoreBreakdown().limitation());
    }

    private static String fmt(Double value) {
        return value == null ? "unavailable" : String.format(Locale.ROOT, "%.1f", value);
    }
}
