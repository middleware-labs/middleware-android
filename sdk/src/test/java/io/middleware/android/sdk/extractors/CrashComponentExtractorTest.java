package io.middleware.android.sdk.extractors;

import static io.middleware.android.sdk.utils.Constants.COMPONENT_CRASH;
import static io.middleware.android.sdk.utils.Constants.COMPONENT_ERROR;
import static io.middleware.android.sdk.utils.Constants.COMPONENT_KEY;
import static io.middleware.android.sdk.utils.Constants.EVENT_TYPE;
import static io.opentelemetry.api.common.AttributeKey.stringKey;
import static io.opentelemetry.sdk.testing.assertj.OpenTelemetryAssertions.assertThat;

import org.junit.jupiter.api.Test;

import io.middleware.android.sdk.core.instrumentations.crash.CrashAttributesExtractor;
import io.opentelemetry.android.instrumentation.crash.CrashDetails;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributesBuilder;

public class CrashComponentExtractorTest {
    @Test
    void shouldSetCrashComponent() {
        CrashAttributesExtractor crashComponentExtractor = new CrashAttributesExtractor();
        AttributesBuilder attributesBuilder = Attributes.builder();
        crashComponentExtractor.onStart(attributesBuilder, null, null);
        assertThat(attributesBuilder.build())
                .hasSize(2)
                .containsEntry(COMPONENT_KEY, COMPONENT_CRASH);
        assertThat(attributesBuilder.build())
                .hasSize(2)
                .containsEntry(EVENT_TYPE, COMPONENT_ERROR);
    }

    @Test
    void reportsTheThrownExceptionClassAsTheType() {
        CrashDetails crash = CrashDetails.create(new Thread("worker"), new IllegalStateException("boom"));
        AttributesBuilder attributesBuilder = Attributes.builder();
        new CrashAttributesExtractor().onStart(attributesBuilder, null, crash);
        assertThat(attributesBuilder.build())
                .containsEntry(stringKey("exception.type"), "java.lang.IllegalStateException")
                .containsEntry(stringKey("error.type"), "java.lang.IllegalStateException")
                .containsEntry(stringKey("exception.message"), "boom")
                .containsEntry(stringKey("error.message"), "boom")
                .containsEntry(stringKey("thread.name"), "worker");
    }

    @Test
    void reportsACrashWhoseExceptionHasNoMessage() {
        CrashDetails crash = CrashDetails.create(new Thread("main"), new NullPointerException());
        AttributesBuilder attributesBuilder = Attributes.builder();
        new CrashAttributesExtractor().onStart(attributesBuilder, null, crash);
        Attributes attributes = attributesBuilder.build();
        assertThat(attributes)
                .containsEntry(stringKey("exception.type"), "java.lang.NullPointerException")
                .containsKey(stringKey("exception.stacktrace"));
        assertThat(attributes.get(stringKey("exception.message"))).isNull();
        assertThat(attributes.get(stringKey("error.message"))).isNull();
    }
}
