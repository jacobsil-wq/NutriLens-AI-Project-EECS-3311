
package ca.yorku.nutrilens.repository;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import ca.yorku.nutrilens.model.ProductAnalysis;

public final class JsonAnalysisRepository implements AnalysisRepository {

    private final Path file;
    private final ObjectMapper mapper = new ObjectMapper();

    // Default location for saved analyses
    public JsonAnalysisRepository() {
        this(Path.of(
                System.getProperty("user.home"),
                ".nutrilens",
                "analyses.json"
        ));
    }

    public JsonAnalysisRepository(Path file) {
        this.file = Objects.requireNonNull(file).toAbsolutePath();
    }

    // Save a new analysis
    @Override
    public synchronized String save(ProductAnalysis analysis)
            throws IOException {

        Objects.requireNonNull(analysis);

        List<SavedAnalysis> analyses = readAll();

        String id = UUID.randomUUID().toString();

        SavedAnalysis saved = new SavedAnalysis(
                id,
                Instant.now().toString(),
                analysis
        );

        analyses.add(saved);
        writeAll(analyses);

        return id;
    }

    // Return all saved analyses
    @Override
    public synchronized List<SavedAnalysis> list()
            throws IOException {

        return List.copyOf(readAll());
    }

    // Find a saved analysis by its unique ID
    @Override
    public synchronized Optional<SavedAnalysis> findById(String id)
            throws IOException {

        return readAll().stream()
                .filter(a -> a.id().equals(id))
                .findFirst();
    }

    // Delete a saved analysis
    @Override
    public synchronized boolean delete(String id)
            throws IOException {

        List<SavedAnalysis> analyses = readAll();

        boolean removed = analyses.removeIf(
                a -> a.id().equals(id)
        );

        if (removed) {
            writeAll(analyses);
        }

        return removed;
    }

    // Read saved analyses from the JSON file
    private List<SavedAnalysis> readAll() throws IOException {

        if (Files.notExists(file)) {
            return new ArrayList<>();
        }

        return new ArrayList<>(
                mapper.readValue(
                        file.toFile(),
                        new TypeReference<List<SavedAnalysis>>() {}
                )
        );
    }

    // Write analyses safely to disk
    private void writeAll(List<SavedAnalysis> analyses)
            throws IOException {

        Files.createDirectories(file.getParent());

        Path temp = Files.createTempFile(
                file.getParent(), "analyses-", ".tmp"
        );

        try {
            mapper.writerWithDefaultPrettyPrinter()
                    .writeValue(temp.toFile(), analyses);

            try {
                Files.move(temp, file,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file,
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
