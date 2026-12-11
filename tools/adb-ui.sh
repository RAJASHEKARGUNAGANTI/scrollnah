#!/bin/bash
# Helper for driving the emulator or a phone from the shell (UIAutomator dump + tap by text).
# tools/adb-ui.sh dump            -> list visible texts with centers
# tools/adb-ui.sh tap "Text"      -> tap the first node whose text or content-desc contains Text
A=~/Library/Android/sdk/platform-tools/adb
$A shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
$A pull /sdcard/ui.xml /tmp/ui_$$.xml >/dev/null 2>&1
python3 - "$1" "$2" /tmp/ui_$$.xml <<'PY'
import sys, re, xml.etree.ElementTree as ET, subprocess, os
cmd, arg, f = sys.argv[1], sys.argv[2] if len(sys.argv)>2 else "", sys.argv[3]
root = ET.parse(f).getroot()
nodes=[]
for n in root.iter('node'):
    t=n.get('text') or ''; d=n.get('content-desc') or ''
    b=re.findall(r'\d+', n.get('bounds'))
    x=(int(b[0])+int(b[2]))//2; y=(int(b[1])+int(b[3]))//2
    if t or d: nodes.append((t,d,x,y,n.get('clickable')))
if cmd=='dump':
    for t,d,x,y,c in nodes: print(f"{x},{y} [{t}] {{{d}}}")
else:
    for t,d,x,y,c in nodes:
        if arg in t or arg in d:
            subprocess.run([os.path.expanduser('~/Library/Android/sdk/platform-tools/adb'),'shell','input','tap',str(x),str(y)])
            print("tapped",t or d,x,y); break
    else: print("NOT FOUND", arg)
PY
rm -f /tmp/ui_$$.xml
