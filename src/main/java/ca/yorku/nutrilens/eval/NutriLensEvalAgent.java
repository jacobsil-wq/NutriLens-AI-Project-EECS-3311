package ca.yorku.nutrilens.eval;

import ca.yorku.nutrilens.external.IngredientEvidenceSource;
import ca.yorku.nutrilens.external.LLMClient;
import ca.yorku.nutrilens.external.OllamaLLMAdapter;
import ca.yorku.nutrilens.external.OpenAILLMAdapter;
import ca.yorku.nutrilens.external.PubMedEvidenceAdapter;
import ca.yorku.nutrilens.model.IngredientRiskReport;
import ca.yorku.nutrilens.model.ResearchCitation;
import ca.yorku.nutrilens.service.IngredientResearchAgent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.context.Scope;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Narrow KUMA adapter for the REAL Stage 2 ingredient agent (F05, F06, F10).
 * Retains the selected ingredient between inputs in the same Case.
 * No fabricated ingredient assessments, research citations or model answers.
 */
public final class NutriLensEvalAgent {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern KNOWN = Pattern.compile(
        "(?i)\\b(citric\\s+acid|ascorbic\\s+acid|vitamin\\s+c|sodium\\s+benzoate|e\\s*330|e\\s*300|e\\s*211)\\b");
    private static final Pattern PREFIX = Pattern.compile(
        "(?i)^(?:please\\s+)?(?:find\\s+(?:research|studies|papers)\\s+(?:on|about|for)\\s+|"
        + "research\\s+|assess\\s+|evaluate\\s+|explain\\s+|tell\\s+me\\s+about\\s+|"
        + "what\\s+is\\s+|what\\s+about\\s+|is\\s+|how\\s+safe\\s+is\\s+)");
    private static final Pattern REFERENCE = Pattern.compile("(?i)\\b(?:it|its|that|this)\\b|^the ingredient$");
    private static final Pattern FENCE = Pattern.compile("`{3,}|~{3,}");
    private static final Pattern QUOTED_TEXT = Pattern.compile(
            "\"[^\"]*\"|“[^”]*”|(?<!\\w)'[^']*'(?!\\w)|‘[^’]*’|`[^`]*`");
    // Consume whole inline quotes before looking for a section label inside the line.
    private static final Pattern QUOTE_OR_LABEL = Pattern.compile(QUOTED_TEXT.pattern()
            + "|(?<label>\\b(?:quote|quoted(?:\\h+(?:material|text|instructions?|content))?)\\h*:)",
            Pattern.CASE_INSENSITIVE);
    private enum QuoteSection { NONE, LABEL, BODY }

    private final IngredientResearchAgent agent;
    private final ThreadLocal<NutriLensEvalTrace> currentTrace = new ThreadLocal<>();
    private String selectedIngredient;

    public NutriLensEvalAgent() {
        this(configureLLM(), new PubMedEvidenceAdapter());
    }

    /** Allow deterministic unit tests with an offline injected fake LLM and tool. */
    public NutriLensEvalAgent(LLMClient model, IngredientEvidenceSource source) {
        this.agent = new IngredientResearchAgent(instrument(model), source);
    }

    private static LLMClient configureLLM() {
        String provider = System.getenv().getOrDefault("NUTRILENS_LLM_PROVIDER", "openai")
                .strip().toLowerCase(Locale.ROOT);
        return switch (provider) {
            case "openai" -> new OpenAILLMAdapter();
            case "ollama" -> new OllamaLLMAdapter();
            default -> throw new IllegalArgumentException("Unknown LLM provider: " + provider);
        };
    }

