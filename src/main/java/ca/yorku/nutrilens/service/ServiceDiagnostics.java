package ca.yorku.nutrilens.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Local configuration diagnostics; never print secret values or make paid calls. */
public final class ServiceDiagnostics {
    public record Check(String service, String status, String guidance) {}

    public List<Check> inspect() { return inspect(System.getenv()); }

    /** Public pure entry point makes diagnostics testable without real credentials. */
    public List<Check> inspect(Map<String, String> env) {
        List<Check> checks = new ArrayList<>();
        String provider = env.getOrDefault("NUTRILENS_LLM_PROVIDER", "openai");
        checks.add(new Check("LLM provider", provider.equalsIgnoreCase("ollama") ? "LOCAL OLLAMA SELECTED" : "OPENAI SELECTED",
            "For free local inference, explicitly set NUTRILENS_LLM_PROVIDER=ollama and install/start a local model."));
        String secret = env.get("OPENAI_API_KEY");
        checks.add(secret != null && !secret.isBlank()
            ? new Check("OpenAI API", "KEY CONFIGURED", "A live call may still fail due to credits, model access or rate limits.")
            : new Check("OpenAI API", "NOT CONFIGURED", "Set OPENAI_API_KEY in the terminal before starting the application."));
        String command = env.getOrDefault("TESSERACT_PATH", "tesseract");
        boolean found = hasExecutable(command, env.getOrDefault("PATH", ""));
        checks.add(found
            ? new Check("Tesseract OCR", "AVAILABLE", "Executable found; image quality still affects recognition.")
            : new Check("Tesseract OCR", "NOT FOUND", "Activate nutrilens-ocr or set TESSERACT_PATH to its executable location."));
        checks.add(new Check("Barcode recognition", "LOCAL", "ZXing runs locally without an API key."));
        checks.add(new Check("Open Food Facts / PubMed", "NETWORK REQUIRED", "Lookups require internet access; these services are not contacted by this check."));
        return List.copyOf(checks);
    }

    private static boolean hasExecutable(String command, String path) {
        if (command == null || command.isBlank()) return false;
        try {
            if (command.contains("/") || command.contains("\\"))
                return Files.isExecutable(Path.of(command));
            for (String segment : path.split(java.util.regex.Pattern.quote(java.io.File.pathSeparator))) {
                if (segment.isBlank()) continue;
                if (Files.isExecutable(Path.of(segment, command))) return true;
            }
        } catch (RuntimeException ignored) { return false; }
        return false;
    }

    public String toPlainText() {
        StringBuilder b = new StringBuilder("NUTRILENS · LOCAL CONFIGURATION\n");
        for (Check c : inspect()) b.append(c.service()).append(": ").append(c.status())
            .append("\n   ").append(c.guidance()).append("\n");
        return b.append("No API key or password is displayed.\n").toString();
    }
}
