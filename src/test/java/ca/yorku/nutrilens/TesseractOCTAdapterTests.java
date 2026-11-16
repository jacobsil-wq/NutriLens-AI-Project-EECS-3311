
package ca.yorku.nutrilens;

import ca.yorku.nutrilens.external.TesseractOCRAdapter;
import ca.yorku.nutrilens.model.OCRResult;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.*;

class TesseractOCRAdapterTests {

    @Test
    void extractsNutritionLabelText(@TempDir Path tempDir)
            throws Exception {

        // Step 1: Generate a sample nutrition label image
        BufferedImage image = new BufferedImage(
                1200, 650, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g = image.createGraphics();

        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, 1200, 650);

            g.setColor(Color.BLACK);
            g.setFont(new Font(
                    "SansSerif", Font.BOLD, 52
            ));

            g.drawString("NUTRITION FACTS", 70, 110);
            g.drawString("Calories 250", 70, 210);
            g.drawString("Protein 10 g", 70, 310);
            g.drawString("Carbohydrates 35 g", 70, 410);
            g.drawString("Sodium 120 mg", 70, 510);

        } finally {
            g.dispose();
        }

        Path imagePath = tempDir.resolve("nutrition.png");

        assertTrue(ImageIO.write(
                image, "png", imagePath.toFile()
        ));

        // Step 2: Use the actual Tesseract adapter
        TesseractOCRAdapter adapter =
                new TesseractOCRAdapter();

        OCRResult result = adapter.extractText(imagePath);

        // Step 3: Verify extracted text
        String text = result.rawText()
                .toLowerCase(Locale.ROOT);

        System.out.println("Extracted OCR text:");
        System.out.println(result.rawText());

        System.out.println(
                "OCR confidence: " + result.confidence()
        );

        assertTrue(
                text.contains("nutrition"),
                "Nutrition heading was not detected."
        );

        assertTrue(
                text.contains("protein"),
                "Protein field was not detected."
        );

        // Step 4: Verify confidence
        assertTrue(result.confidence() > 0);
        assertTrue(result.confidence() <= 100);
    }

    @Test
    void rejectsMissingImage(@TempDir Path tempDir) {

        TesseractOCRAdapter adapter =
                new TesseractOCRAdapter();

        Path missing = tempDir.resolve("missing.png");

        assertThrows(
                IOException.class,
                () -> adapter.extractText(missing)
        );
    }
}
