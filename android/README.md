# Android App

世界时钟的安卓 WebView 封装，打开 <https://time.zhfl.eu.cc>。

- 包名：`cc.eu.zhfl.time`
- 版本：1.0.0（versionCode 1）
- 最低安卓：API 21，目标 API 34
- 权限：仅 INTERNET、ACCESS_NETWORK_STATE

## 安装

直接安装 `world-clock.apk`，手机上允许“安装未知来源应用”即可。
注意：随仓库提供的 APK 是 debug 测试签名，仅供侧载，不能上架 Google Play。

## 从源码构建（无 Gradle 方式）

需要 JDK 17 与 Android SDK（platform-tools、platforms;android-34、build-tools;34.0.0）：

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
aapt2 compile --dir res -o compiled.zip
aapt2 link -o app-unsigned.apk -I $ANDROID_HOME/platforms/android-34/android.jar \
  --manifest AndroidManifest.xml --java gen compiled.zip
javac -d classes -cp $ANDROID_HOME/platforms/android-34/android.jar \
  $(find src gen -name '*.java')
d8 --lib $ANDROID_HOME/platforms/android-34/android.jar \
  --output . $(find classes -name '*.class')
zipalign -f 4 app-unsigned.apk app-aligned.apk
apksigner sign --ks debug.keystore --ks-pass pass:android \
  --key-pass pass:android --ks-key-alias androiddebugkey app-aligned.apk
```

正式发布请用自己的 release keystore 重新签名，不要用 debug.keystore。
