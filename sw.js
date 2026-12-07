/* 世界时钟 Service Worker：缓存应用外壳，离线时仍可打开页面并在本地计算显示时间。
   本文件位于 assets/ 目录下，缓存路径均相对于本文件位置解析（../ 即站点根目录）。 */
var CACHE_NAME = "world-clock-v1";

function appUrl(path) {
  return new URL(path, self.location.href).toString();
}

/* 预缓存：首页 + 清单 + 图标 + 赞助弹窗用到的二维码图片 */
var CORE_ASSETS = [
  appUrl("../"),
  appUrl("../index.html"),
  appUrl("manifest.json"),
  appUrl("assets/icon-192.png"),
  appUrl("assets/icon-512.png"),
  appUrl("assets/icon-maskable-512.png"),
  appUrl("assets/apple-touch-icon.png"),
  appUrl("assets/wise-qr.jpg")
];

self.addEventListener("install", function (event) {
  event.waitUntil(
    caches.open(CACHE_NAME).then(function (cache) {
      /* 单个资源失败不阻断其余资源的缓存 */
      return Promise.all(CORE_ASSETS.map(function (url) {
        return cache.add(url).catch(function () { /* 忽略单个失败 */ });
      }));
    }).then(function () {
      return self.skipWaiting();
    })
  );
});

self.addEventListener("activate", function (event) {
  event.waitUntil(
    caches.keys().then(function (keys) {
      return Promise.all(keys.map(function (key) {
        if (key !== CACHE_NAME) return caches.delete(key);
      }));
    }).then(function () {
      return self.clients.claim();
    })
  );
});

self.addEventListener("fetch", function (event) {
  var request = event.request;
  if (request.method !== "GET") return;

  var url = new URL(request.url);

  /* 页面导航：网络优先，离线时回退到缓存的首页（时间由页面在本地计算，离线照常走字） */
  if (request.mode === "navigate") {
    event.respondWith(
      fetch(request).then(function (response) {
        var copy = response.clone();
        caches.open(CACHE_NAME).then(function (cache) {
          cache.put(appUrl("../index.html"), copy);
        });
        return response;
      }).catch(function () {
        return caches.match(appUrl("../index.html"), { ignoreSearch: true })
          .then(function (cached) {
            return cached || caches.match(appUrl("../"), { ignoreSearch: true });
          });
      })
    );
    return;
  }

  /* 跨源请求（如 Open-Meteo 天气接口）不拦截，走网络；离线失败时页面自带重试/不可用提示 */
  if (url.origin !== self.location.origin) return;

  /* 同源静态资源：缓存优先，后台顺带更新 */
  event.respondWith(
    caches.match(request, { ignoreSearch: true }).then(function (cached) {
      var network = fetch(request).then(function (response) {
        if (response && response.status === 200) {
          var copy = response.clone();
          caches.open(CACHE_NAME).then(function (cache) {
            cache.put(request, copy);
          });
        }
        return response;
      }).catch(function () {
        return cached;
      });
      return cached || network;
    })
  );
});
