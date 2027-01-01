package com.lody.virtual.client;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import java.io.File;
import com.lody.virtual.client.core.VirtualCore;
import com.lody.virtual.remote.InstalledAppInfo;
import me.weishu.exposed.ExposedBridge;
import java.util.List;

/** Optional integration kept out of the side-by-side diagnostic APK. */
public final class Modules {
    public static final boolean AVAILABLE = true;

    public static void initialize(Context context, ApplicationInfo info) throws Throwable {
        ClassLoader originClassLoader = context.getClassLoader();
        ExposedBridge.initOnce(context, info, originClassLoader);
        List<InstalledAppInfo> modules = VirtualCore.get().getInstalledApps(0);
        for (InstalledAppInfo module : modules) {
            ExposedBridge.loadModule(module.apkPath, module.getOdexFile().getParent(), module.libPath,
                    info, originClassLoader);
        }
    }

    public static void startLogging(android.app.Application app, File directory) {
        me.weishu.exposed.LogcatService.start(app, directory);
    }

    public static void legacySetup(Context context) {
        me.weishu.reflection.Reflection.unseal(context);
    }
}
