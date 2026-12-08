# 世界时钟 World Clock

全球 243 个国家和地区、7304 个城市的当前本地时间与实时天气，每秒自动更新。

在线演示：<https://time.zhfl.eu.cc>

World Clock for 243 countries & territories and 7,304 cities, with live local time and real-time weather, updating every second.

## 功能

- 顶部大时钟按打开网页的 IP 显示所在城市时间（定位不到时显示所在区域最大城市，再不行显示北京），附纽约、伦敦、柏林、东京、悉尼快捷时间
- 按大洲分组浏览 243 个国家和地区；中国按省、地级市、县区三级展开（3393 条），美国等 9 国按全国前 30 + 各省前 5，日本等 24 国按全国前 20，其余国家按前 10；中国香港、中国澳门点开直接是 1 个城市，中国台湾单独列出、下面是 22 个市/县（不显示乡镇一级）
- 每张城市卡片显示当地时间、日期星期、UTC 偏移、日夜、与北京的时差
- 实时天气（Open-Meteo）：温度、天气状况、体感、湿度、风速，按需加载
- 19 种界面语言，右上角切换；阿拉伯语自动切换为 RTL
- 搜索城市 / 国家；国家下拉框按英文 A–Z 排序
- 可安装为 PWA：添加到手机主屏幕，离线也能打开看时间
- 安卓 APK：见 `android/world-clock.apk`，或点页面右上角“下载 App”
- 赞助：页面右上角“赞助”弹窗，微信 `Acsterr`、Wise `@fenglinz11`

## 本地运行

纯静态页面，无需构建、无需后端，直接用任意静态服务器打开 `index.html`：

```bash
python3 -m http.server 8000
# 打开 http://localhost:8000
```

也可以直接部署到 Cloudflare Workers / GitHub Pages / Netlify 等静态托管。

## 部署到 Cloudflare Workers（示例）

Worker 脚本按请求路径返回对应文件，其余路径返回 `index.html`：

- `/`、`/index.html` → `index.html`
- `/manifest.json`、`/sw.js`、`/assets/*` → 对应文件
- `/world-clock.apk` → `android/world-clock.apk`

## 安卓 APK

`android/` 目录包含 WebView 封装源码（`AndroidManifest.xml`、`MainActivity.java`）和已签名的测试版 APK（`world-clock.apk`，包名 `cc.eu.zhfl.time`，版本 1.1.0（versionCode 2），debug 签名，仅供侧载安装，不可用于上架应用商店）。App 本身是 WebView 壳，打开 <https://time.zhfl.eu.cc>，内容随网站实时更新。

构建方法见 `android/README.md`。

## 技术

- 单文件前端 `index.html`，时间由浏览器按 IANA 时区数据库在本地计算，自动处理夏令时
- 天气数据：[Open-Meteo](https://open-meteo.com/)（Geocoding + Forecast API，懒加载）
- PWA：`manifest.json` + `sw.js`（Service Worker，离线缓存首页）

## 开源协议

MIT License，见 [LICENSE](LICENSE)。
