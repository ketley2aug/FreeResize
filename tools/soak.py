"""Read-only ADB sampling. Outputs counts and resource data, never app names or media."""
import re
import subprocess
import sys
import time


def shell(command):
    return subprocess.check_output(["adb", "shell", command], text=True, timeout=15)


def sample():
    host = shell("pidof com.freesize.workspace || true").strip()
    displays = set(re.findall(r'mBaseDisplayInfo=DisplayInfo\{"FreeSize", displayId (\d+)',
                              shell("dumpsys display")))
    apps = {}
    display = None
    for line in shell("dumpsys activity activities | grep -E 'Display #|topResumedActivity'").splitlines():
        match = re.search(r"Display #(\d+)", line)
        if match:
            display = match[1]
        match = re.search(r"topResumedActivity=.*? u\d+ ([\w.]+)/.*? t(\d+)", line)
        if match and display in displays:
            apps[display] = match.groups()
    active = set(re.findall(r'u/pid:(\d+)/', shell(
        'dumpsys audio | grep "AudioPlaybackConfiguration piid:" | grep "state:started" | grep USAGE_MEDIA || true')))
    packages = {pkg for pkg, _ in apps.values()}
    media = any(parts[0] in active and parts[-1].split(':')[0] in packages for parts in
                (line.split() for line in shell('ps -A -o UID,NAME').splitlines()) if parts)
    mem = re.search(r'TOTAL PSS:\s+(\d+)', shell("dumpsys meminfo com.freesize.workspace"))
    thermal = re.search(r'Thermal Status: (\d+)', shell("dumpsys thermalservice"))
    layers = shell('dumpsys SurfaceFlinger --list').splitlines()
    frames = {}
    for layer in layers:
        if re.fullmatch(r'SurfaceView\[com.freesize.workspace/com.freesize.app.HostActivity\]\(BLAST\)#\d+',layer):
            rows = shell("dumpsys SurfaceFlinger --latency '"+layer+"'").splitlines()[1:]
            frames[layer] = max([0]+[int(row.split()[1]) for row in rows if len(row.split())==3
                                     and row.split()[1].isdigit() and int(row.split()[1]) < 2**63-1])
    return (host, displays, apps), int(media), mem[1] if mem else '-', thermal[1] if thermal else '-', frames


if __name__ == '__main__':
    seconds = int(sys.argv[1]) if len(sys.argv)>1 else 600
    start = time.monotonic()
    previous = {}
    print("elapsed displays resumed same_host_and_tasks media_active host_pss_kib thermal layers_advanced")
    for elapsed in range(0, seconds+1, 15):
        time.sleep(max(0, start+elapsed-time.monotonic()))
        state, media, mem, thermal, frames = sample()
        if elapsed == 0:
            baseline = state
            if not state[0] or not state[1]:
                raise SystemExit("Open FreeSize Dev and hosted apps first")
        advanced = sum(stamp > previous.get(layer,stamp) for layer,stamp in frames.items())
        print(elapsed,len(state[1]),len(state[2]),int(state==baseline),media,mem,thermal,advanced,flush=True)
        if thermal == '-' or int(thermal) >= 3:
            raise SystemExit("Thermal status unavailable or severe. End the workload and check the device.")
        if state != baseline:
            raise SystemExit("Session identity changed during observation")
        previous = frames
