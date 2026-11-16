package ca.yorku.nutrilens.external;

import java.io.IOException;

public interface LLMClient {

    String generate(String prompt)
            throws IOException, InterruptedException;

}
