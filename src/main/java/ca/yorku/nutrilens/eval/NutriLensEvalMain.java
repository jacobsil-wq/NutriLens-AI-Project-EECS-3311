package ca.yorku.nutrilens.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/** One JVM, one agent session per official KUMA Case; JSON lines only on stdout. */
public final class NutriLensEvalMain {
    private NutriLensEvalMain() { }

    public static void main(String[] args) {
        if (args.length != 1 || !"--eval-session".equals(args[0])) {
            System.err.println("Usage: java -jar my-agent.jar --eval-session");
            System.exit(2);
        }
        ObjectMapper mapper = new ObjectMapper();
        // The real Stage 2 agent and its selected-ingredient context persist until EOF.
        NutriLensEvalAgent agent = new NutriLensEvalAgent();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                     System.in, StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(System.out, true, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                JsonNode request = mapper.readTree(line);
                String id = request.path("id").asText("");
                if (id.isBlank() || !request.path("input").isTextual() ||
                        !request.path("otlp").isObject()) {
                    throw new IllegalArgumentException("Invalid KUMA Input envelope");
                }
                String answer;
                boolean exported;
                try (NutriLensEvalTrace trace = NutriLensEvalTrace.fromSettings(request.get("otlp"))) {
                    answer = agent.answer(request.get("input").asText(), trace);
                    exported = trace.exportConfirmed();
                }
                ObjectNode response = mapper.createObjectNode()
                        .put("id", id).put("output", answer)
                        .put("telemetry_export_ok", exported);
                out.println(mapper.writeValueAsString(response));
                if (out.checkError()) throw new IllegalStateException("Output pipe closed");
            }
        } catch (Exception error) {
            // Never print the whole request, OTLP bearer token, model prompt or API key.
            System.err.println("KUMA session failed: " + error.getClass().getSimpleName());
            System.exit(1);
        }
    }
}
