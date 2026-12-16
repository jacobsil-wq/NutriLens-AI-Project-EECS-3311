package ca.yorku.nutrilens.eval;

import com.fasterxml.jackson.databind.JsonNode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import java.time.Duration;
import java.util.Collection;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/** Per-input OTLP exporter. Successful export does NOT mean complete capture. */
final class NutriLensEvalTrace implements AutoCloseable {
    private final CheckedExporter exporter;
    private final SdkTracerProvider provider;
    private final OpenTelemetrySdk telemetry;

    private NutriLensEvalTrace(CheckedExporter exporter) {
        this.exporter = exporter;
        provider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(exporter)).build();
        telemetry = OpenTelemetrySdk.builder().setTracerProvider(provider).build();
    }

    static NutriLensEvalTrace fromSettings(JsonNode settings) {
        String endpoint = settings.path("OTEL_EXPORTER_OTLP_TRACES_ENDPOINT").asText("");
        String protocol = settings.path("OTEL_EXPORTER_OTLP_TRACES_PROTOCOL").asText("");
        String header = settings.path("OTEL_EXPORTER_OTLP_TRACES_HEADERS").asText("");
        if (!protocol.equals("http/protobuf") || !header.startsWith("Authorization=Bearer ")
                || endpoint.isBlank()) {
            throw new IllegalArgumentException("Missing or invalid per-input KUMA OTLP settings");
        }
        SpanExporter original = OtlpHttpSpanExporter.builder().setEndpoint(endpoint)
                .addHeader("Authorization", header.substring("Authorization=".length()))
                .setTimeout(Duration.ofSeconds(3)).build();
        return new NutriLensEvalTrace(new CheckedExporter(original));
    }

    Tracer tracer() {
        return telemetry.getTracer("ca.yorku.nutrilens.eval");
    }

    boolean exportConfirmed() {
        boolean flushed = provider.forceFlush().join(4, TimeUnit.SECONDS).isSuccess();
        boolean delivered = !exporter.exports.isEmpty()
                && CompletableResultCode.ofAll(exporter.exports).join(4, TimeUnit.SECONDS).isSuccess();
        return flushed && delivered;
    }

    @Override public void close() {
        provider.close();
    }

    private static final class CheckedExporter implements SpanExporter {
        private final SpanExporter inner;
        private final Collection<CompletableResultCode> exports = new ConcurrentLinkedQueue<>();
        CheckedExporter(SpanExporter inner) { this.inner = inner; }
        @Override public CompletableResultCode export(Collection<SpanData> spans) {
            CompletableResultCode result = inner.export(spans);
            exports.add(result);
            return result;
        }
        @Override public CompletableResultCode flush() { return inner.flush(); }
        @Override public CompletableResultCode shutdown() { return inner.shutdown(); }
    }
}
