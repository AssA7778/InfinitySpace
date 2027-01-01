package io.virtualapp.home.models;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;

import com.lody.virtual.client.core.VirtualCore;
import com.lody.virtual.remote.InstalledAppInfo;

/**
 * @author Lody
 */
public class PackageAppData implements AppData {

    public String packageName;
    public String name;
    public Drawable icon;
    public boolean fastOpen;
    public boolean isFirstOpen;
    public boolean isLoading;
    public boolean isInstalling;

    public PackageAppData(Context context, InstalledAppInfo installedAppInfo) {
        this.packageName = installedAppInfo.packageName;
        this.isFirstOpen = !installedAppInfo.isLaunched(0);
        loadData(context, installedAppInfo.getApplicationInfo(installedAppInfo.getInstalledUsers()[0]));
    }

    public PackageAppData(Context context, ApplicationInfo appInfo) {
        this.packageName = appInfo.packageName;
        loadData(context, appInfo);
    }

    private void loadData(Context context, ApplicationInfo appInfo) {
        PackageManager pm = context.getPackageManager();
        name = packageName;
        icon = pm.getDefaultActivityIcon();
        if (appInfo == null) return;
        try {
            CharSequence sequence = appInfo.loadLabel(pm);
            if (sequence != null) {
                name = sequence.toString();
            }
        } catch (RuntimeException ignored) {
            // A missing label must not suppress the icon.
        }
        Drawable loaded = null;
        try {
            if (appInfo.icon != 0) loaded = pm.getDrawable(packageName, appInfo.icon, appInfo);
        } catch (RuntimeException ignored) {
            // Some package managers do not resolve private split APK paths.
        }
        if (loaded == null && appInfo.icon != 0) {
            try {
                loaded = VirtualCore.get().getResources(packageName).getDrawable(appInfo.icon, null);
            } catch (RuntimeException ignored) {
                // Fall back to the original installed package below.
            }
        }
        if (loaded == null) {
            try {
                loaded = pm.getApplicationIcon(packageName);
            } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
                // The original app may have been uninstalled.
            }
        }
        if (loaded != null) icon = loaded;
    }

    @Override
    public CloneTarget getTarget() {
        return new CloneTarget(packageName, 0, name);
    }

    @Override
    public boolean isInstalling() {
        return isInstalling;
    }

    @Override
    public boolean isLoading() {
        return isLoading;
    }

    @Override
    public boolean isFirstOpen() {
        return isFirstOpen;
    }

    @Override
    public Drawable getIcon() {
        return icon;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean canReorder() {
        return true;
    }

    @Override
    public boolean canLaunch() {
        return true;
    }

    @Override
    public boolean canDelete() {
        return true;
    }

    @Override
    public boolean canCreateShortcut() {
        return true;
    }
}
