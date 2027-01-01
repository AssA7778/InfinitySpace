package android.content.pm;

import java.util.List;

/** Test-only stand-in for the hidden framework type used by IShortcutService. */
public final class ParceledListSlice<T> {
    private final List<T> list;

    public ParceledListSlice(List<T> list) {
        this.list = list;
    }

    public List<T> getList() {
        return list;
    }
}
