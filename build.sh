#!/usr/bin/env bash
# 周师课表 · 免 Gradle 命令行构建脚本
# 依赖：JDK(仅 JRE 也可，用 ecj 编译)、Android build-tools、android.jar
#
# 用法示例：
#   BUILD_TOOLS=/path/to/build-tools/34.0.0 \
#   ANDROID_JAR=/path/to/platforms/android-33/android.jar \
#   ECJ_JAR=/path/to/ecj-3.33.0.jar \
#   KEYSTORE=./ks.jks KS_PASS=xxxx ./build.sh
set -e

SRC=app/src/main
OUT=build
BT="${BUILD_TOOLS:?请设置 BUILD_TOOLS 指向 Android build-tools 目录}"
AJ="${ANDROID_JAR:?请设置 ANDROID_JAR 指向 android.jar}"
ECJ="${ECJ_JAR:?请设置 ECJ_JAR 指向 ecj.jar}"
KS="${KEYSTORE:-./ks.jks}"
KSP="${KS_PASS:-zknu123456}"

rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/gen"

echo "[1/6] 编译资源"
"$BT/aapt2" compile --dir "$SRC/res" -o "$OUT/res.zip"

echo "[2/6] 链接清单与资源"
"$BT/aapt2" link -o "$OUT/base.apk" \
  --manifest "$SRC/AndroidManifest.xml" \
  -I "$AJ" -A "$SRC/assets" "$OUT/res.zip" \
  --java "$OUT/gen" --min-sdk-version 21 --target-sdk-version 33

echo "[3/6] 编译 Java"
java -jar "$ECJ" -1.8 -nowarn -bootclasspath "$AJ" -d "$OUT/classes" \
  $(find "$OUT/gen" -name '*.java') $(find "$SRC/java" -name '*.java')

echo "[4/6] 转换为 dex"
"$BT/d8" --lib "$AJ" --min-api 21 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

echo "[5/6] 打包 + 对齐"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -u ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[6/6] 签名"
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KSP" --key-pass "pass:$KSP" \
  --min-sdk-version 21 --out 周师课表.apk "$OUT/aligned.apk"
"$BT/apksigner" verify 周师课表.apk
echo "完成：$(pwd)/周师课表.apk"
