package com.lody.virtual.client;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import java.io.File;


/** Optional integration kept out of the side-by-side diagnostic APK. */
public final class Modules {
    public static final boolean AVAILABLE = false;

    public static void initialize(Context context, ApplicationInfo info) throws Throwable {
    }

    public static void startLogging(android.app.Application app, File directory) {

    }

    public static void legacySetup(Context context) {

    }
}
