"""Smoke-test the isolated Dev host with Clock and Calculator already open.

No installation, permission grants, account interaction or physical mode changes.
Checks menu actions, adding and closing a third app, and surviving task IDs.
"""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

DEV = "com.freesize.workspace"
PAIR = {"com.google.android.calculator", "com.google.android.deskclock"}
THIRD = "moe.shizuku.privileged.api"


def shell(*args):
    return subprocess.check_output(["adb", "shell", *map(str, args)],
                                   text=True, timeout=20)


def tasks():
    result = {}
    display = None
    for line in shell("dumpsys", "activity", "activities").splitlines():
        match = re.search(r"Display #(\d+)", line)
        if match:
            display = int(match[1])
        match = re.search(r"topResumedActivity=.*? u\d+ ([\w.]+)/.*? t(\d+)", line)
        if match:
            result[match[1]] = (display, match[2])
    return result


def verify(count, pair):
    current = tasks()
    if any(current.get(p) != pair[p] for p in PAIR):
        raise RuntimeError("Original tasks changed")
    if shell("dumpsys", "display").count('DisplayDeviceInfo{"FreeSize"') != count:
        raise RuntimeError("Unexpected number of displays")
    if count == 3 and (THIRD not in current or len({current[p][0] for p in PAIR | {THIRD}}) != 3):
        raise RuntimeError("Third app did not resume on a distinct display")
    print(count, "displays, original tasks retained", flush=True)


def tap(label, expected=None):
    time.sleep(.55)
    xml = subprocess.check_output(["adb", "exec-out", "uiautomator", "dump", "/dev/tty"],
                                  text=True, timeout=15)
    tree = ET.fromstring(xml.split("</hierarchy>")[0] + "</hierarchy>")
    nodes = [n.attrib for n in tree.iter("node") if n.get("package") == DEV]
    if expected and not any(n.get("text", "").startswith(expected) for n in nodes):
        raise RuntimeError("Unexpected active app")
    matches = [n for n in nodes if label in (n.get("text"), n.get("content-desc"))]
    if len(matches) != 1:
        raise RuntimeError("Expected one visible Dev control: " + label)
    x, y, r, b = map(int, re.findall(r"\d+", matches[0]["bounds"]))
    shell("input", "tap", (x+r)//2, (y+b)//2)


def menu():
    if DEV + "/com.freesize.app.HostActivity" not in shell("dumpsys", "window", "windows"):
        raise RuntimeError("Start FreeSize Dev host first")
    # Tested fixture has black space in the top left at 1080p.
    shell("input", "swipe", 50, 45, 50, 45, 850)


if __name__ == "__main__":
    pair = tasks()
    if not PAIR.issubset(pair) or THIRD in pair or DEV not in pair:
        raise RuntimeError("Start with just Clock and Calculator in FreeSize Dev")
    verify(2, pair)
    menu()
    tap("Add app")
    tap("Shizuku")
    time.sleep(3)
    verify(3, pair)
    menu()
    tap("Workspace")
    tap("Fit all apps")
    time.sleep(1)
    verify(3, pair)
    menu()
    tap("Close selected app", "Shizuku")
    time.sleep(2)
    verify(2, pair)
