package com.lody.virtual.client.hook.proxies.shortcut;

import com.lody.virtual.client.hook.base.StaticMethodProxy;
import com.lody.virtual.diagnostics.Diagnostics;
import com.lody.virtual.helper.compat.ParceledListSliceCompat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** A guest package is not an Android shortcut publisher under the host UID. */
class ShortcutQuery extends StaticMethodProxy {
    ShortcutQuery() {
        super("getShortcuts");
    }

    String guestPackage() {
        return getAppPkg();
    }

    @Override
    public Object call(Object who, Method method, Object... args) throws Throwable {
        if (args == null || args.length != 3 || !(args[0] instanceof String)
                || !(args[1] instanceof Integer) || !(args[2] instanceof Integer)
                || !args[0].equals(guestPackage())) {
            return super.call(who, method, args);
        }

        // There is no per-clone shortcut store. Do not query as the host:
        // that would disclose other clones' shortcuts, intents and labels.
        List<Object> empty = new ArrayList<>();
        if (method.getReturnType() == List.class) return empty;
        if (ParceledListSliceCompat.isReturnParceledListSlice(method)) {
            Object slice = ParceledListSliceCompat.create(empty);
            if (slice != null) {
                Diagnostics.event("guest shortcut query: local empty list", null);
                return slice;
            }
            Diagnostics.event("shortcut list construction failed", null);
        }
        // Preserve Android's checks for unexpected service contracts.
        return super.call(who, method, args);
    }
}
