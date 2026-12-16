# Copy Shizuku sources into the build dir, replacing lambdas (dx cannot dex them).
import re, shutil, sys, pathlib
src, out = map(pathlib.Path, sys.argv[1:3])
for m in ("api", "provider", "shared"):
    shutil.copytree(src/m/"src/main/java", out, dirs_exist_ok=True)

def sub(path, old, new):
    s = path.read_text(); assert old in s, (path.name, old); path.write_text(s.replace(old, new))

p = out/"rikka/shizuku/Shizuku.java"
sub(p, """DEATH_RECIPIENT = () -> {
        binderReady = false;
        onBinderReceived(null, null);
    };""", """DEATH_RECIPIENT = new IBinder.DeathRecipient() {
        @Override public void binderDied() {
            binderReady = false;
            onBinderReceived(null, null);
        }
    };""")
for name in ("RECEIVED", "DEAD", "PERMISSION"):
    sub(p, f"return {name}_LISTENERS.removeIf(holder -> holder.listener == listener);",
        f"boolean removed = false; for (int i = {name}_LISTENERS.size() - 1; i >= 0; i--) "
        f"if ({name}_LISTENERS.get(i).listener == listener) {{ {name}_LISTENERS.remove(i); removed = true; }} return removed;")
s = p.read_text()
for m in ("onBinderReceived", "onBinderDead"):
    s = s.replace(f"post(holder.listener::{m})",
                  f"post(new Runnable() {{ public void run() {{ holder.listener.{m}(); }} }})")
    s = re.sub(rf"(\w+)\.post\(listener::{m}\)", rf"\1.post(new Runnable() {{ public void run() {{ listener.{m}(); }} }})", s)
s = s.replace("post(() -> holder.listener.onRequestPermissionResult(requestCode, result));",
              "post(new Runnable() { public void run() { holder.listener.onRequestPermissionResult(requestCode, result); } });")
s = s.replace("for (ListenerHolder<", "for (final ListenerHolder<")
s = s.replace("scheduleRequestPermissionResultListener(int requestCode, int result)",
              "scheduleRequestPermissionResultListener(final int requestCode, final int result)")
p.write_text(s)

p = out/"rikka/shizuku/ShizukuServiceConnection.java"
s = p.read_text()
s = re.sub(r"MAIN_HANDLER\.post\(\(\) -> \{(.*?)\n                \}\n        \);",
           r"MAIN_HANDLER.post(new Runnable() { public void run() {\1\n                } });", s, flags=re.S)
s = re.sub(r"(public void (?:connected|died)\()(?!final)(\w)", r"\1final \2", s)
p.write_text(s)

stub = out/"androidx/annotation"; stub.mkdir(parents=True)
for n in ("NonNull", "Nullable"):
    (stub/f"{n}.java").write_text(f"package androidx.annotation; public @interface {n} {{}}")
(stub/"RestrictTo.java").write_text("package androidx.annotation; public @interface RestrictTo { Scope[] value(); enum Scope { LIBRARY, LIBRARY_GROUP, LIBRARY_GROUP_PREFIX, TESTS, SUBCLASSES } }")

p = out/"rikka/shizuku/ShizukuRemoteProcess.java"
sub(p, "(IBinder.DeathRecipient) () -> {", "new IBinder.DeathRecipient() { @Override public void binderDied() {")
sub(p, "this.remote = null;\n                Log", "ShizukuRemoteProcess.this.remote = null;\n                Log")
sub(p, "}, 0);", "} }, 0);")
sub(p, "ShizukuRemoteProcess(IRemoteProcess remote)", "ShizukuRemoteProcess(final IRemoteProcess remote)") if False else None

sub(out/"rikka/shizuku/ShizukuServiceConnection.java", "ShizukuServiceConnections.remove(this);", "ShizukuServiceConnections.remove(ShizukuServiceConnection.this);")
# Unused by this app, and it clashes with the hidden methods present in this android.jar.
(out/"rikka/shizuku/ShizukuBinderWrapper.java").unlink()
sub(out/"rikka/shizuku/ShizukuServiceConnection.java", "linkToDeath(this::died, 0);",
    "linkToDeath(new IBinder.DeathRecipient() { @Override public void binderDied() { died(); } }, 0);")
