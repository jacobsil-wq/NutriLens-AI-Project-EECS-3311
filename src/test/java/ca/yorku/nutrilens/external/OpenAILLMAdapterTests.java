
package ca.yorku.nutrilens.external;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class OpenAILLMAdapterTests {

    @Test
    void extractsGeneratedText() throws Exception {

        String response = """
            {
              "output": [
                {
                  "type": "message",
                  "content": [
                    {
                      "type": "output_text",
                      "text": "Citric acid is commonly used to adjust acidity."
                    }
                  ]
                }
              ]
            }
            """;

        String result =
            OpenAILLMAdapter.extractText(response);

        assertEquals(
            "Citric acid is commonly used to adjust acidity.",
            result
        );
    }

    @Test
    void rejectsMissingText() {

        String response = """
            {
              "output": []
            }
            """;

        assertThrows(
            IOException.class,
            () -> OpenAILLMAdapter.extractText(response)
        );
    }
}
