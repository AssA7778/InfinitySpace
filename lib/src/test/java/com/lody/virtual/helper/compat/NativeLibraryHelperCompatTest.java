package com.lody.virtual.helper.compat;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import static org.junit.Assert.*;

public class NativeLibraryHelperCompatTest {
    @Test public void incompatibleSplitCannotOverwriteArm64Library() {
        assertNull(NativeLibraryHelperCompat.selectAbi(Collections.singleton("armeabi-v7a"),
                new String[]{"arm64-v8a"}));
    }

    @Test public void matchesPlatformOrderAndProcessBitness() {
        HashSet<String> abis = new HashSet<>(Arrays.asList("x86_64", "arm64-v8a", "armeabi-v7a"));
        assertEquals("arm64-v8a", NativeLibraryHelperCompat.selectAbi(abis, new String[]{"arm64-v8a", "x86_64"}));
        assertEquals("armeabi-v7a", NativeLibraryHelperCompat.selectAbi(abis, new String[]{"armeabi-v7a"}));
    }
}
