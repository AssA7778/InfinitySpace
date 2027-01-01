package io.virtualapp.home.models;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import io.virtualapp.home.repo.AppRepository;
import static org.junit.Assert.*;

public class CloneTargetTest {
    private final List<String> installed = new ArrayList<>(Arrays.asList("app:0", "app:2", "app:7", "other:2"));
    private final AppRepository repository = new AppRepository(null) {
        @Override public boolean removeVirtualApp(String pkg, int userId) {
            return installed.remove(pkg + ":" + userId);
        }
    };

    @Test public void removingNumberedCloneKeepsSiblingsAndOtherApps() {
        CloneTarget selected = new CloneTarget("app", 2, "App (3)");
        assertTrue(selected.removeFrom(repository));
        assertEquals(Arrays.asList("app:0", "app:7", "other:2"), installed);
        assertFalse(selected.removeFrom(repository));
        assertTrue(installed.contains("app:0"));
    }

    @Test public void removingFirstClonePreservesNumberedClones() {
        assertTrue(new CloneTarget("app", 0, "App").removeFrom(repository));
        assertEquals(Arrays.asList("app:2", "app:7", "other:2"), installed);
    }

    @Test public void cannotSelectAllUsers() {
        assertThrows(IllegalArgumentException.class, () -> new CloneTarget("app", -1, "App"));
    }
}
