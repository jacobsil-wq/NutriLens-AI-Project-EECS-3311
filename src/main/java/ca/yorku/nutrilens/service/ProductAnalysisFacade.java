package ca.yorku.nutrilens.service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.observer.AnalysisObserver;
import ca.yorku.nutrilens.scoring.ScoringEngine;

/**
 * Coordinates the workflow; CLI and JavaFX never implement scoring themselves.
 */
public final class ProductAnalysisFacade {

    private final InputValidator validator;
    private final IngredientParser parser;
    private final NutritionAnalyzer analyzer;
    private final ScoringEngine scorer;
    private final List<AnalysisObserver> observers = new CopyOnWriteArrayList<>();

    public ProductAnalysisFacade(InputValidator validator, IngredientParser parser,
            NutritionAnalyzer analyzer, ScoringEngine scorer) {
        this.validator = validator;
        this.parser = parser;
        this.analyzer = analyzer;
        this.scorer = scorer;
    }

    public void addObserver(AnalysisObserver observer) {
        observers.add(Objects.requireNonNull(observer));
    }

    public void removeObserver(AnalysisObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(String stage) {
        observers.forEach(observer -> observer.onProgress(stage));
    }

    public ProductAnalysis analyzeProduct(Product product) {
        validator.validate(product);
        notifyObservers("Validated product data");
        var ingredients = parser.parseIngredients(product.rawIngredients());
        notifyObservers("Parsed " + ingredients.size() + " ingredients");

        var normalized = analyzer.normalizePer100(product.nutrition());

        notifyObservers(
                "Calculated nutrition per 100 "
                + normalized.servingUnit().symbol()
        );

        var score = scorer.calculateScore(product, ingredients);
        notifyObservers("Scoring completed");
        return new ProductAnalysis(product, ingredients, normalized, score);
    }
}
