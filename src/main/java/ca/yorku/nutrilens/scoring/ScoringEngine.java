package ca.yorku.nutrilens.scoring;

import ca.yorku.nutrilens.model.*;
import java.util.*;

/** Strategy collaboration: the engine delegates rather than knowing the formula. */
public final class ScoringEngine {
    private ScoringStrategy strategy;
    public ScoringEngine(ScoringStrategy strategy) { setStrategy(strategy); }
    public void setStrategy(ScoringStrategy next) { strategy = Objects.requireNonNull(next); }
    public ScoreBreakdown calculateScore(Product p, List<Ingredient> ingredients) {
        return strategy.score(p, ingredients);
    }
}
