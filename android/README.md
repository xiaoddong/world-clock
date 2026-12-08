# Android App

世界时钟的安卓 WebView 封装，打开 <https://time.zhfl.eu.cc>。

- 包名：`cc.eu.zhfl.time`
- 版本：1.1.0（versionCode 2）
- 最低安卓：API 21，目标 API 34
- 权限：仅 INTERNET、ACCESS_NETWORK_STATE

## 安装

直接安装 `world-clock.apk`，手机上允许“安装未知来源应用”即可。
注意：随仓库提供的 APK 是 debug 测试签名，仅供侧载，不能上架 Google Play。

## 从源码构建（无 Gradle 方式）

需要 JDK 17 与 Android SDK（platform-tools、platforms;android-34、build-tools;34.0.0）：

```bash
export PATH=/path/to/jdk-17/bin:$PATH
BT=$ANDROID_HOME/build-tools/34.0.0
JAR=$ANDROID_HOME/platforms/android-34/android.jar
# 1. 打包资源（版本号在命令行指定；R.java 生成在 gen/）
$BT/aapt package -f -M AndroidManifest.xml -S res -I $JAR -J gen \
  --version-code 2 --version-name 1.1.0 -F app-unsigned.apk
# 2. 编译 Java
javac --release 8 -cp $JAR -d classes src/cc/eu/zhfl/time/MainActivity.java gen/R.java
# 3. 转 dex 并加入 APK
$BT/d8 --output dex --lib $JAR classes/cc/eu/zhfl/time/*.class
$BT/aapt add app-unsigned.apk dex/classes.dex
# 4. 对齐并用同一 debug.keystore 签名（升级安装必须用同一个签名）
$BT/zipalign -f 4 app-unsigned.apk app-aligned.apk
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android \
  --key-pass pass:android --ks-key-alias androiddebugkey \
  --out world-clock.apk app-aligned.apk
$BT/apksigner verify world-clock.apk
```

正式发布请用自己的 release keystore 重新签名，不要用 debug.keystore。
