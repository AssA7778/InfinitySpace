package com.lody.virtual.client;

import mirror.RefMethod;
import org.junit.Test;
import static org.junit.Assert.*;

public class GuestFactoryTest {
    private RefMethod<Object> makeApplication;
    private final UnsatisfiedLinkError missing = new UnsatisfiedLinkError("missing guest library");
    private Object result;

    private Object makeApplication(boolean forceDefault, Object instrumentation) {
        if (result == missing) throw missing;
        return result;
    }

    private Object create() throws Exception {
        makeApplication = new RefMethod<>(getClass(), getClass().getDeclaredField("makeApplication"));
        return GuestFactory.create(makeApplication, this);
    }

    @Test public void reportsRealLinkageErrorInsteadOfLaterNullPointer() {
        result = missing;
        assertSame(missing, assertThrows(IllegalStateException.class, this::create).getCause());
    }

    @Test public void rejectsNullBeforeInstallingProviders() {
        assertThrows(IllegalStateException.class, this::create);
    }

    @Test public void retainsGuestInstance() throws Exception {
        result = new Object();
        assertSame(result, create());
    }
}
