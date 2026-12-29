package io.middleware.android.sdk.core.instrumentations.crash;

import static io.opentelemetry.api.common.AttributeKey.stringKey;
import static io.opentelemetry.sdk.testing.assertj.OpenTelemetryAssertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import io.opentelemetry.android.instrumentation.crash.CrashDetails;
import io.opentelemetry.context.Context;
import io.opentelemetry.instrumentation.api.instrumenter.Instrumenter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;

class CrashReportingExceptionHandlerTest {
    private Thread.UncaughtExceptionHandler previousDefaultHandler;

    @BeforeEach
    void saveDefaultHandler() {
        previousDefaultHandler = Thread.getDefaultUncaughtExceptionHandler();
    }

    @AfterEach
    void restoreDefaultHandler() {
        Thread.setDefaultUncaughtExceptionHandler(previousDefaultHandler);
    }

    @Test
    void reportsACrashWithoutAMessageAndRunsTheAppsHandler() {
        InMemorySpanExporter spans = InMemorySpanExporter.create();
        OpenTelemetrySdk openTelemetry = OpenTelemetrySdk.builder()
                .setTracerProvider(SdkTracerProvider.builder()
                        .addSpanProcessor(SimpleSpanProcessor.create(spans))
                        .build())
                .build();
        Thread.UncaughtExceptionHandler appHandler = mock(Thread.UncaughtExceptionHandler.class);
        Thread.setDefaultUncaughtExceptionHandler(appHandler);
        new CrashReporter(Collections.emptyList()).install(openTelemetry);

        Thread crashed = new Thread("main");
        NullPointerException crash = new NullPointerException();
        Thread.getDefaultUncaughtExceptionHandler().uncaughtException(crashed, crash);

        List<SpanData> exported = spans.getFinishedSpanItems();
        assertThat(exported).hasSize(1);
        assertThat(exported.get(0).getAttributes())
                .containsEntry(stringKey("exception.type"), "java.lang.NullPointerException")
                .containsEntry(stringKey("component"), "crash");
        verify(appHandler).uncaughtException(crashed, crash);
    }

    @Test
    @SuppressWarnings("unchecked")
    void runsTheAppsHandlerWhenReportingFails() {
        Instrumenter<CrashDetails, Void> failingSender = mock(Instrumenter.class);
        when(failingSender.start(any(Context.class), any(CrashDetails.class)))
                .thenThrow(new IllegalStateException("extractor failed"));
        Thread.UncaughtExceptionHandler appHandler = mock(Thread.UncaughtExceptionHandler.class);
        CrashReportingExceptionHandler handler = new CrashReportingExceptionHandler(
                failingSender, SdkTracerProvider.builder().build(), appHandler);

        Thread crashed = new Thread("main");
        RuntimeException crash = new RuntimeException("app crash");
        handler.uncaughtException(crashed, crash);

        verify(appHandler).uncaughtException(crashed, crash);
    }
}
