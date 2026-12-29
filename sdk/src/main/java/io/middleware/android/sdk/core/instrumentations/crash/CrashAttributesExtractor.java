package io.middleware.android.sdk.core.instrumentations.crash;

import static io.middleware.android.sdk.utils.Constants.COMPONENT_KEY;
import static io.middleware.android.sdk.utils.Constants.EVENT_TYPE;

import java.io.PrintWriter;
import java.io.StringWriter;

import io.opentelemetry.android.instrumentation.crash.CrashDetails;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.context.Context;
import io.opentelemetry.instrumentation.api.instrumenter.AttributesExtractor;

public class CrashAttributesExtractor implements AttributesExtractor<CrashDetails, Void> {

    @Override
    public void onStart(AttributesBuilder attributes, Context parentContext, CrashDetails middlewareCrashDetails) {
        attributes.put(COMPONENT_KEY, "crash");
        attributes.put(EVENT_TYPE, "error");
        if (middlewareCrashDetails != null) {
            Throwable cause = middlewareCrashDetails.getCause();
            String threadName = middlewareCrashDetails.getThread().getName();
            attributes.put("thread.id", middlewareCrashDetails.getThread().getId());
            attributes.put("thread.name", threadName);
            attributes.put("error.name", threadName);
            // Many exceptions have no message (a bare NullPointerException, for one); the crash
            // must still be reported.
            String message = cause.getMessage();
            if (message != null) {
                attributes.put("exception.message", message);
                attributes.put("error.message", message);
            }
            String stackTrace = stackTraceToString(cause);
            attributes.put("exception.stacktrace", stackTrace);
            attributes.put("error.stack", stackTrace);
            // The thrown exception's class, not the CrashDetails wrapper's.
            attributes.put("exception.type", cause.getClass().getName());
            attributes.put("exception.framework", "android");
            attributes.put("error.type", cause.getClass().getName());
        }
    }

    @Override
    public void onEnd(AttributesBuilder attributes, Context context, CrashDetails middlewareCrashDetails, Void unused, Throwable error) {
    }

    private String stackTraceToString(Throwable throwable) {
        StringWriter sw = new StringWriter(256);
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        pw.flush();
        return sw.toString();
    }
}
