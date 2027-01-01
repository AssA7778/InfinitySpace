package com.lody.virtual.diagnostics;

import org.junit.Test;
import static org.junit.Assert.*;

public class SafeTraceTest {
    @Test public void retainsCauseWithoutPayloads() {
        Throwable cause = new UnsatisfiedLinkError("password=secret token=abc123");
        cause.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("guest.Start", "onCreate", "/private/token", 42),
                new StackTraceElement("Authorization: Bearer abc123", "token=abc123", null, 2)});
        Throwable error = new IllegalStateException("https://user:pass@example.com", cause);
        String report = SafeTrace.describe(error);
        assertTrue(report.contains("caused by java.lang.UnsatisfiedLinkError"));
        assertTrue(report.contains("guest.Start.onCreate:42"));
        for (String secret : new String[]{"abc123", "example.com", "secret", "/private", "Bearer"}) {
            assertFalse(report.contains(secret));
        }
    }

    @Test public void cyclicCauseTerminates() {
        Throwable a = new Exception(), b = new Exception(a);
        a.initCause(b);
        assertEquals(6, SafeTrace.describe(a).split("caused by").length);
    }

    @Test public void exitsHaveDistinctMeanings() {
        assertTrue(SafeTrace.exitReason(1).contains("intent unknown"));
        assertEquals("Java crash", SafeTrace.exitReason(4));
        assertEquals("native crash", SafeTrace.exitReason(5));
        assertEquals("initialization failure", SafeTrace.exitReason(7));
    }
}
