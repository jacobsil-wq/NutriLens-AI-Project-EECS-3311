package ca.yorku.nutrilens.service;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServiceDiagnosticsTests {
    @Test void neverExposesApiKey() {
        var diagnostics = new ServiceDiagnostics();
        var result = diagnostics.inspect(Map.of("OPENAI_API_KEY", "secret-must-not-be-printed", "PATH", ""));
        assertEquals("KEY CONFIGURED", result.get(1).status());
        assertTrue(result.stream().noneMatch(check -> check.toString().contains("secret-must-not-be-printed")));
        assertEquals("NOT FOUND", result.get(2).status());
    }
    @Test void guidesUsersWhenOpenAiIsNotConfigured() {
        var result = new ServiceDiagnostics().inspect(Map.of());
        assertEquals("NOT CONFIGURED", result.get(1).status());
        assertEquals("NOT FOUND", result.get(2).status());
    }
}
