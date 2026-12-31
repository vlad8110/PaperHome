#!/bin/bash
# Verify the charging state and clock against Android without logging widget contents.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
before=$(adb shell date +%H:%M)
adb exec-out uiautomator dump /dev/tty |python3 -c '
import sys,re,subprocess,xml.etree.ElementTree as E
def shell(cmd):return subprocess.check_output(["adb","shell",cmd],text=True).strip()
data=sys.stdin.buffer.read()
root=E.fromstring(data[:data.index(b"</hierarchy>")+12])
nodes=[n for n in root.iter("node") if n.get("package")=="dev.vlad.paperhome"]
def node(b):return next(n for n in nodes if n.get("bounds")==b)
center=next(c for c in (216,288,360) if any(n.get("bounds")==f"[160,{c-192}][1020,{c+192}]" for n in nodes))
charge=node(f"[1120,{center+48}][1720,{center+144}]")
clock=node(f"[160,{center-192}][1020,{center+192}]")
date=node(f"[1120,{center-152}][1720,{center+48}]")
assert clock.get("clickable")==date.get("clickable")=="true"
power=shell("dumpsys battery")
def field(k):return int(re.search(r"(?m)^\s*"+k+r": (\d+)",power)[1])
pct=int(100*field("level")/field("scale")+.5)
suffix=", charging" if field("status")==2 else ""
assert charge.get("content-desc")==f"Battery {pct}%{suffix}"
assert clock.get("text") in (sys.argv[1],shell("date +%H:%M")), "24-hour clock fixture"
assert date.get("content-desc")==shell("date +%A,\\ %B\\ %-d,\\ %Y"), "calendar should announce the full date"
print("PASS clock, date, tap targets, battery percentage and charging state")' "$before"
