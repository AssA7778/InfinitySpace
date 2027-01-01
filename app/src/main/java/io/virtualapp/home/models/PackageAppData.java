package io.virtualapp.home.models;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;

import com.lody.virtual.remote.InstalledAppInfo;

/**
 * @author Lody
 */
public class PackageAppData implements AppData {

    public final int userId;
    public String packageName;
    public String name;
    public Drawable icon;
    public boolean fastOpen;
    public boolean isFirstOpen;
    public boolean isLoading;
    public boolean isInstalling;

    public PackageAppData(Context context, InstalledAppInfo installedAppInfo) {
        this.userId = 0;
        this.packageName = installedAppInfo.packageName;
        this.isFirstOpen = !installedAppInfo.isLaunched(0);
        int[] installed = installedAppInfo.getInstalledUsers();
        if (installed.length > 0) {
            loadData(context, installedAppInfo.getApplicationInfo(installed[0]));
        }
    }

    public PackageAppData(Context context, ApplicationInfo appInfo) {
        this.userId = 0;
        this.packageName = appInfo.packageName;
        loadData(context, appInfo);
    }

    public PackageAppData(PackageAppData base, int userId, boolean firstOpen) {
        this.userId = userId;
        packageName = base.packageName;
        isFirstOpen = firstOpen;
        name = base.name + " [" + (userId + 1) + "]";
        icon = base.icon;
        if (icon != null && icon.getConstantState() != null) {
            icon = icon.getConstantState().newDrawable();
        }
    }

    private void loadData(Context context, ApplicationInfo appInfo) {
        if (appInfo == null) {
            return;
        }
        PackageManager pm = context.getPackageManager();
        try {
            CharSequence sequence = appInfo.loadLabel(pm);
            if (sequence != null) {
                name = sequence.toString();
            }
            icon = appInfo.loadIcon(pm);
        } catch (Throwable e) {
            e.printStackTrace();
        }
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
