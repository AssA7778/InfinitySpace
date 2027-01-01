package com.lody.virtual.server.pm;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/** Publish complete, read-only code files without modifying the source APK. */
final class PrivateApk {
    static void copy(File source, File target) throws IOException {
        File temp = File.createTempFile("install-", ".tmp", target.getParentFile());
        try {
            try (FileInputStream in = new FileInputStream(source);
                 FileOutputStream out = new FileOutputStream(temp)) {
                // Android 14 DCL: mark read-only before writing via the open descriptor.
                if (!temp.setReadOnly()) throw new IOException("Cannot protect APK");
                byte[] buffer = new byte[65536];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            }
            if (!temp.renameTo(target)) throw new IOException("Cannot publish APK");
        } finally {
            temp.delete();
        }
    }

    static boolean protectExisting(File directory, String path) throws IOException {
        if (path == null || !path.endsWith(".apk")) return false;
        File file = new File(path);
        if (!directory.equals(file.getParentFile()) || !file.isFile()) return false;
        File expected = new File(directory.getCanonicalFile(), file.getName());
        return expected.equals(file.getCanonicalFile()) && file.setReadOnly();
    }
}
