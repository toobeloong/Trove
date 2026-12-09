#!/bin/bash
# 一键安装Trove到已连接的 Android 设备
# 自动处理荣耀/华为「纯净模式增强防护」拦截与安装确认弹窗，无需手动输入账号密码
set -u

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
APK="$PROJECT_DIR/app/build/outputs/apk/debug/Trove.apk"
SERIAL="${1:-$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')}"

if [ -z "${SERIAL:-}" ]; then
  echo "未找到已连接的设备，请先连接 USB 并开启调试"
  exit 1
fi
if [ ! -f "$APK" ]; then
  echo "APK 不存在，请先构建：./gradlew assembleDebug"
  exit 1
fi

echo "设备: $SERIAL"
echo "APK:  $APK"

# 记录应用市场原状态；临时禁用（其安装分发组件会以纯净模式拦截未备案应用）
MARKET_DISABLED=$(adb -s "$SERIAL" shell pm list packages -d 2>/dev/null | grep -c "package:com.huawei.appmarket")
adb -s "$SERIAL" shell pm disable-user --user 0 com.huawei.appmarket >/dev/null 2>&1 || true

# 后台执行安装
adb -s "$SERIAL" install -r "$APK" > /tmp/wardrobe-install.log 2>&1 &
INSTALL_PID=$!

TAP_PY='
import sys, re
data = sys.stdin.read()
for t in ["继续安装", "安装", "完成"]:
    m = re.search(r"text=\"%s\"[^>]*bounds=\"\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]\"" % t, data)
    if m:
        x1, y1, x2, y2 = map(int, m.groups())
        print("%d %d" % ((x1 + x2) // 2, (y1 + y2) // 2))
        break
'

# 轮询：仅当安装器/应用市场界面出现时才解析并点击，避免频繁 dump 拖慢节奏
for _ in $(seq 1 90); do
  if ! kill -0 "$INSTALL_PID" 2>/dev/null; then break; fi
  FOCUS=$(adb -s "$SERIAL" shell dumpsys window 2>/dev/null | grep -m1 mCurrentFocus || true)
  case "$FOCUS" in
    *packageinstaller*|*appmarket*)
      adb -s "$SERIAL" shell uiautomator dump /sdcard/ui_auto.xml >/dev/null 2>&1 || true
      COORD=$(adb -s "$SERIAL" shell cat /sdcard/ui_auto.xml 2>/dev/null | python3 -c "$TAP_PY" 2>/dev/null)
      if [ -n "${COORD:-}" ]; then
        adb -s "$SERIAL" shell input tap $COORD >/dev/null 2>&1 || true
      fi
      ;;
  esac
  sleep 1
done

# 安装进程收尾（最多再等 20 秒）
for _ in $(seq 1 20); do
  kill -0 "$INSTALL_PID" 2>/dev/null || break
  sleep 1
done
kill "$INSTALL_PID" 2>/dev/null || true

RESULT=$(cat /tmp/wardrobe-install.log 2>/dev/null)
echo "${RESULT:-安装日志为空}"

# 安装成功后关闭安装器的完成页
if echo "$RESULT" | grep -q "Success"; then
  adb -s "$SERIAL" shell uiautomator dump /sdcard/ui_auto.xml >/dev/null 2>&1 || true
  COORD=$(adb -s "$SERIAL" shell cat /sdcard/ui_auto.xml 2>/dev/null | python3 -c "$TAP_PY" 2>/dev/null)
  if [ -n "${COORD:-}" ]; then
    adb -s "$SERIAL" shell input tap $COORD >/dev/null 2>&1 || true
  fi
fi

# 恢复应用市场原状态
if [ "${MARKET_DISABLED:-0}" = "0" ]; then
  adb -s "$SERIAL" shell pm enable com.huawei.appmarket >/dev/null 2>&1 || true
fi

if echo "$RESULT" | grep -q "Success"; then
  echo "安装成功：Trove已更新"
  adb -s "$SERIAL" shell am start -n com.toobeloong.trove/.MainActivity >/dev/null 2>&1 || true
else
  echo "安装失败，日志见 /tmp/wardrobe-install.log"
  exit 1
fi
