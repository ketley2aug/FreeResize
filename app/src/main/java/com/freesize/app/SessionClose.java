package com.freesize.app;

import java.util.List;
import java.util.function.Consumer;

/** Only the affirmative button drains the live list. Repeated dispatch is inert. */
final class SessionClose {
    static <T> Runnable[] choices(List<T> slots, Runnable cancelInput, Consumer<T> dispose, Runnable finish) {
        return new Runnable[]{() -> {
            if (slots.isEmpty()) return;
            cancelInput.run();
            for (T slot : slots) dispose.accept(slot);
            slots.clear();
            finish.run();
        }, null};
    }
}
