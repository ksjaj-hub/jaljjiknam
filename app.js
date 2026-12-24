// 주소 끝의 #이름으로 화면을 바꿔요. 그래서 폰의 뒤로 가기 버튼이 그대로 작동합니다.
//   #            첫 화면 (사람)
//   #background  첫 화면 (배경), #insta 첫 화면 (인스타)
//   #fullbody    촬영 카드
//   #live/fullbody   실시간 가이드
//   #check/fullbody  사진 점검
//   #phone       폰 설정
//   #allow/fullbody  화면을 읽기 전 설명과 동의 (갤럭시 앱에서만)
const app = document.getElementById("app");
const native = window.JaljjikApp; // 갤럭시 앱 안에서 열렸을 때만 있어요

// 저장이 막힌 브라우저에서도 앱은 계속 쓸 수 있게 해요.
function load(key, fallback) {
  try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; }
}
function save(key, value) {
  try { localStorage.setItem(key, JSON.stringify(value)); } catch { /* 저장만 건너뜀 */ }
}

const header = (title, back, extra = "") => `
  <header class="card-head">
    <a href="#${back}" aria-label="뒤로">
      <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7"/></svg>
    </a>
    <h1>${title}</h1>${extra}
  </header>`;

/* 첫 화면 */
if (native && !load("phone", "")) save("phone", "galaxy");

function phoneReady() {
  const phone = PHONES[load("phone", "")];
  const done = load("done", []);
  return Boolean(phone) && phone.items.every((item) => done.includes(item.id));
}

const homeOf = (group) => (group === "people" ? "" : group);

function homeView(group) {
  const items = SCENES.filter((s) => s.group === group).map((s) => `
    <li><a href="#${s.id}"><img src="${s.good.image}" alt=""${s.crop ? ` style="object-position:${s.crop}"` : ""}><strong>${s.name}</strong></a></li>`).join("");
  const tab = (id, name) => `<a href="#${homeOf(id)}" ${id === group ? 'aria-current="page"' : ""}>${name}</a>`;

  app.innerHTML = `
    <header class="home-head">
      <p class="brand">잘찍남</p>
      <h1>지금 뭐 찍어요?</h1>
      <p>전문가 기준을 보고 기본 카메라로 찍으세요.</p>
      <nav class="tabs" aria-label="찍을 대상">${tab("people", "사람")}${tab("background", "배경")}${tab("insta", "인스타")}</nav>
    </header>
    <a class="setup" href="#phone">${phoneReady() ? "폰 설정 다시 보기" : "처음이면 폰 설정부터 하세요"}</a>
    <ul class="scenes">${items}</ul>
    <a class="policy" href="privacy.html">개인정보처리방침</a>`;
}

/* 촬영 카드 */
function shotView(shot) {
  const notes = shot.notes.map((n) => `<li style="top:${n.y}%">${n.text}</li>`).join("");
  return `
    <div class="finder"><img src="${shot.image}" alt="${shot.alt}"></div>
    <ul class="notes">${notes}</ul>`;
}

function sceneView(scene) {
  const steps = scene.steps.map((s) => `<li><strong>${s.do}</strong><span>${s.why}</span></li>`).join("");
  const pros = scene.pros.map((p) => `
    <li><p>${p.tip}</p><a href="${p.link}" target="_blank" rel="noopener">${p.who}</a></li>`).join("");

  app.innerHTML = `
    ${header(scene.name, homeOf(scene.group), `
      <div class="toggle" role="group" aria-label="비교해서 보기">
        <button type="button" data-shot="good" aria-pressed="true">이렇게</button>
        <button type="button" data-shot="bad" aria-pressed="false">이러면 안 돼요</button>
      </div>`)}
    <section class="shot" aria-live="polite">${shotView(scene.good)}</section>
    <ol class="steps">${steps}</ol>
    <section class="say">${scene.say
      ? `<h2>이렇게 말해 보세요</h2><p>“${scene.say}”</p>`
      : `<h2>이 순간에 찍으세요</h2><p>${scene.moment}</p>`}</section>
    <section class="mistake"><h2>흔한 실수</h2><p>${scene.mistake}</p></section>
    ${scene.group === "insta" ? `<section class="upload"><h2>인스타에 올릴 때</h2><ul>${UPLOAD.tips.map((tip) => `<li>${tip}</li>`).join("")}</ul>
      <a href="${UPLOAD.link}" target="_blank" rel="noopener">${UPLOAD.who}</a></section>` : ""}
    <a class="main-button" href="#live/${scene.id}">실시간 가이드 켜기</a>
    <a class="main-button is-quiet" href="#check/${scene.id}">찍은 사진 점검하기</a>
    <section class="pros"><h2>이 카드의 전문가 기준</h2><ul>${pros}</ul></section>`;

  if (native) { // 갤럭시 앱에서는 기본 카메라를 열고 그 위에 안내를 띄워요
    const start = app.querySelector('a[href^="#live/"]');
    start.textContent = "기본 카메라로 안내받기";
    start.addEventListener("click", (event) => {
      event.preventDefault();
      if (load("consent", 0) === CONSENT) startNative(scene);
      else location.hash = `allow/${scene.id}`;
    });
  }

  const buttons = app.querySelectorAll("[data-shot]");
  buttons.forEach((button) => button.addEventListener("click", () => {
    const shot = app.querySelector(".shot");
    shot.innerHTML = shotView(scene[button.dataset.shot]);
    shot.classList.toggle("is-bad", button.dataset.shot === "bad");
    buttons.forEach((b) => b.setAttribute("aria-pressed", String(b === button)));
  }));
}

