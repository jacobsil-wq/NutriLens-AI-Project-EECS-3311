package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.ResearchCitation;
import java.io.IOException;
import java.util.List;

/** Retrieval only: does not verify or grade the findings of the studies. */
public interface IngredientEvidenceSource {
    List<ResearchCitation> search(String ingredient, int limit)
            throws IOException, InterruptedException;
}
