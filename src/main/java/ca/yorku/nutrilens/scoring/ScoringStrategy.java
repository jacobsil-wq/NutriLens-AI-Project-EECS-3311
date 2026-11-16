package ca.yorku.nutrilens.scoring;

import ca.yorku.nutrilens.model.*;
import java.util.List;

public interface ScoringStrategy {
    ScoreBreakdown score(Product product, List<Ingredient> ingredients);
}
