#!/usr/bin/env bash
# Builds the patched CanAllInOne APK on Linux/macOS from the 5 Java sources in this repo.
# Same pipeline as AGENTS.md (javac -> d8 -> apktool smali -> inject -> apktool b -> zipalign -> apksigner),
# but it works on a TEMP COPY of work_apk/ and writes only to dist/. It never touches work_apk/, APK_PATCHED/
# or APK_ORIGINAL/.
#
# Signature: v1 (JAR) + v2 only, with tools/platform.pk8 + tools/platform.x509.pem (v3/v4 disabled; verified).
# Usage: scripts/build.sh [output-name.apk]        (default: dist/CanAllInOne-patched.apk)
# Env:   WORK_APK (default work_apk), ANDROID_SDK (default ~/Android/Sdk), BUILD_TOOLS (default 36.0.0), PLATFORM (default android-37.0)
set -euo pipefail
# In GitHub Actions, show WHICH command failed as an error annotation (the log lines alone end as "exit code 1").
if [ -n "${GITHUB_ACTIONS:-}" ]; then trap 'echo "::error title=$(basename "$0") failed::line $LINENO: $BASH_COMMAND" >&2' ERR; fi
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"; cd "$ROOT"
SDK="${ANDROID_SDK:-$HOME/Android/Sdk}"; BT="$SDK/build-tools/${BUILD_TOOLS:-36.0.0}"
ANDROID_JAR="$SDK/platforms/${PLATFORM:-android-37.0}/android.jar"
APKTOOL="$(ls tools/apktool*.jar | head -1)"
OUT="${1:-dist/CanAllInOne-patched.apk}"
WORK_APK="${WORK_APK:-work_apk}"
[ -d "$WORK_APK" ] || { echo "$WORK_APK missing: run scripts/prepare-workapk.sh first" >&2; exit 1; }
for f in "$ANDROID_JAR" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$APKTOOL" tools/platform.pk8 tools/platform.x509.pem "$WORK_APK"; do
  [ -e "$f" ] || { echo "missing: $f" >&2; exit 1; }
done
T="$(mktemp -d)"; trap 'rm -rf "$T"' EXIT
S=rea_source/sources/com/nwd/can/service/impl
mkdir -p "$T/classes" "$T/dex" dist "$(dirname "$OUT")"

javac -J-Xss8m -Xlint:-options -source 1.8 -target 1.8 -encoding UTF-8 -bootclasspath "$ANDROID_JAR" \
  -classpath "stubs:rea_source/sources" -sourcepath "stubs:rea_source/sources" -d "$T/classes" \
  $S/manager/nwd/CanMonitorLogger.java $S/manager/nwd/CanSourceManager.java $S/manager/nwd/MediaSessionWatcher.java \
  $S/carcase/honda/raise/CanProtocalUtil.java $S/carcase/honda/raise/CanManager.java \
  rea_source/sources/com/nwd/can/service/abs/AbsCanProtocalUtil.java \
  rea_source/sources/com/nwd/can/service/protocal/hiworld/HWCanProtocal5AA5.java \
  $S/carcase/honda_civic_crv/hiworld/CanProtocalUtil.java $S/carcase/honda_civic_crv/hiworld/CanManager.java

