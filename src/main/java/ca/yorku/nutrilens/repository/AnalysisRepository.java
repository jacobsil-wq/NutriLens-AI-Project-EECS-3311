
package ca.yorku.nutrilens.repository;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import ca.yorku.nutrilens.model.ProductAnalysis;

public interface AnalysisRepository {

    String save(ProductAnalysis analysis) throws IOException;

    List<SavedAnalysis> list() throws IOException;

    Optional<SavedAnalysis> findById(String id) throws IOException;

    boolean delete(String id) throws IOException;
}
