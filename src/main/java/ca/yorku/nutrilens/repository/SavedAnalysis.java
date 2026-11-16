
package ca.yorku.nutrilens.repository;

import ca.yorku.nutrilens.model.ProductAnalysis;

public record SavedAnalysis(
        String id,
        String savedAt,
        ProductAnalysis analysis
) {}
