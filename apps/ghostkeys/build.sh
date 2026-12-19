#!/bin/sh
set -e
SDK=/workspace/toolchain/sdk
BT=$SDK/build-tools/34.0.0
PLATFORM=$SDK/platforms/android-34/android.jar
JAVA_HOME=/workspace/toolchain/jdk-17.0.21.1+2
PATH=$JAVA_HOME/bin:$PATH
export JAVA_HOME PATH

rm -rf build
mkdir -p build/res build/gen build/classes build/dex

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$PLATFORM" \
    --manifest AndroidManifest.xml --java build/gen \
    --min-sdk-version 26 --target-sdk-version 34 build/res.zip

find java build/gen -name '*.java' > build/sources.txt
javac -source 8 -target 8 -Xlint:-options -nowarn -classpath "$PLATFORM" \
    -d build/classes @build/sources.txt

find build/classes -name '*.class' > build/classes.txt
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output build/dex @build/classes.txt

python3 - <<'PY'
import zipfile, shutil
shutil.copy('build/base.apk', 'build/app.apk')
with zipfile.ZipFile('build/app.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
print('dex added')
PY

"$BT/zipalign" -f -p 4 build/app.apk build/aligned.apk

if [ ! -f build/ghost.keystore ]; then
    keytool -genkeypair -keystore build/ghost.keystore -alias ghost \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass android -keypass android \
        -dname "CN=GhostKeys,O=Ghost,C=EG" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks build/ghost.keystore --ks-pass pass:android \
    --key-pass pass:android --out build/GhostKeys.apk build/aligned.apk

ls -l build/GhostKeys.apk