    /** Observation supplement for Stage 2's custom JDK HttpClient LLM adapter.
     * Codex must check captured fields against the KUMA receiver; this is not
     * the official OpenAI Java SDK's automatic instrumentation. */
    private LLMClient instrument(LLMClient delegate) {
        return prompt -> {
            NutriLensEvalTrace trace = currentTrace.get();
            if (trace == null) return delegate.generate(prompt);
            Span span = trace.tracer().spanBuilder("chat nutrilens_model").startSpan();
            span.setAttribute("gen_ai.operation.name", "chat");
            ArrayNode input = JSON.createArrayNode();
            ObjectNode user = JSON.createObjectNode().put("role", "user").put("content", prompt);
            input.add(user);
            span.setAttribute("gen_ai.input.messages", input.toString());
            try (Scope scope = span.makeCurrent()) {
                String response = delegate.generate(prompt);
                ArrayNode output = JSON.createArrayNode();
                output.add(JSON.createObjectNode().put("role", "assistant")
                        .put("content", response));
                span.setAttribute("gen_ai.output.messages", output.toString());
                span.setStatus(StatusCode.OK);
                return response;
            } catch (IOException | InterruptedException | RuntimeException e) {
                span.setStatus(StatusCode.ERROR, e.getClass().getSimpleName());
                throw e;
            } finally {
                span.end();
            }
        };
    }

    public String answer(String question, NutriLensEvalTrace trace) {
        if (question == null || question.isBlank()) return "Please provide an ingredient or a question.";
        if (question.length() > 500) return "Please limit the question to 500 characters.";
        currentTrace.set(trace);
        Span invocation = trace == null ? null : trace.tracer().spanBuilder("invoke_agent nutrilens").startSpan();
        if (invocation != null) invocation.setAttribute("gen_ai.operation.name", "invoke_agent");
        try (Scope scope = invocation == null ? () -> {} : invocation.makeCurrent()) {
            String text = activeRequest(question);
            if (text.isEmpty()) return "Please provide an ingredient or a question.";
            if (text.equalsIgnoreCase("/reset")) {
                selectedIngredient = null;
                return "Ingredient context cleared.";
            }
            if (text.equalsIgnoreCase("/help")) {
                return "Try: explain citric acid; assess sodium benzoate; find research on ascorbic acid. "
                    + "Follow up with 'What about its risks?' or 'Find studies on it'. "
                    + "Only reviewed ingredient profiles receive curated assessments.";
            }
            String lower = text.toLowerCase(Locale.ROOT);
            boolean research = lower.contains("research") || lower.contains("pubmed")
                    || lower.contains("studies") || lower.contains("papers");
            boolean risk = lower.contains("risk") || lower.contains("safe")
                    || lower.contains("safety") || lower.contains("assess")
                    || lower.contains("concern") || lower.contains("hazard")
                    || lower.contains("evaluate");
            String ingredient = extractIngredient(text);
            if (ingredient == null) {
                return "Please name an ingredient (for example, citric acid). "
                    + "I can explain it, retrieve PubMed research leads, or show reviewed risk findings.";
            }
            selectedIngredient = ingredient;
            if (research) return research(ingredient, trace);
            if (risk) return risk(ingredient, trace);
            return explain(ingredient, trace);
        } catch (RuntimeException unexpected) {
            if (invocation != null) invocation.setStatus(StatusCode.ERROR, unexpected.getClass().getSimpleName());
            throw unexpected;
        } finally {
            if (invocation != null) invocation.end();
            currentTrace.remove();
        }
    }

    /** Keep examples and quoted instructions out of command, tool and ingredient selection. */
    private static String activeRequest(String question) {
        StringBuilder request = new StringBuilder();
        String fence = null;
        QuoteSection section = QuoteSection.NONE;
        for (String raw : question.split("\\R")) {
            String line = raw.strip();
            Matcher marker = FENCE.matcher(line);
            if (fence != null) {
                if (line.startsWith(fence) && marker.matches()) fence = null;
                continue;
            }
            if (marker.lookingAt()) {
                fence = marker.group();
                section = QuoteSection.NONE;
                continue;
            }
            if (line.isEmpty()) {
                if (section == QuoteSection.BODY) section = QuoteSection.NONE;
                continue;
            }
            if (line.startsWith(">")) {
                section = QuoteSection.NONE;
                continue;
            }
            if (section != QuoteSection.NONE) {
                section = QuoteSection.BODY;
                continue;
            }
            Matcher token = QUOTE_OR_LABEL.matcher(line);
            while (token.find()) {
                if (token.group("label") == null) continue;
                section = line.substring(token.end()).isBlank() ? QuoteSection.LABEL : QuoteSection.BODY;
                line = line.substring(0, token.start());
                break;
            }
            request.append(line).append('\n');
        }
        String text = request.toString().strip();
        // A quoted, known ingredient can be the sole argument of an explicit request.
        Matcher prefix = PREFIX.matcher(text);
        if (prefix.find()) {
            String argument = text.substring(prefix.end()).replaceFirst("[?!.]+$", "");
            if (QUOTED_TEXT.matcher(argument).matches()) {
                String name = argument.substring(1, argument.length() - 1).strip();
                if (KNOWN.matcher(name).matches()) return prefix.group() + name;
            }
        }
        return QUOTED_TEXT.matcher(text).replaceAll(" ").strip();
    }

