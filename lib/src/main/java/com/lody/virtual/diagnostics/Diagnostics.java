package com.lody.virtual.diagnostics;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/** One bounded, private journal shared by host, server and guest processes. */
public final class Diagnostics {
    private static final int LIMIT = 128 * 1024;
    private static volatile File journal;
    private static volatile File pendingCrash;
    private static volatile String role = "host";
    private Diagnostics() {}

    public static void install(Context context) {
        try {
            File directory = context.getNoBackupFilesDir();
            if (directory == null) return;
            journal = new File(directory, "launch-report.txt");
            pendingCrash = new File(directory, "guest-crash.pending");
            Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
            if (previous != null) {
                Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
                    event("uncaught", error);
                    previous.uncaughtException(thread, error);
                });
            }
        } catch (RuntimeException ignored) {
            Log.w("Diagnostics", "Journal unavailable");
        }
    }

    public static void guestCrash(Throwable error) {
        event("uncaught main exception (host will exit guest)", error);
        // No payload. The launcher can report the failure even after the guest dies.
        try {
            if (pendingCrash != null) pendingCrash.createNewFile();
        } catch (Exception ignored) {
        }
    }

    public static boolean consumeCrashNotice() {
        try {
            return pendingCrash != null && pendingCrash.delete();
        } catch (SecurityException ignored) {
            return false;
        }
    }

    public static void binding(String pkg, String process, int user) {
        role = "guest#" + Integer.toHexString(pkg.hashCode()) + " user=" + user
                + (pkg.equals(process) ? " main" : " secondary");
        event("bind", null);
    }

    // Only use fixed labels and numeric status codes. Guest strings are untrusted.
    public static synchronized void event(String stage, Throwable error) {
        if (journal == null) return;
        try {
            String entry = new Date() + " pid=" + Process.myPid() + " " + role + " " + stage
                    + SafeTrace.describe(error) + "\n";
            byte[] data = entry.getBytes(StandardCharsets.UTF_8);
            try (RandomAccessFile file = new RandomAccessFile(journal, "rw");
                 FileLock lock = file.getChannel().lock()) {
                if (file.length() + data.length > LIMIT) {
                    byte[] tail = new byte[LIMIT / 2];
                    file.seek(file.length() - tail.length);
                    file.readFully(tail);
                    file.setLength(0);
                    file.write(tail);
                }
                file.seek(file.length());
                file.write(data);
            }
        } catch (Throwable ignored) {
            // Diagnostics must never replace a launch error or disrupt a crash handler.
        }
    }

    private static synchronized String history() {
        if (journal == null) return "Journal unavailable";
        try (RandomAccessFile file = new RandomAccessFile(journal, "rw");
             FileLock lock = file.getChannel().lock()) {
            byte[] bytes = new byte[(int) Math.min(LIMIT, file.length())];
            file.readFully(bytes);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return "Cannot read journal";
        }
    }

    public static String report(Context context) {
        StringBuilder report = new StringBuilder("Android ").append(Build.VERSION.RELEASE)
                .append(" API ").append(Build.VERSION.SDK_INT).append(" ABI ")
                .append(java.util.Arrays.toString(Build.SUPPORTED_ABIS)).append('\n');
        if (Build.VERSION.SDK_INT >= 30) {
            report.append("Android exit history (match PID and time, newest first)\n");
            try {
                ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
                for (ApplicationExitInfo exit : manager.getHistoricalProcessExitReasons(context.getPackageName(), 0, 24)) {
                    report.append(new Date(exit.getTimestamp())).append(" pid=").append(exit.getPid())
                            .append(" reason=").append(exit.getReason()).append(" ")
                            .append(SafeTrace.exitReason(exit.getReason()))
                            .append(" status=").append(exit.getStatus()).append('\n');
                }
            } catch (RuntimeException ignored) {
                report.append("Exit history unavailable\n");
            }
        }
        return report.append("\nLaunch events (oldest first)\n").append(history()).toString();
    }
}
