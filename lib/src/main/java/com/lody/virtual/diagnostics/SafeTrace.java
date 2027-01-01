package com.lody.virtual.diagnostics;

/** Never persist messages, filenames, thread names, extras, URLs or intent payloads. */
final class SafeTrace {
    private static String symbol(String value) {
        return value != null && value.matches("[a-zA-Z0-9_.$<>]{1,160}") ? value : "[redacted]";
    }

    static String describe(Throwable error) {
        StringBuilder text = new StringBuilder();
        for (int depth = 0; error != null && depth < 6; depth++, error = error.getCause()) {
            text.append(depth == 0 ? " " : "\ncaused by ").append(symbol(error.getClass().getName()));
            StackTraceElement[] frames = error.getStackTrace();
            for (int i = 0; i < Math.min(10, frames.length); i++) {
                StackTraceElement frame = frames[i];
                text.append("\n  ").append(symbol(frame.getClassName())).append('.')
                        .append(symbol(frame.getMethodName())).append(':').append(frame.getLineNumber());
            }
        }
        return text.toString();
    }

    static String exitReason(int reason) {
        switch (reason) {
            case 1: return "self exit (intent unknown)";
            case 2: return "signal";
            case 3: return "low memory";
            case 4: return "Java crash";
            case 5: return "native crash";
            case 6: return "ANR";
            case 7: return "initialization failure";
            case 8: return "permission change";
            case 9: return "excessive resources";
            case 10: return "user requested";
            case 11: return "user stopped";
            case 12: return "dependency died";
            default: return "other/unknown";
        }
    }
}
