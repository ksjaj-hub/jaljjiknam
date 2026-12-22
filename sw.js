// 저장해 둔 파일을 먼저 보여주고, 뒤에서 새 파일을 받아 다음에 열 때 씁니다.
const CACHE = "jaljjiknam";
const SCENES = ["fullbody", "halfbody", "cafe", "landscape", "night", "backlight", "group",
  "nature", "sunset", "street", "building", "city", "room", "food", "space", "candid", "back"];
const FILES = [
  "./", "index.html", "styles.css", "content.js", "guide.js", "live.js", "app.js", "manifest.webmanifest",
  "images/icon-180.png", "images/icon-192.png", "images/icon-512.png",
  ...SCENES.flatMap((s) => [`images/${s}-good.svg`, `images/${s}-bad.svg`]),
];

self.addEventListener("install", (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(FILES)));
});

self.addEventListener("fetch", (event) => {
  const url = new URL(event.request.url);
  if (event.request.method !== "GET" || url.origin !== location.origin) return;

  event.respondWith(caches.open(CACHE).then(async (cache) => {
    const saved = await cache.match(event.request, { ignoreSearch: true });
    if (saved && url.pathname.includes("/vendor/")) return saved; // 버전별 폴더라 바뀌지 않음
    const fresh = fetch(event.request, { cache: "no-cache" }).then((response) => {
      if (response.ok) event.waitUntil(cache.put(url.origin + url.pathname, response.clone()));
      return response;
    });
    if (!saved) return fresh;
    event.waitUntil(fresh.catch(() => {})); // 오프라인이면 저장본만 사용
    return saved;
  }));
});
