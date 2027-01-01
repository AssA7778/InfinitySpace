package io.virtualapp.home.models;

import io.virtualapp.home.repo.AppDataSource;

/** Snapshot the pressed clone before a menu/dialog or list refresh can move its row. */
public final class CloneTarget {
    public final String packageName;
    public final int userId;
    public final String name;

    CloneTarget(String packageName, int userId, String name) {
        if (userId < 0) throw new IllegalArgumentException("Expected a single virtual user");
        this.packageName = packageName;
        this.userId = userId;
        this.name = name;
    }

    public boolean removeFrom(AppDataSource repository) {
        return repository.removeVirtualApp(packageName, userId);
    }
}
