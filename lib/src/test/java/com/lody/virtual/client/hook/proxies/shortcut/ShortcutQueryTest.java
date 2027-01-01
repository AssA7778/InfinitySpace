package com.lody.virtual.client.hook.proxies.shortcut;

import android.content.pm.ParceledListSlice;
import com.lody.virtual.client.hook.base.MethodInvocationStub;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class ShortcutQueryTest {
    public interface Service {
        ParceledListSlice<String> getShortcuts(String publisher, int flags, int user);
    }

    public interface ListService {
        List<String> getShortcuts(String publisher, int flags, int user);
    }

    private static final int MATCH_PINNED = 1 << 2;
    private int calls;
    private final Service android = (publisher, flags, user) -> {
        calls++;
        if (!"host".equals(publisher) || user != 0) throw new SecurityException("publisher UID mismatch");
        return new ParceledListSlice<>(Collections.singletonList("another clone"));
    };

    private <T> T hooked(T service, Class<T> type, String guest) {
        MethodInvocationStub<T> stub = new MethodInvocationStub<>(service, type);
        ShortcutQuery query = new ShortcutQuery() {
            @Override String guestPackage() { return guest; }
        };
        // Bypass only the registry's android.text.TextUtils dependency in JVM tests.
        stub.getAllHooks().put(query.getMethodName(), query);
        return stub.getProxyInterface();
    }

    @Test public void pinnedQueryReproducesFailureBeforeAndReturnsEmptyAfterRegistration() {
        Service before = new MethodInvocationStub<>(android, Service.class).getProxyInterface();
        assertThrows(SecurityException.class, () -> before.getShortcuts("guest", MATCH_PINNED, 0));
        Service after = hooked(android, Service.class, "guest");
        assertTrue(after.getShortcuts("guest", MATCH_PINNED, 0).getList().isEmpty());
        assertEquals(1, calls);
    }

    @Test public void cloneQueriesNeverReadHostShortcuts() {
        Service first = hooked(android, Service.class, "guest");
        Service second = hooked(android, Service.class, "guest");
        ParceledListSlice<String> result = first.getShortcuts("guest", 7, 0);
        result.getList().add("first");
        assertTrue(second.getShortcuts("guest", 7, 0).getList().isEmpty());
        assertEquals(0, calls);
    }

    @Test public void unrelatedCallsRetainPlatformChecks() {
        Service proxy = hooked(android, Service.class, "guest");
        assertEquals("another clone", proxy.getShortcuts("host", MATCH_PINNED, 0).getList().get(0));
        assertThrows(SecurityException.class, () -> proxy.getShortcuts("other", MATCH_PINNED, 0));
        assertThrows(SecurityException.class, () -> proxy.getShortcuts("host", MATCH_PINNED, 10));
        assertEquals(3, calls);
    }

    @Test public void supportsDirectListReturn() {
        ListService proxy = hooked((publisher, flags, user) -> {
            throw new SecurityException();
        }, ListService.class, "guest");
        assertTrue(proxy.getShortcuts("guest", MATCH_PINNED, 0).isEmpty());
    }
}
