package com.lody.virtual.client;

import mirror.RefMethod;

/** Unlike RefMethod.call, preserve the original exception thrown by guest code. */
final class GuestFactory {
    static <T> T create(RefMethod<T> factory, Object loadedApk) {
        T app;
        try {
            app = factory.callWithException(loadedApk, false, null);
        } catch (Throwable cause) {
            throw new IllegalStateException("Application creation failed", cause);
        }
        if (app == null) throw new IllegalStateException("Framework returned no Application");
        return app;
    }
}