/* 화면을 읽기 전 설명과 동의. 내용을 바꾸면 CONSENT를 올려 다시 물어봐요. */
const CONSENT = 1;

function startNative(scene) {
  native.start(scene.id, JSON.stringify(SCENES.map(({ id, name, guides, say }) => ({ id, name, guides, say }))));
}

function allowView(scene) {
  app.innerHTML = `
    ${header("안내를 켜기 전에", scene.id)}
    <section class="allow">
      <h2>잘찍남이 폰 화면을 읽어요</h2>
      <p>카메라에 보이는 사람의 위치와 밝기, 폰의 기울기를 보고 촬영을 안내하려고요. 카메라를 쓰는 동안에는 화면 전체를 읽으니 그때 뜬 알림도 포함돼요.</p>
      <ul>
        <li><strong>카메라가 켜져 있을 때만 읽어요</strong>카메라를 닫으면 멈추고, 2분 동안 안 쓰면 안내가 꺼져요. 영상통화처럼 다른 앱이 카메라를 켜도 읽으니, 다 찍으면 ✕로 꺼 주세요.</li>
        <li><strong>저장하거나 보내지 않아요</strong>폰 안에서 바로 분석하고 버려요. 이 앱에는 인터넷 권한이 없어요.</li>
      </ul>
      <h2>이어서 허용할 것</h2>
      <ol>
        <li><strong>다른 앱 위에 표시</strong>카메라 위에 안내를 띄워요. 처음 한 번만 켜요.</li>
        <li><strong>알림</strong>알림에서 안내를 끌 수 있어요. 거절해도 돼요.</li>
        <li><strong>화면 공유</strong>안내를 켤 때마다 물어봐요.</li>
      </ol>
      <a class="policy" href="privacy.html">개인정보처리방침 보기</a>
    </section>
    <button type="button" class="main-button">동의하고 켜기</button>
    <a class="main-button is-quiet" href="#${scene.id}">동의하지 않기</a>`;
  app.querySelector("button.main-button").addEventListener("click", () => {
    save("consent", CONSENT);
    startNative(scene);
    history.back(); // 돌아왔을 때는 촬영 카드가 보이게
  });
}

/* 사진 점검: 사진은 이 화면에만 띄우고 어디에도 보내거나 저장하지 않아요. */
let photoUrl = "";

function dropPhoto() {
  if (photoUrl) URL.revokeObjectURL(photoUrl);
  photoUrl = "";
}

