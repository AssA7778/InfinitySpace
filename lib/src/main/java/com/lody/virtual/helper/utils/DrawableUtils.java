package com.lody.virtual.helper.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

public class DrawableUtils {
    // Limit bitmap size for task descriptions sent over Binder. A drawable
    // without intrinsic dimensions still needs a useful launcher-sized canvas.
    static int[] iconSize(int width, int height) {
        if (width <= 0 || height <= 0) return new int[]{144, 144};
        float scale = Math.min(1f, 192f / Math.max(width, height));
        return new int[]{Math.max(1, Math.round(width * scale)),
                Math.max(1, Math.round(height * scale))};
    }

    public static Bitmap drawableToBitMap(Drawable drawable) {
        if (drawable == null) return null;
        int[] size = iconSize(drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        Bitmap bitmap = Bitmap.createBitmap(size[0], size[1], Bitmap.Config.ARGB_8888);
        Rect original = drawable.copyBounds();
        try {
            drawable.setBounds(0, 0, size[0], size[1]);
            drawable.draw(new Canvas(bitmap));
            return bitmap;
        } finally {
            drawable.setBounds(original);
        }
    }
}
