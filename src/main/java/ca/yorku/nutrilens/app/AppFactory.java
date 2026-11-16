package ca.yorku.nutrilens.app;

import ca.yorku.nutrilens.controller.ProductAnalysisController;
import ca.yorku.nutrilens.external.LLMClient;
import ca.yorku.nutrilens.external.OpenAILLMAdapter;
import ca.yorku.nutrilens.external.OllamaLLMAdapter;
import ca.yorku.nutrilens.external.OpenFoodFactsAdapter;
import ca.yorku.nutrilens.external.PubMedEvidenceAdapter;
import ca.yorku.nutrilens.external.TesseractOCRAdapter;
import ca.yorku.nutrilens.external.ZXingBarcodeAdapter;
import ca.yorku.nutrilens.repository.AnalysisRepository;
import ca.yorku.nutrilens.repository.JsonAnalysisRepository;
import ca.yorku.nutrilens.scoring.ScoringEngine;
import ca.yorku.nutrilens.scoring.StandardScoringStrategy;
import ca.yorku.nutrilens.service.ComparisonService;
import ca.yorku.nutrilens.service.IngredientParser;
import ca.yorku.nutrilens.service.IngredientResearchAgent;
import ca.yorku.nutrilens.service.InputValidator;
import ca.yorku.nutrilens.service.NutritionAnalyzer;
import ca.yorku.nutrilens.service.NutritionParser;
import ca.yorku.nutrilens.service.ProductAnalysisFacade;
import ca.yorku.nutrilens.service.ServingCalculator;


public final class AppFactory {

    private AppFactory() {
    }

    public static ProductAnalysisController createController() {
        String provider = System.getenv().getOrDefault("NUTRILENS_LLM_PROVIDER", "openai").strip().toLowerCase(java.util.Locale.ROOT);
        return createController(switch (provider) {
            case "openai" -> new OpenAILLMAdapter();
            case "ollama" -> new OllamaLLMAdapter();
            default -> throw new IllegalArgumentException(
                "NUTRILENS_LLM_PROVIDER must be 'openai' or 'ollama'.");
        });
    }

    /** Dependency injection allows tests to use an offline LLM fake. */
    public static ProductAnalysisController createController(LLMClient llmClient) {

        var calculator = new ServingCalculator();

        var facade = new ProductAnalysisFacade(
                new InputValidator(),
                new IngredientParser(),
                new NutritionAnalyzer(calculator),
                new ScoringEngine(new StandardScoringStrategy())
        );

        // Create our JSON persistence implementation
        AnalysisRepository repository
                = new JsonAnalysisRepository();

        return new ProductAnalysisController(
                facade,
                calculator,
                new OpenFoodFactsAdapter(),
                repository,
                new ComparisonService(),
                new TesseractOCRAdapter(),
                new NutritionParser(),
                new ZXingBarcodeAdapter(),
                new IngredientResearchAgent(llmClient, new PubMedEvidenceAdapter())
        );

    }
}