function checkView(scene) {
  const guides = scene.guides.map((g) => `<span style="top:${g.y}%"><b>${g.text}</b></span>`).join("");
  const questions = scene.checks.map((c, i) => `
    <li>
      <p id="q${i}">${c.q}</p>
      <div class="answers" role="group" aria-labelledby="q${i}">
        <button type="button" data-q="${i}" data-a="yes" aria-pressed="false">네</button>
        <button type="button" data-q="${i}" data-a="no" aria-pressed="false">아니요</button>
      </div>
    </li>`).join("");

  app.innerHTML = `
    ${header(`${scene.name} 사진 점검`, scene.id)}
    <section class="picker">
      <div class="photo" hidden><img alt="점검할 사진"><div class="guides">${guides}</div></div>
      <p class="photo-error" role="alert"></p>
      <label class="main-button"><input type="file" accept="image/*"><span>사진 고르기</span></label>
      <p class="private">사진은 폰 밖으로 나가지 않아요.</p>
    </section>
    <section class="review" hidden>
      <ul class="questions">${questions}</ul>
      <div class="result" aria-live="polite"></div>
    </section>`;

  const input = app.querySelector("input");
  const photo = app.querySelector(".photo");
  const img = photo.querySelector("img");
  const error = app.querySelector(".photo-error");
  const review = app.querySelector(".review");
  const result = app.querySelector(".result");
  const buttons = review.querySelectorAll("button");
  let answers = {};

  input.addEventListener("change", () => {
    if (!input.files[0]) return;
    dropPhoto();
    photoUrl = URL.createObjectURL(input.files[0]);
    img.src = photoUrl;
    input.value = ""; // 같은 사진을 다시 골라도 반응하게
  });

  img.addEventListener("load", () => {
    answers = {};
    result.innerHTML = "";
    buttons.forEach((b) => b.setAttribute("aria-pressed", "false"));
    error.textContent = "";
    photo.hidden = review.hidden = false;
    app.querySelector(".picker .main-button span").textContent = "다른 사진 고르기";
    app.querySelector(".picker").classList.add("has-photo");
  });

  img.addEventListener("error", () => {
    photo.hidden = review.hidden = true;
    error.textContent = "이 사진은 열 수 없어요. JPG나 PNG 사진을 골라 주세요.";
  });

  buttons.forEach((button) => button.addEventListener("click", () => {
    const { q, a } = button.dataset;
    answers[q] = a;
    review.querySelectorAll(`[data-q="${q}"]`).forEach((b) => {
      b.setAttribute("aria-pressed", String(b === button));
    });
    if (Object.keys(answers).length < scene.checks.length) return;

    const wrong = scene.checks.find((_, i) => answers[i] === "no");
    result.innerHTML = wrong
      ? `<h2>이것만 고쳐서 다시 찍으세요</h2><p>${wrong.fix}</p>`
      : "<h2>잘 찍었어요</h2><p>전문가 기준을 모두 지켰어요.</p>";
    result.scrollIntoView({ block: "nearest" });
  }));
}

/* 폰 설정 */
function phoneView() {
  const current = load("phone", "");
  const phone = PHONES[current];
  const done = load("done", []);

  const choices = Object.entries(PHONES).map(([id, p]) => `
    <button type="button" data-phone="${id}" aria-pressed="${id === current}">${p.name}</button>`).join("");
  const items = phone ? phone.items.map((item) => `
    <li><label>
      <input type="checkbox" value="${item.id}" ${done.includes(item.id) ? "checked" : ""}>
      <span><strong>${item.title}</strong>${item.how}</span>
    </label></li>`).join("") : "";

  app.innerHTML = `
    ${header("폰 설정", "")}
    <section class="phones">
      <h2>어떤 폰을 쓰세요?</h2>
      <div class="answers" role="group" aria-label="폰 종류">${choices}</div>
    </section>
    <ul class="todo">${items}</ul>
    ${phone ? '<p class="private">메뉴 이름은 폰 버전에 따라 조금 다를 수 있어요.</p><a class="main-button" href="#">찍으러 가기</a>' : ""}`;

  app.querySelectorAll("[data-phone]").forEach((button) => button.addEventListener("click", () => {
    if (button.dataset.phone === current) return;
    save("phone", button.dataset.phone);
    save("done", []); // 폰이 바뀌면 처음부터
    phoneView();
    app.querySelector(`[data-phone="${button.dataset.phone}"]`).focus();
  }));
  app.querySelectorAll("[type=checkbox]").forEach((box) => box.addEventListener("change", () => {
    save("done", [...app.querySelectorAll("[type=checkbox]:checked")].map((b) => b.value));
  }));
}

function render() {
  dropPhoto();
  stopLive();
  app.className = "";
  const [first, second] = location.hash.slice(1).split("/");
  const isCheck = first === "check";
  const isLive = first === "live";
  const isAllow = first === "allow" && Boolean(native);
  const scene = SCENES.find((s) => s.id === (isCheck || isLive || isAllow ? second : first));

  let title = "잘찍남";
  if (first === "phone") { phoneView(); title = "폰 설정 | 잘찍남"; }
  else if (scene && isCheck) { checkView(scene); title = `${scene.name} 사진 점검 | 잘찍남`; }
  else if (scene && isAllow) { allowView(scene); title = "안내를 켜기 전에 | 잘찍남"; }
  else if (scene && isLive) { liveView(scene); title = `${scene.name} 실시간 가이드 | 잘찍남`; }
  else if (scene) { sceneView(scene); title = `${scene.name} | 잘찍남`; }
  else homeView(["background", "insta"].includes(first) ? first : "people");

  document.title = title;
  window.scrollTo(0, 0);
}

window.addEventListener("hashchange", render);
render();

// 인터넷이 끊겨도 열리게 해요. 파일을 두 번 클릭해서 열었을 때는 쓸 수 없어 건너뜁니다.
if ("serviceWorker" in navigator && location.protocol !== "file:") {
  navigator.serviceWorker.register("sw.js").catch(() => {}); // 막힌 브라우저에서는 온라인으로만 씀
}
