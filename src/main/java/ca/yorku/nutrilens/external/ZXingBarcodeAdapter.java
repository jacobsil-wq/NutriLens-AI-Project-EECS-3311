
package ca.yorku.nutrilens.external;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.imageio.ImageIO;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;

public final class ZXingBarcodeAdapter
        implements BarcodeScanner {

    @Override
    public String scan(Path imagePath) throws IOException {

        Objects.requireNonNull(imagePath, "Image path");

        // Load the image selected by the user.
        BufferedImage image = ImageIO.read(
            imagePath.toFile()
        );

        if (image == null) {
            throw new IOException(
                "Unsupported or unreadable image."
            );
        }

        // Convert the image into a format ZXing can read.
        LuminanceSource source =
            new BufferedImageLuminanceSource(image);

        BinaryBitmap bitmap = new BinaryBitmap(
            new HybridBinarizer(source)
        );

        // Focus on common retail barcode formats.
        Map<DecodeHintType, Object> hints = Map.of(
            DecodeHintType.POSSIBLE_FORMATS,
            List.of(
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A,
                BarcodeFormat.UPC_E,
                BarcodeFormat.ITF,
                BarcodeFormat.CODE_128
            ),
            DecodeHintType.TRY_HARDER,
            Boolean.TRUE
        );

        try {
            MultiFormatReader reader =
                new MultiFormatReader();

            Result result = reader.decode(
                bitmap, hints
            );

            String barcode = result.getText().trim();

            // Our existing product lookup expects
            // a numeric barcode between 8 and 14 digits.
            if (!barcode.matches("\\d{8,14}")) {
                throw new IOException(
                    "The detected barcode is not "
                    + "a supported product barcode."
                );
            }

            return barcode;

        } catch (NotFoundException e) {
            throw new IOException(
                "No readable product barcode found.",
                e
            );
        }
    }
}
