package com.freesize.app;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Favourites and recent-launch history (component names, newline separated). Pure Java. */
final class AppLists {
    static final int MAX_RECENT = 20, MAX_FAVS = 200;

    static List<String> parse(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String line : s.split("\n")) {
            String t = line.trim();
            if (!t.isEmpty() && t.indexOf('/') > 0 && !out.contains(t)) out.add(t);
        }
        return out;
    }

    static String serialize(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String s : l) b.append(s).append('\n');
        return b.toString();
    }

    /** Excludes only our official app and known test variants, not unrelated app packages. */
    static boolean isFreeSizePackage(String pkg) {
        return "com.freesize.app".equals(pkg) || "com.freesize.workspace".equals(pkg)
                || "com.freesize.dev.a".equals(pkg) || "com.freesize.dev.b".equals(pkg)
                || "com.freesize.dev.c".equals(pkg) || "com.freesize.dev.d".equals(pkg)
                || "com.freesize.dev.integration".equals(pkg) || "com.freesize.dev.polish".equals(pkg)
                || "com.freesize.dev.visual".equals(pkg);
    }

    /** Adds or removes; returns true if the component is a favourite afterwards. Never duplicates. */
    static boolean toggleFavourite(List<String> favs, String c) {
        if (favs.remove(c)) return false;
        if (favs.size() < MAX_FAVS) favs.add(c);
        return true;
    }

    /** Most recent first; an existing entry moves to the top; oldest entries beyond the limit are dropped. */
    static void pushRecent(List<String> recent, String c) {
        recent.remove(c);
        recent.add(0, c);
        while (recent.size() > MAX_RECENT) recent.remove(recent.size() - 1);
    }

    /** Drops entries whose app is no longer installed; returns true if anything was removed. */
    static boolean prune(List<String> list, Collection<String> installed) {
        boolean changed = false;
        for (int i = list.size() - 1; i >= 0; i--) if (!installed.contains(list.get(i))) { list.remove(i); changed = true; }
        return changed;
    }
}
