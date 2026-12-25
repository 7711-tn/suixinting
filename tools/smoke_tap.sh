#!/usr/bin/env bash
# 模拟器冒烟用：在 uiautomator 的 dump 里按 content-desc 或 text 找控件并点击
# 用法: bash tools/smoke_tap.sh "菜单"
set +e
label="$1"
adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
adb pull /sdcard/ui.xml /tmp/ui.xml > /dev/null 2>&1
coords=$(python3 - "$label" <<'PY'
import sys, re, xml.etree.ElementTree as ET

want = sys.argv[1]
try:
    t = ET.parse('/tmp/ui.xml')
except Exception:
    raise SystemExit
for n in t.iter('node'):
    if n.get('content-desc') == want or n.get('text') == want:
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
echo "tap [$label] -> ${coords:-NOTFOUND}"
[ -n "$coords" ] && adb shell input tap $coords
true