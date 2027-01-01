package com.lody.virtual.server.pm;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermission;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class PrivateApkTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test public void copiedCodeIsReadOnlyAndCanBeUpdated() throws Exception {
        File source = tmp.newFile();
        File clone = new File(tmp.newFolder(), "split.apk");
        for (byte version : new byte[]{1, 2}) {
            Files.write(source.toPath(), new byte[]{version});
            PrivateApk.copy(source, clone);
            assertArrayEquals(new byte[]{version}, Files.readAllBytes(clone.toPath()));
            assertFalse(Files.getPosixFilePermissions(clone.toPath()).contains(PosixFilePermission.OWNER_WRITE));
            assertTrue(Files.getPosixFilePermissions(source.toPath()).contains(PosixFilePermission.OWNER_WRITE));
        }
    }

    @Test public void failedCopyLeavesOldFileAndSiblingDataAlone() throws Exception {
        File clone = tmp.newFile("base.apk");
        Files.write(clone.toPath(), new byte[]{7});
        try {
            PrivateApk.copy(new File(tmp.getRoot(), "missing"), clone);
            fail();
        } catch (IOException expected) {
            assertArrayEquals(new byte[]{7}, Files.readAllBytes(clone.toPath()));
        }
        File other = tmp.newFolder();
        File link = new File(other, "base.apk");
        Files.createSymbolicLink(link.toPath(), clone.toPath());
        assertFalse(PrivateApk.protectExisting(other, link.getPath()));
        assertFalse(PrivateApk.protectExisting(other, clone.getPath()));
        assertTrue(PrivateApk.protectExisting(tmp.getRoot(), clone.getPath()));
    }
}
