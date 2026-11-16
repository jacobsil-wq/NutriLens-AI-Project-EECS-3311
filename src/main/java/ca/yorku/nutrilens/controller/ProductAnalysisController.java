package ca.yorku.nutrilens.controller;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import ca.yorku.nutrilens.external.BarcodeScanner;
import ca.yorku.nutrilens.external.OCRProvider;
import ca.yorku.nutrilens.external.ProductLookupTool;
import ca.yorku.nutrilens.model.ComparisonResult;
import ca.yorku.nutrilens.model.LabelScanResult;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.OCRResult;
import ca.yorku.nutrilens.model.ParsedNutritionLabel;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.model.ResearchCitation;
import ca.yorku.nutrilens.model.IngredientRiskReport;
import ca.yorku.nutrilens.model.IngredientEvidenceBrief;
import ca.yorku.nutrilens.model.ProductRiskScreening;
import ca.yorku.nutrilens.model.AlternativeRecommendation;
import ca.yorku.nutrilens.service.SavedProductRecommendationService;
import ca.yorku.nutrilens.service.ProductRiskScreeningService;
import ca.yorku.nutrilens.service.IngredientRiskAssessmentService;
import ca.yorku.nutrilens.model.ServingUnit;
import ca.yorku.nutrilens.repository.AnalysisRepository;
import ca.yorku.nutrilens.repository.SavedAnalysis;
import ca.yorku.nutrilens.service.ComparisonService;
import ca.yorku.nutrilens.service.IngredientResearchAgent;
import ca.yorku.nutrilens.service.ProductChatSession;
import ca.yorku.nutrilens.service.NutritionParser;
import ca.yorku.nutrilens.service.ProductAnalysisFacade;
import ca.yorku.nutrilens.service.ServingCalculator;

public final class ProductAnalysisController {

    private final ProductAnalysisFacade facade;
    private final ServingCalculator calculator;
    private final ProductLookupTool lookupTool;
    private final OCRProvider ocrProvider;
    private final NutritionParser nutritionParser;
    private final BarcodeScanner barcodeScanner;
    private final IngredientResearchAgent ingredientAgent;

    // New: Repository for saved analyses
    private final AnalysisRepository repository;

    private final ComparisonService comparisonService;

    public ProductAnalysisController(
            ProductAnalysisFacade facade,
            ServingCalculator calculator,
            ProductLookupTool lookupTool,
            AnalysisRepository repository,
            ComparisonService comparisonService,
            OCRProvider ocrProvider,
            NutritionParser nutritionParser,
            BarcodeScanner barcodeScanner,
            IngredientResearchAgent ingredientAgent) {

        this.facade = Objects.requireNonNull(facade);
        this.calculator = Objects.requireNonNull(calculator);
        this.lookupTool = Objects.requireNonNull(lookupTool);
        this.repository = Objects.requireNonNull(repository);
        this.comparisonService
                = Objects.requireNonNull(comparisonService);

        this.ocrProvider = Objects.requireNonNull(ocrProvider);
        this.nutritionParser
                = Objects.requireNonNull(nutritionParser);
        this.barcodeScanner
                = Objects.requireNonNull(barcodeScanner);
        this.ingredientAgent = Objects.requireNonNull(ingredientAgent);
    }

    /** F02/F03: Audit label data without assigning a product safety grade. */
    public ca.yorku.nutrilens.service.ProductDataQualityService.Review reviewLabel(Product product) {
        return new ca.yorku.nutrilens.service.ProductDataQualityService().review(product);
    }

    // Analyze a manually entered product
    public ProductAnalysis submitProduct(Product product) {
        return facade.analyzeProduct(product);
    }

    // Analyze a product using its barcode
    public ProductAnalysis analyzeBarcode(String barcode)
            throws IOException, InterruptedException {

        Product product = lookupTool.lookup(barcode);

        return facade.analyzeProduct(product);
    }

    // Calculate nutrition for a custom serving
    public NutritionFacts calculateForServing(
            ProductAnalysis analysis, double grams) {

        return calculator.calculateForServing(
                analysis.product().nutrition(), grams);
    }

    // F12: Save a completed analysis
    public String saveAnalysis(ProductAnalysis analysis)
            throws IOException {

        return repository.save(analysis);
    }

    // F12: List all previously saved analyses
    public List<SavedAnalysis> listSavedAnalyses()
            throws IOException {

        return repository.list();
    }

