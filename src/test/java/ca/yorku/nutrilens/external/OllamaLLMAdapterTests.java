package ca.yorku.nutrilens.external;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OllamaLLMAdapterTests {
    @Test void parsesLocalNonStreamingResponse() throws Exception {
        String body = """
          {"model":"llama3.2", "response":"Citric acid can be an acidity regulator.", "done":true}
          """;
        assertEquals("Citric acid can be an acidity regulator.", OllamaLLMAdapter.extractText(body));
    }
    @Test void refusesEmptyResponse() {
        assertThrows(IOException.class, () -> OllamaLLMAdapter.extractText("{\"response\":\"\"}"));
    }
}
