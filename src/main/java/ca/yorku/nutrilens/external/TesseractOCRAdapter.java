package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.OCRResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Multi-pass OCR adapter. PSM 3, 4 and 6 are considered when the first pass is
 * incomplete. Whichever pass returns the most plausible nutrition-label text
 * is returned for user verification; no nutrient is silently guessed.
 */
public final class TesseractOCRAdapter implements OCRProvider {
    private final String executable;

    public TesseractOCRAdapter() {
        this(System.getenv().getOrDefault("TESSERACT_PATH", "tesseract"));
    }

    /** Injectable binary path permits deterministic local tests without touching PATH. */
    public TesseractOCRAdapter(String executable) {
        if (executable == null || executable.isBlank())
            throw new IllegalArgumentException("Tesseract executable must not be blank.");
        this.executable = executable;
    }

    @Override
    public OCRResult extractText(Path imagePath) throws IOException, InterruptedException {
        if (imagePath == null || !Files.isRegularFile(imagePath) || !Files.isReadable(imagePath))
            throw new IOException("Image file cannot be read.");

        OCRResult best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        IOException lastError = null;
        for (int mode : new int[]{3, 4, 6}) {
            OCRResult candidate;
            try {
                candidate = runPass(imagePath, mode);
            } catch (IOException e) {
                lastError = e;
                continue;
            }
            double quality = scoreCandidate(candidate);
            if (best == null || quality > bestScore) {
                best = candidate;
                bestScore = quality;
            }
            // A strong first pass needs no costly alternative processing.
            if (mode == 3 && candidate.confidence() >= 88 && keywordHits(candidate.rawText()) >= 6)
                break;
        }
        if (best == null) throw lastError == null
                ? new IOException("Tesseract did not return a readable label.") : lastError;
        return best;
    }

    private OCRResult runPass(Path image, int mode) throws IOException, InterruptedException {
        Path text = Files.createTempFile("nutrilens-ocr-", ".tsv");
        Path error = Files.createTempFile("nutrilens-ocr-error-", ".txt");
        try {
            ProcessBuilder builder = new ProcessBuilder(executable, image.toAbsolutePath().toString(),
                    "stdout", "--psm", Integer.toString(mode), "tsv");
            builder.redirectOutput(text.toFile());
            builder.redirectError(error.toFile());
            Process process;
            try {
                process = builder.start();
            } catch (IOException e) {
                throw new IOException("Tesseract executable unavailable. Activate nutrilens-ocr "
                    + "or set TESSERACT_PATH. " + e.getMessage(), e);
            }
            boolean completed;
            try {
                completed = process.waitFor(45, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                process.destroyForcibly();
                Thread.currentThread().interrupt();
                throw e;
            }
            if (!completed) {
                process.destroyForcibly();
                throw new IOException("OCR operation timed out (PSM " + mode + ").");
            }
            if (process.exitValue() != 0) {
                String detail = Files.readString(error).strip();
                if (detail.length() > 220) detail = detail.substring(0, 220);
                throw new IOException("Tesseract failed (PSM " + mode + "): " + detail);
            }
            return parseTsv(Files.readAllLines(text));
        } finally {
            Files.deleteIfExists(text);
            Files.deleteIfExists(error);
        }
    }

    private static double scoreCandidate(OCRResult candidate) {
        String raw = candidate.rawText();
        if (raw.isBlank()) return -1;
        // Prefer readable line coverage; average confidence by itself can
        // reward a cropped scan that detects only two easy words.
        return keywordHits(raw) * 16 + candidate.confidence() * .65
                + Math.min(500, raw.length()) * .012;
    }

    static int keywordHits(String rawText) {
        String text = Objects.requireNonNull(rawText).toLowerCase(Locale.ROOT);
        int count = 0;
        for (String term : new String[]{"serving", "calories", "protein", "fat", "lipides",
                "carbohydrate", "glucides", "sodium", "fibre", "fiber", "sugar", "sucres"}) {
            if (text.contains(term)) count++;
        }
        return count;
    }

    static OCRResult parseTsv(List<String> lines) {
        StringBuilder text = new StringBuilder();
        double confidenceTotal = 0;
        int count = 0;
        String previousLine = "";
        for (String row : lines) {
            String[] columns = row.split("\\t", 12);
            if (columns.length < 12 || !columns[0].equals("5")) continue;
            String word = columns[11].strip();
            if (word.isBlank()) continue;
            String lineId = columns[1] + ":" + columns[2] + ":" + columns[3] + ":" + columns[4];
            if (!lineId.equals(previousLine)) {
                if (!text.isEmpty()) text.append('\n');
                previousLine = lineId;
            } else text.append(' ');
            text.append(word);
            try {
                double confidence = Double.parseDouble(columns[10]);
                if (confidence >= 0 && confidence <= 100) {
                    confidenceTotal += confidence;
                    count++;
                }
            } catch (NumberFormatException ignored) { }
        }
        return new OCRResult(text.toString(), count == 0 ? 0 : confidenceTotal / count);
    }
}
