package com.freesize.app;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Merges a fresh package scan into the current library without redoing work: unchanged apps keep their previous
 * object (icon, label, view); only added or updated apps are new. Alphabetical, no duplicates. Pure Java.
 */
final class LibraryMerge {
    static final class Entry {
        final String component, label;
        final long updated;   // PackageInfo.lastUpdateTime: changes on every install/update
        Object tag;           // caller's payload (icon, view); null on a fresh entry
        Entry(String component, String label, long updated, Object tag) {
            this.component = component; this.label = label; this.updated = updated; this.tag = tag;
        }
    }

    static final class Result {
        final List<Entry> list = new ArrayList<>();
        int added, removed, updated;
        boolean changed;   // false = identical to before: do not touch the UI
    }

    static Result merge(List<Entry> prev, List<Entry> scanned) {
        Map<String, Entry> before = new HashMap<>();
        for (Entry p : prev) before.put(p.component, p);
        Map<String, Entry> seen = new HashMap<>();
        Result r = new Result();
        for (Entry s : scanned) {
            if (seen.containsKey(s.component)) continue; // duplicate in the scan
            Entry p = before.get(s.component);
            Entry use;
            if (p == null) { use = s; r.added++; }
            else if (p.updated == s.updated && p.label.equals(s.label)) use = p;   // unchanged: reuse everything
            else { use = s; r.updated++; }
            seen.put(s.component, use);
            r.list.add(use);
        }
        for (Entry p : prev) if (!seen.containsKey(p.component)) r.removed++;
        java.util.Collections.sort(r.list, new java.util.Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) {
                int c = a.label.toLowerCase(Locale.ROOT).compareTo(b.label.toLowerCase(Locale.ROOT));
                return c != 0 ? c : a.component.compareTo(b.component);
            }
        });
        r.changed = r.list.size() != prev.size();
        if (!r.changed) for (int i = 0; i < prev.size(); i++) if (prev.get(i) != r.list.get(i)) { r.changed = true; break; }
        return r;
    }

    /** Entries of an ordered component list that are currently installed, in that order (favourites / recent display). */
    static List<Entry> select(List<String> components, List<Entry> installed) {
        Map<String, Entry> by = new HashMap<>();
        for (Entry e : installed) by.put(e.component, e);
        List<Entry> out = new ArrayList<>();
        for (String c : components) { Entry e = by.get(c); if (e != null && !out.contains(e)) out.add(e); }
        return out;
    }
}
