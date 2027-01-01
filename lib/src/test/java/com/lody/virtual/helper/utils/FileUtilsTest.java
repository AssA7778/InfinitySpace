package com.lody.virtual.helper.utils;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.*;

public class FileUtilsTest {
    @Rule public TemporaryFolder root = new TemporaryFolder();

    @Test public void deletingCloneOnlyUnlinksSharedLibrariesAndSiblingData() throws Exception {
        File clone = root.newFolder("user", "1", "sample");
        File sibling = root.newFolder("user", "0", "sample");
        File libraries = root.newFolder("app", "sample", "lib");
        Path library = Files.createFile(libraries.toPath().resolve("libsample.so"));
        Path marker = Files.createFile(sibling.toPath().resolve("marker"));
        Files.createFile(clone.toPath().resolve("private"));
        Files.createSymbolicLink(clone.toPath().resolve("lib"), libraries.toPath());
        Files.createSymbolicLink(clone.toPath().resolve("other"), sibling.toPath());

        assertTrue(FileUtils.deleteDir(clone));
        assertFalse(clone.exists());
        assertTrue(Files.isRegularFile(library));
        assertTrue(Files.isRegularFile(marker));
    }

    @Test public void deletingDirectoryWithLoopAndDanglingLinksTerminates() throws Exception {
        Path dir = root.newFolder("data").toPath();
        Files.createSymbolicLink(dir.resolve("loop"), dir);
        Files.createSymbolicLink(dir.resolve("dangling"), dir.resolve("absent"));
        assertTrue(FileUtils.deleteDir(dir.toFile()));
        assertFalse(Files.exists(dir));
    }
}
