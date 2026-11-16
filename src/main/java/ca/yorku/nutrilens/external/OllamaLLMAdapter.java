package ca.yorku.nutrilens.external;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Optional local-LLM adapter. The application never sends product details to
 * a remote provider when NUTRILENS_LLM_PROVIDER=ollama is selected.
 * Ollama must be installed and its model downloaded by the user separately.
 */
public final class OllamaLLMAdapter implements LLMClient {
    private static final URI URL = URI.create("http://127.0.0.1:11434/api/generate");
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String model;

    public OllamaLLMAdapter() {
        String configured = System.getenv("OLLAMA_MODEL");
        model = configured == null || configured.isBlank() ? "llama3.2" : configured.strip();
    }

    @Override
    public String generate(String prompt) throws IOException, InterruptedException {
        if (prompt == null || prompt.isBlank())
            throw new IllegalArgumentException("AI prompt cannot be empty.");
        ObjectNode body = mapper.createObjectNode();
        body.put("model", model);
        body.put("prompt", "You are NutriLens AI. Explain packaged-food information clearly. "
                + "Do not invent studies, diagnose conditions, or claim to have retrieved evidence "
                + "not included in the prompt. Distinguish uncertainty from established facts.\n\n" + prompt);
        body.put("stream", false);
        ObjectNode options = body.putObject("options");
        options.put("num_predict", 500);
        HttpRequest request = HttpRequest.newBuilder(URL)
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (java.net.ConnectException e) {
            throw new IOException("Local Ollama server is not running. Start Ollama and pull the chosen model.", e);
        }
        if (response.statusCode() != 200)
            throw new IOException("Local Ollama returned HTTP " + response.statusCode()
                    + ". Check that the model '" + model + "' is installed.");
        return extractText(response.body());
    }

    public static String extractText(String json) throws IOException {
        JsonNode response = new ObjectMapper().readTree(json);
        String text = response.path("response").asText("").strip();
        if (text.isBlank()) throw new IOException("Local LLM response contained no text.");
        return text;
    }
}
