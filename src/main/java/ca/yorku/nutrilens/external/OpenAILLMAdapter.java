
package ca.yorku.nutrilens.external;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public final class OpenAILLMAdapter implements LLMClient {

    private static final String API_URL =
        "https://api.openai.com/v1/responses";

    private final HttpClient client;
    private final ObjectMapper mapper;
    private final String apiKey;
    private final String model;

    public OpenAILLMAdapter() {

        this.client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

        this.mapper = new ObjectMapper();

        // Never hardcode your API key in Java files.
        this.apiKey = System.getenv("OPENAI_API_KEY");

        String configuredModel =
            System.getenv("OPENAI_MODEL");

        this.model = configuredModel == null
                || configuredModel.isBlank()
            ? "gpt-4.1-mini"
            : configuredModel;
    }

    @Override
    public String generate(String prompt)
            throws IOException, InterruptedException {

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                "AI prompt cannot be empty."
            );
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new IOException(
                "OPENAI_API_KEY is not configured."
            );
        }

        // Construct the API request as JSON.
        ObjectNode body = mapper.createObjectNode();

        body.put("model", model);

        body.put(
            "instructions",
            """
            You are NutriLens AI, an educational
            assistant for understanding packaged
            food ingredients and nutrition.

            Explain information clearly and accurately.
            Distinguish evidence from uncertainty.
            Do not invent scientific references.
            Do not make medical diagnoses.
            If evidence has not been supplied,
            do not claim you researched sources.
            """
        );

        body.put("input", prompt);
        body.put("max_output_tokens", 500);
        body.put("store", false);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(API_URL))
            .timeout(Duration.ofSeconds(60))
            .header(
                "Authorization",
                "Bearer " + apiKey
            )
            .header(
                "Content-Type",
                "application/json"
            )
            .POST(
                HttpRequest.BodyPublishers.ofString(
                    mapper.writeValueAsString(body),
                    StandardCharsets.UTF_8
                )
            )
            .build();

        HttpResponse<String> response = client.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(explainApiError(response.statusCode(), response.body()));
        }

        return extractText(response.body());
    }

    /** Human-friendly, credential-safe API errors. Rate limiting and quota are different. */
    static String explainApiError(int status, String responseJson) {
        String code = "";
        try {
            JsonNode error = new ObjectMapper().readTree(responseJson).path("error");
            code = error.path("code").asText("");
        } catch (Exception ignored) { }
        if (status == 429) {
            if ("insufficient_quota".equals(code))
                return "OpenAI API credits or project spending limit exhausted (HTTP 429). "
                    + "Check the API billing dashboard; ChatGPT subscriptions do not include API credits.";
            return "OpenAI rate or usage limit reached (HTTP 429). "
                + "Check API project limits; retry later if requests are being throttled.";
        }
        if (status == 401) return "OpenAI API key was rejected (HTTP 401). Check the project key.";
        if (status == 403) return "OpenAI project or model access is forbidden (HTTP 403).";
        if (status == 400) return "OpenAI rejected the request (HTTP 400). Verify the configured model.";
        if (status >= 500) return "OpenAI service is temporarily unavailable (HTTP " + status + ").";
        return "OpenAI request failed (HTTP " + status + ").";
    }

    /**
     * Extract assistant text from a Responses API result.
     */
    static String extractText(String json)
            throws IOException {

        JsonNode root = new ObjectMapper()
            .readTree(json);

        StringBuilder answer = new StringBuilder();

        for (JsonNode item : root.path("output")) {

            for (JsonNode content
                    : item.path("content")) {

                if ("output_text".equals(
                        content.path("type").asText())) {

                    String text = content
                        .path("text")
                        .asText("")
                        .trim();

                    if (!text.isBlank()) {

                        if (!answer.isEmpty()) {
                            answer.append("\n");
                        }

                        answer.append(text);
                    }
                }
            }
        }

        if (answer.isEmpty()) {
            throw new IOException(
                "AI response contained no readable text."
            );
        }

        return answer.toString();
    }
}
