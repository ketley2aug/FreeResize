package com.freesize.app;

import android.content.AttributionSource;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Process;

/** The service runs as uid 2000, so system calls must name the shell package, not ours. */
final class ShellContext extends ContextWrapper {
    private static final String SHELL = "com.android.shell";

    ShellContext(Context base) {
        super(base);
    }

    @Override public String getPackageName() { return SHELL; }
    @Override public String getOpPackageName() { return SHELL; }
    @Override public Context getApplicationContext() { return this; }
    @Override public int getDeviceId() { return 0; }

    @Override public AttributionSource getAttributionSource() {
        return new AttributionSource.Builder(Process.myUid()).setPackageName(SHELL).build();
    }
}
