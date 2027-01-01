package com.lody.virtual.helper.utils;

import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;

public class DrawableUtilsTest {
    @Test public void dimensionlessIconsAreVisible() {
        assertArrayEquals(new int[]{144,144}, DrawableUtils.iconSize(-1, -1));
        assertArrayEquals(new int[]{144,144}, DrawableUtils.iconSize(0, 90));
    }

    @Test public void largeIconsFitWithinBinderBudgetAndRetainAspectRatio() {
        assertArrayEquals(new int[]{192,96}, DrawableUtils.iconSize(1024, 512));
        assertArrayEquals(new int[]{1,192}, DrawableUtils.iconSize(1, 4096));
    }

    @Test public void preservesOrdinaryIconDimensions() {
        assertArrayEquals(new int[]{128,128}, DrawableUtils.iconSize(128, 128));
    }
}
