package com.lody.virtual.client.fixer;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * @author Lody
 *
 */
public final class ActivityFixer {

	private ActivityFixer() {
	}

	public static void fixActivity(Activity activity) {
		Context baseContext = activity.getBaseContext();
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Intent intent = activity.getIntent();
			ApplicationInfo applicationInfo = baseContext.getApplicationInfo();
			PackageManager pm = activity.getPackageManager();
			if (intent != null && activity.isTaskRoot()) {
				try {
					String label = applicationInfo.loadLabel(pm) + "";
					Bitmap icon = null;
					Drawable drawable = applicationInfo.loadIcon(pm);
					if (drawable instanceof BitmapDrawable) {
						icon = ((BitmapDrawable) drawable).getBitmap();
					}
					activity.setTaskDescription(new ActivityManager.TaskDescription(label, icon));
				} catch (Throwable e) {
					e.printStackTrace();
				}
			}
		}
	}
}
