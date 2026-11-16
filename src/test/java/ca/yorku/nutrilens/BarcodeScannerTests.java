
package ca.yorku.nutrilens;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import ca.yorku.nutrilens.external.BarcodeScanner;
import ca.yorku.nutrilens.external.ZXingBarcodeAdapter;

class BarcodeScannerTests {

    @TempDir
    Path tempDir;

    private final BarcodeScanner scanner =
        new ZXingBarcodeAdapter();

    @Test
    void recognizesEAN13Barcode() throws Exception {

        String expected = "5901234123457";

        // Generate a barcode image for testing.
        BitMatrix matrix = new MultiFormatWriter()
            .encode(
                expected,
                BarcodeFormat.EAN_13,
                420,
                160
            );

        BufferedImage image = new BufferedImage(
            matrix.getWidth(),
            matrix.getHeight(),
            BufferedImage.TYPE_INT_RGB
        );

        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {

                image.setRGB(
                    x, y,
                    matrix.get(x, y)
                        ? 0xFF000000
                        : 0xFFFFFFFF
                );
            }
        }

        Path file = tempDir.resolve("barcode.png");

        ImageIO.write(image, "png", file.toFile());

        String detected = scanner.scan(file);

        assertEquals(expected, detected);
    }

    @Test
    void rejectsImagesWithoutBarcodes() throws Exception {

        BufferedImage blank = new BufferedImage(
            200, 100,
            BufferedImage.TYPE_INT_RGB
        );

        for (int y = 0; y < blank.getHeight(); y++) {
            for (int x = 0; x < blank.getWidth(); x++) {
                blank.setRGB(x, y, 0xFFFFFFFF);
            }
        }

        Path file = tempDir.resolve("blank.png");

        ImageIO.write(blank, "png", file.toFile());

        assertThrows(
            IOException.class,
            () -> scanner.scan(file)
        );
    }
}
