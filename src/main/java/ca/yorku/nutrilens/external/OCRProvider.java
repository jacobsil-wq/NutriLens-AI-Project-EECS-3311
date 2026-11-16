package ca.yorku.nutrilens.external;

import java.io.IOException;
import java.nio.file.Path;

import ca.yorku.nutrilens.model.OCRResult;

public interface OCRProvider {

    OCRResult extractText(Path imagePath)
            throws IOException, InterruptedException;
}