    // F12: Find a saved analysis by its ID
    public Optional<SavedAnalysis> findSavedAnalysis(String id)
            throws IOException {

        return repository.findById(id);
    }

    // F12: Delete a saved analysis
    public boolean deleteSavedAnalysis(String id)
            throws IOException {

        return repository.delete(id);
    }

    public ComparisonResult compareSavedAnalyses(
            String firstId, String secondId) throws IOException {

        if (Objects.equals(firstId, secondId)) {
            throw new IllegalArgumentException(
                    "Please select two different products."
            );
        }

        // Retrieve the first saved product
        SavedAnalysis first = repository.findById(firstId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "First saved analysis not found."
                ));

        // Retrieve the second saved product
        SavedAnalysis second = repository.findById(secondId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Second saved analysis not found."
                ));

        // Delegate the comparison to the service
        return comparisonService.compare(
                first.analysis(),
                second.analysis()
        );
    }

    /**
     * F01: Extract and parse nutritional information from an uploaded image.
     *
     * The result is returned for user review. No nutritional score is
     * calculated yet.
     */
    public LabelScanResult scanLabel(Path imagePath)
            throws IOException, InterruptedException {

        // Step 1: Extract raw text using the OCR adapter.
        OCRResult ocr = ocrProvider.extractText(imagePath);

        if (ocr.rawText().isBlank()) {
            throw new IOException(
                    "No readable text detected in the image."
            );
        }

        // Step 2: Convert OCR text into structured nutrients.
        ParsedNutritionLabel parsed
                = nutritionParser.parse(ocr.rawText());

        // Step 3: Return both results for manual review.
        return new LabelScanResult(ocr, parsed);
    }

    public NutritionFacts calculateForServing(
            ProductAnalysis analysis,
            double requestedAmount,
            ServingUnit unit) {

        return calculator.calculateForServing(
                analysis.product().nutrition(),
                requestedAmount,
                unit
        );
    }

    /**
     * Extract a product barcode from an image.
     */
    public String scanBarcode(Path imagePath)
            throws IOException {

        return barcodeScanner.scan(imagePath);
    }

    /** General AI explanation; no external scientific retrieval is performed. */
    public String explainIngredient(String ingredient)
            throws IOException, InterruptedException {
        return ingredientAgent.explainIngredient(ingredient);
    }

    /** Answer using the supplied product data as context (not verified evidence). */
    public String askAboutProduct(ProductAnalysis analysis, String question)
            throws IOException, InterruptedException {
        return ingredientAgent.answerProductQuestion(analysis, question);
    }

    /** Multi-turn product conversation; in-memory, never saved to disk. */
    public String chatAboutProduct(ProductAnalysis analysis, String question)
            throws IOException, InterruptedException {
        return ingredientAgent.chatAboutProduct(analysis, question);
    }

    public void selectChatProduct(ProductAnalysis analysis) {
        ingredientAgent.selectChatProduct(analysis);
    }

    public List<ProductChatSession.Turn> productChatHistory() {
        return ingredientAgent.productChatHistory();
    }

    public void resetProductChat() {
        ingredientAgent.resetProductChat();
    }

    /** Retrieve published PubMed article records; does not require an LLM API key. */
    public List<ResearchCitation> findIngredientResearch(String ingredient)
            throws IOException, InterruptedException {
        return ingredientAgent.findResearch(ingredient);
    }

    /** F06: Reviewed evidence-based ingredient assessment; independent of OpenAI. */
    public IngredientRiskReport assessIngredientRisk(String ingredient) {
        return ingredientAgent.assessRisk(ingredient);
    }

    /** Combined research, reviewed risk, and optional AI (with graceful fallback). */
    public IngredientEvidenceBrief investigateIngredient(String ingredient, boolean includeAi)
            throws InterruptedException {
        return ingredientAgent.investigateIngredient(ingredient, includeAi);
    }

    /** F13: possible alternatives from saved history, not live market results. */
    public List<AlternativeRecommendation> recommendSavedAlternatives(ProductAnalysis analysis)
            throws IOException {
        return new SavedProductRecommendationService()
                .recommend(analysis, repository.list());
    }

    /** Review ingredient evidence coverage for the current product. */
    public ProductRiskScreening screenProductIngredients(ProductAnalysis analysis) {
        return new ProductRiskScreeningService(new IngredientRiskAssessmentService())
                .screen(analysis);
    }

    public ProductAnalysisFacade facade() {
        return facade;
    }

}