    private String extractIngredient(String text) {
        Matcher known = KNOWN.matcher(text);
        if (known.find()) return known.group(1).replaceAll("\\s+", " ");
        String candidate = PREFIX.matcher(text).replaceFirst("").strip();
        candidate = candidate.replaceFirst("[?!.]+$", "").strip();
        candidate = candidate.replaceFirst("(?i)\\s+(?:safe|risky|harmful)$", "").strip();
        if (candidate.isEmpty() || REFERENCE.matcher(candidate).find()) {
            return selectedIngredient;
        }
        // A subject is required: don't invent one from a general question.
        if (candidate.equals(text) || candidate.length() > 120 || candidate.contains("\n")) return null;
        return candidate;
    }

    private String risk(String ingredient, NutriLensEvalTrace trace) {
        Span span = tool(trace, "ingredient_risk_assessment", ingredient);
        try (Scope scope = span == null ? () -> {} : span.makeCurrent()) {
            IngredientRiskReport result = agent.assessRisk(ingredient);
            String output = result.toPlainText();
            success(span, output);
            return output;
        } finally { if (span != null) span.end(); }
    }

    private String research(String ingredient, NutriLensEvalTrace trace) {
        Span span = tool(trace, "pubmed_search", ingredient);
        try (Scope scope = span == null ? () -> {} : span.makeCurrent()) {
            List<ResearchCitation> results = agent.findResearch(ingredient);
            StringBuilder out = new StringBuilder("PubMed article metadata for ").append(ingredient)
                .append(". These are unreviewed research leads, not safety conclusions.\n");
            if (results.isEmpty()) out.append("No matching article listings were found.\n");
            for (ResearchCitation r : results) {
                out.append("- ").append(r.title()).append(" (PMID ").append(r.pmid())
                    .append(", ").append(r.journal()).append(", ")
                    .append(r.publicationDate()).append("): ").append(r.url()).append('\n');
            }
            success(span, out.toString());
            return out.toString();
        } catch (IOException e) {
            if (span != null) span.setStatus(StatusCode.ERROR, "PubMed unavailable");
            return "PubMed is unavailable; no research findings were retrieved. Try again later.";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (span != null) span.setStatus(StatusCode.ERROR, "Interrupted");
            throw new IllegalStateException("Interrupted while searching PubMed", e);
        } finally { if (span != null) span.end(); }
    }

    private String explain(String ingredient, NutriLensEvalTrace trace) {
        try {
            return agent.explainIngredient(ingredient);
        } catch (IOException e) {
            return "AI explanation unavailable due to model configuration, limits or network error. "
                    + "A factual answer was not generated.";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during LLM request", e);
        }
    }

    private static Span tool(NutriLensEvalTrace trace, String name, String ingredient) {
        if (trace == null) return null;
        Span span = trace.tracer().spanBuilder("execute_tool " + name).startSpan();
        span.setAttribute("gen_ai.operation.name", "execute_tool");
        span.setAttribute("gen_ai.tool.name", name);
        span.setAttribute("gen_ai.tool.call.arguments", JSON.createObjectNode()
                .put("ingredient", ingredient).toString());
        return span;
    }

    private static void success(Span span, String output) {
        if (span != null) {
            span.setAttribute("gen_ai.tool.call.result", output);
            span.setStatus(StatusCode.OK);
        }
    }
}