# keep ONLY the target classes (and their $ inner classes)
: > "$T/kept.txt"
while IFS= read -r f; do
  b="$(basename "$f" .class)"
  for k in CanMonitorLogger CanProtocalUtil CanManager CanSourceManager MediaSessionWatcher AbsCanProtocalUtil HWCanProtocal5AA5; do
    if [ "$b" = "$k" ] || [[ "$b" == "$k\$"* ]]; then
      # CanManager/CanProtocalUtil only from honda/raise (javac may also emit other profiles' classes via -sourcepath)
      case "$k" in
        CanManager) [[ "$f" == */carcase/honda/raise/* || "$f" == */carcase/honda_civic_crv/hiworld/* ]] || continue;;
        CanProtocalUtil) [[ "$f" == */carcase/honda/raise/* || "$f" == */carcase/honda_civic_crv/hiworld/* ]] || continue;;
      esac
      echo "$f" >> "$T/kept.txt"
    fi
  done
done < <(find "$T/classes" -name '*.class')
"$BT/d8" --min-api 21 --output "$T/dex" $(cat "$T/kept.txt")
python3 -c "import zipfile,sys;z=zipfile.ZipFile(sys.argv[1],'w',zipfile.ZIP_DEFLATED);z.write(sys.argv[2],'classes.dex');z.close()" "$T/dex_only.zip" "$T/dex/classes.dex"
java -jar "$APKTOOL" d -f -r "$T/dex_only.zip" -o "$T/smali" >/dev/null 2>&1

cp -r "$WORK_APK" "$T/work"
RD="$T/work/smali/com/nwd/can/service/impl/carcase/honda/raise"; ND="$T/work/smali_classes2/com/nwd/can/service/impl/manager/nwd"
for n in CanManager CanProtocalUtil; do rm -f "$RD/$n.smali" "$RD/$n"\$*.smali; done
for n in CanMonitorLogger CanSourceManager MediaSessionWatcher; do rm -f "$ND/$n.smali" "$ND/$n"\$*.smali; done
cp -f "$T"/smali/smali/com/nwd/can/service/impl/carcase/honda/raise/* "$RD/"
cp -f "$T"/smali/smali/com/nwd/can/service/impl/manager/nwd/* "$ND/"
# Shared TX path (classes.dex) and Hiworld 5A A5 framing (classes2.dex): diagnostics for non-Raise boxes.
AD="$T/work/smali/com/nwd/can/service/abs"; HD="$T/work/smali_classes2/com/nwd/can/service/protocal/hiworld"
[ -f "$AD/AbsCanProtocalUtil.smali" ] && [ -f "$HD/HWCanProtocal5AA5.smali" ] || { echo "unexpected dex layout for AbsCanProtocalUtil/HWCanProtocal5AA5" >&2; exit 1; }
cp -f "$T"/smali/smali/com/nwd/can/service/abs/AbsCanProtocalUtil.smali "$AD/"
cp -f "$T"/smali/smali/com/nwd/can/service/protocal/hiworld/HWCanProtocal5AA5.smali "$HD/"
# Hiworld Civic 2012-2015 High (15) profile (classes.dex): i-MID date frame CB, radio text, music apps (hwMedia).
CD="$T/work/smali/com/nwd/can/service/impl/carcase/honda_civic_crv/hiworld"
[ -f "$CD/CanProtocalUtil.smali" ] && [ -f "$CD/CanManager.smali" ] || { echo "unexpected dex layout for honda_civic_crv/hiworld" >&2; exit 1; }
for n in CanManager CanProtocalUtil; do rm -f "$CD/$n.smali" "$CD/$n"\$*.smali; done
cp -f "$T"/smali/smali/com/nwd/can/service/impl/carcase/honda_civic_crv/hiworld/CanProtocalUtil*.smali "$CD/"
cp -f "$T"/smali/smali/com/nwd/can/service/impl/carcase/honda_civic_crv/hiworld/CanManager*.smali "$CD/"

# MediaSessionWatcher needs android.permission.MEDIA_CONTENT_CONTROL (getActiveSessions(null)). The stock manifest does
# not declare it, so a freshly decoded work_apk/ would silently build an APK without it. Inject it when missing.
python3 - "$T/work/AndroidManifest.xml" <<'PY'
import re, sys
p = sys.argv[1]
raw = open(p, 'rb').read()
txt = raw.decode('utf-8')
perm = 'android.permission.MEDIA_CONTENT_CONTROL'
if perm in txt:
    print('manifest: ' + perm + ' already present')
else:
    nl = '\r\n' if '\r\n' in txt else '\n'
    m = re.search(r'([ \t]*)<uses-permission [^>]*/>', txt)
    if not m:
        sys.exit('manifest: no <uses-permission> anchor found; cannot inject ' + perm)
    line = m.group(1) + '<uses-permission android:name="' + perm + '"/>' + nl
    txt = txt[:m.start()] + line + txt[m.start():]
    open(p, 'wb').write(txt.encode('utf-8'))
    print('manifest: injected ' + perm)

# Test screen (CanMonitorLogger$TestActivity) with its own launcher icon "CAN Teste": sends raw frames on demand.
txt = open(p, 'rb').read().decode('utf-8')
act = 'com.nwd.can.service.impl.manager.nwd.CanMonitorLogger$TestActivity'
if act in txt:
    print('manifest: test activity already present')
else:
    entry = ('<activity android:exported="true" android:label="CAN Teste" android:icon="@drawable/ic_can" '
             'android:launchMode="singleTask" android:taskAffinity="com.nwd.can.setting.test" '
             'android:screenOrientation="landscape" android:theme="@android:style/Theme.Holo.NoActionBar" '
             'android:name="' + act + '"><intent-filter><action android:name="android.intent.action.MAIN"/>'
             '<category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity>')
    i = txt.index('</application>')
    txt = txt[:i] + entry + txt[i:]
    open(p, 'wb').write(txt.encode('utf-8'))
    print('manifest: injected test activity')
PY
java -jar "$APKTOOL" b "$T/work" -o "$T/unsigned.apk" >/dev/null
"$BT/zipalign" -f -p 4 "$T/unsigned.apk" "$T/aligned.apk"
# Signing rule: v1 (JAR) + v2 only, same as the stock APK. v3 and v4 are disabled explicitly because apksigner
# enables v3 by default and v4 writes an .idsig file; neither is wanted here.
"$BT/apksigner" sign --key tools/platform.pk8 --cert tools/platform.x509.pem \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled false --v4-signing-enabled false \
  --out "$OUT" "$T/aligned.apk"
rm -f "$OUT.idsig"
VOUT="$("$BT/apksigner" verify -v --min-sdk-version 21 "$OUT")" || { echo "apksigner verify FAILED" >&2; exit 1; }
echo "$VOUT" | head -4
echo "$VOUT" | grep -q "v1 scheme (JAR signing): true" || { echo "v1 signature missing" >&2; exit 1; }
echo "$VOUT" | grep -q "v2 scheme (APK Signature Scheme v2): true" || { echo "v2 signature missing" >&2; exit 1; }
echo "$VOUT" | grep -q "v3 scheme (APK Signature Scheme v3): true" && { echo "unexpected v3 signature" >&2; exit 1; }
echo "built: $OUT ($(du -h "$OUT" | cut -f1))  sha256=$(sha256sum "$OUT" | cut -d' ' -f1)"
