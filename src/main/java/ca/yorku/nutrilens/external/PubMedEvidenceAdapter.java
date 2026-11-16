package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.ResearchCitation;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Retrieves article metadata from NCBI PubMed E-utilities (ESearch + ESummary).
 * No OpenAI key and no paid AI call are required. Titles alone are not evidence
 * that an ingredient is safe, unsafe, or effective.
 *
 * See https://www.ncbi.nlm.nih.gov/books/NBK25499/
 */
public final class PubMedEvidenceAdapter implements IngredientEvidenceSource {

    private static final URI EUTILS = URI.create(
            "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/");

    private final HttpClient client;
    private final ObjectMapper mapper;
    private final URI endpoint;

    public PubMedEvidenceAdapter() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build(), EUTILS);
    }

    // Package-private to allow HTTP integration tests against a local test server.
    PubMedEvidenceAdapter(HttpClient client, URI endpoint) {
        this.client = Objects.requireNonNull(client);
        this.mapper = new ObjectMapper();
        this.endpoint = Objects.requireNonNull(endpoint);
        if (!endpoint.toString().endsWith("/")) {
            throw new IllegalArgumentException("E-utilities endpoint must end in '/'.");
        }
    }

    @Override
    public List<ResearchCitation> search(String ingredient, int limit)
            throws IOException, InterruptedException {

        String term = validatedIngredient(ingredient);
        if (limit < 1 || limit > 5) {
            throw new IllegalArgumentException("Request between 1 and 5 references.");
        }

        // Restrict to matching ingredient text in abstracts/titles and food
        // contexts. Results are leads for review, not verified conclusions.
        String query = "\"" + term + "\"[Title/Abstract] AND "
                + "(food[Title/Abstract] OR additive[Title/Abstract] OR "
                + "nutrition[Title/Abstract] OR dietary[Title/Abstract])";

        String searchJson = get("esearch.fcgi?db=pubmed&retmode=json"
                + "&retmax=" + limit + "&sort=relevance&tool=NutriLensAI"
                + "&term=" + encode(query));

        List<String> pmids = parseIds(searchJson);
        if (pmids.isEmpty()) {
            return List.of();
        }

        String summaryJson = get("esummary.fcgi?db=pubmed&retmode=json"
                + "&tool=NutriLensAI&id=" + String.join(",", pmids));
        return parseCitations(summaryJson, pmids);
    }

    private String get(String relativeUri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(endpoint.resolve(relativeUri))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("User-Agent", "NutriLensAI-StudentProject/0.1")
                .GET()
                .build();
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (java.net.http.HttpTimeoutException e) {
            throw new IOException("PubMed search timed out. Please try later.", e);
        }
        if (response.statusCode() != 200) {
            throw new IOException("PubMed service returned HTTP "
                    + response.statusCode() + ". Please try later.");
        }
        return response.body();
    }

    static List<String> parseIds(String json) throws IOException {
        JsonNode root = new ObjectMapper().readTree(json);
        JsonNode ids = root.path("esearchresult").path("idlist");
        if (!ids.isArray()) {
            throw new IOException("PubMed search returned an unexpected response.");
        }
        List<String> result = new ArrayList<>();
        for (JsonNode value : ids) {
            String id = value.asText("");
            if (id.matches("\\d+")) {
                result.add(id);
            }
        }
        return List.copyOf(result);
    }

    static List<ResearchCitation> parseCitations(String json, List<String> pmids)
            throws IOException {
        JsonNode root = new ObjectMapper().readTree(json).path("result");
        if (!root.isObject()) {
            throw new IOException("PubMed summaries returned an unexpected response.");
        }
        List<ResearchCitation> citations = new ArrayList<>();
        for (String pmid : pmids) {
            if (!pmid.matches("\\d+")) {
                continue;
            }
            JsonNode doc = root.path(pmid);
            if (!doc.isObject()) {
                continue;
            }
            String title = doc.path("title").asText("").strip();
            if (title.isBlank()) {
                continue;
            }
            citations.add(new ResearchCitation(
                    pmid,
                    title,
                    doc.path("fulljournalname").asText("Unknown journal"),
                    doc.path("pubdate").asText("Date unavailable"),
                    "https://pubmed.ncbi.nlm.nih.gov/" + pmid + "/"
            ));
        }
        return List.copyOf(citations);
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static String validatedIngredient(String ingredient) {
        if (ingredient == null || ingredient.isBlank()) {
            throw new IllegalArgumentException("Ingredient cannot be blank.");
        }
        String name = ingredient.strip();
        if (name.length() > 120 ||
                !name.matches("[\\p{L}\\p{N}][\\p{L}\\p{N} ,.'()+/\\-]*")) {
            throw new IllegalArgumentException(
                    "Use an ingredient name (letters/numbers, up to 120 characters).");
        }
        return name;
    }
}
