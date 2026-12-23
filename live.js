/* 실시간 가이드: 카메라 영상은 이 폰 안에서만 분석하고 어디에도 보내지 않아요. */
const POSE = "./vendor/mediapipe-1.5.0/";
const WIDE = 0.667; // 폰 기본(1배) 카메라의 긴 쪽 시야각 절반의 탄젠트. 26mm 렌즈 기준 근삿값

let stopLive = () => {};
let detectorReady; // 한 번 받은 분석 도구는 계속 써요

function getDetector() {
  detectorReady ??= (async () => {
    const { FilesetResolver, PoseLandmarker } = await import(`${POSE}vision_bundle.mjs`);
    const files = await FilesetResolver.forVisionTasks(new URL(POSE, location.href).href.slice(0, -1));
    const make = (delegate) => PoseLandmarker.createFromOptions(files, {
      baseOptions: { modelAssetPath: `${POSE}pose_landmarker_lite.task`, delegate },
      runningMode: "VIDEO",
    });
    return make("GPU").catch(() => make("CPU"));
  })();
  detectorReady.catch(() => { detectorReady = undefined; }); // 실패하면 다음에 다시 시도
  return detectorReady;
}

function readPerson(points, light) {
  if (!points) return null;
  const mid = (a, b, key = "y") => (points[a][key] + points[b][key]) / 2;
  const eye = mid(2, 5);
  const shoulder = mid(11, 12);
  // 고개를 돌리면 코가 두 귀의 가운데에서 벗어나요
  const ears = Math.max(Math.abs(points[7].x - points[8].x), 0.001);
  return {
    x: mid(11, 12, "x"),
    left: Math.min(points[11].x, points[12].x),
    right: Math.max(points[11].x, points[12].x),
    top: eye - (shoulder - eye) * 0.75, // 정수리는 눈과 어깨 거리로 짐작
    eye,
    shoulder,
    hip: mid(23, 24),
    foot: Math.max(points[29].y, points[30].y, points[31].y, points[32].y),
    light,
    turn: Math.min(2, Math.abs(points[0].x - mid(7, 8, "x")) / ears),
    facing: (points[11].x - points[12].x) * 0.75 / Math.max(mid(23, 24) - shoulder, 0.01), // 0.75: 세로 3:4 화면
  };
}

// 중력 방향으로 기울기를 재요. 아이폰과 안드로이드는 부호가 반대라 세로로 들었을 때를 기준으로 맞춥니다.
function readTilt(gravity, state) {
  const { x, y, z } = gravity;
  if (x == null || Math.hypot(x, y, z) < 1) return null;
  const upright = Math.abs(y) > Math.abs(x);
  if (upright && Math.abs(y) > 4) state.sign = Math.sign(y); // 눕혔을 때는 전 값을 유지
  const down = z * state.sign;
  return {
    upright,
    roll: Math.atan(upright ? x / y : -y / x) * 180 / Math.PI,
    pitch: Math.atan2(down, Math.hypot(x, y)) * 180 / Math.PI,
  };
}

function liveView(scene) {
  const rule = LIVE[scene.id];
  const needsPerson = NEEDS_PERSON.includes(rule.kind);
  const guides = scene.guides.map((g) => `<span style="top:${g.y}%"><b>${g.text}</b></span>`).join("");

  app.innerHTML = `
    ${header(`${scene.name} 실시간`, scene.id, `
      <div class="toggle" role="group" aria-label="배율" hidden>
        <button type="button" data-zoom="1" aria-pressed="false">1배</button>
        <button type="button" data-zoom="2" aria-pressed="false">2배</button>
      </div>`)}
    <section class="live-start">
      <h2>카메라를 켜면 바로 알려 줘요</h2>
      <p>화면에 나오는 한 문장만 따라 하세요. 다 맞으면 노란색으로 바뀌어요.</p>
      <p>영상은 폰 밖으로 나가지 않아요. ${needsPerson ? "처음 한 번은 분석 도구 20MB를 받으니 와이파이에서 켜 두면 좋아요." : ""}</p>
      <p class="photo-error" role="alert"></p>
      <button type="button" class="main-button">카메라 켜기</button>
    </section>
    <section class="live" hidden>
      <p class="advice" role="status"></p>
      <div class="view"><video playsinline muted></video><div class="guides">${guides}</div><i class="level" hidden></i></div>
      <button type="button" class="shutter" aria-label="사진 찍기"></button>
    </section>
    <section class="taken" hidden>
      <img alt="방금 찍은 사진">
      <button type="button" class="main-button" data-do="save">사진 저장하기</button>
      <button type="button" class="main-button is-quiet" data-do="again">다시 찍기</button>
      <p class="private">더 좋은 화질이 필요하면 같은 자리에서 기본 카메라로 한 장 더 찍으세요.</p>
    </section>`;

  const $ = (selector) => app.querySelector(selector);
  const video = $("video");
  const view = $(".view");
  const advice = $(".advice");
  const level = $(".level");
  const error = $(".live-start .photo-error");
  const canvas = document.createElement("canvas");
  const pen = canvas.getContext("2d", { willReadFrequently: true });

  let stream, detector, timer, wakeLock, shotUrl = "", shotFile;
  let running = false;
  let person = null, phone = null, missed = 0;
  let zoom = 1, cropZoom = 1, baseZoom = 1;
  let shown, waiting, waitingSince = 0;
  const tiltState = { sign: 1 };

  const onMotion = (event) => {
    const g = event.accelerationIncludingGravity;
    const now = g && readTilt(g, tiltState);
    if (!now) return;
    const jolt = Math.abs(Math.hypot(g.x, g.y, g.z) - 9.81);
    const mix = (key, value, k) => (phone ? phone[key] + (value - phone[key]) * k : value);
    phone = { upright: now.upright, roll: mix("roll", now.roll, 0.15), pitch: mix("pitch", now.pitch, 0.15), shake: mix("shake", jolt, 0.08) };
  };

  function stop() {
    running = false;
    clearTimeout(timer);
    window.removeEventListener("devicemotion", onMotion);
    document.removeEventListener("visibilitychange", onHide);
    stream?.getTracks().forEach((t) => t.stop());
    wakeLock?.release().catch(() => {});
    if (shotUrl) URL.revokeObjectURL(shotUrl);
    stopLive = () => {};
  }
  const onHide = () => { if (document.hidden && running) { stop(); liveView(scene); } };
  let cancelled = false;
  stopLive = () => { cancelled = true; stop(); };

  // 화면에 보이는 부분만 잘라서 그려요 (가운데 3:4, 배율 반영)
  function visible() {
    const { videoWidth: w, videoHeight: h } = video;
    const tall = h >= w;
    const ratio = tall ? 3 / 4 : 4 / 3;
    const sw = Math.min(w, h * ratio) / cropZoom;
    const sh = sw / ratio;
    const half = WIDE * (tall ? 1 : h / w) * (sh / h) / (zoom / cropZoom);
    return { tall, sw, sh, sx: (w - sw) / 2, sy: (h - sh) / 2, half };
  }

  async function setZoom(value) {
    const track = stream.getVideoTracks()[0];
    const range = track.getCapabilities?.().zoom;
    zoom = value;
    cropZoom = value; // 렌즈 배율을 못 바꾸면 화면을 잘라서 확대
    if (range && baseZoom * value <= range.max) {
      try {
        await track.applyConstraints({ advanced: [{ zoom: baseZoom * value }] });
        cropZoom = 1;
      } catch { /* 잘라서 확대 */ }
    }
    video.style.transform = `scale(${cropZoom})`;
    app.querySelectorAll("[data-zoom]").forEach((b) => b.setAttribute("aria-pressed", String(+b.dataset.zoom === value)));
  }

  function faceLight(points) {
    const r = Math.max(4, Math.abs(points[2].x - points[5].x) * canvas.width);
    const x = Math.round(points[0].x * canvas.width - r), y = Math.round(points[0].y * canvas.height - r);
    const { data } = pen.getImageData(x, y, Math.ceil(r * 2), Math.ceil(r * 2));
    let sum = 0, n = 0;
    for (let i = 0; i < data.length; i += 4) {
      if (!data[i + 3]) continue; // 화면 밖
      sum += data[i] * 0.3 + data[i + 1] * 0.59 + data[i + 2] * 0.11;
      n += 1;
    }
    return n ? sum / n : 255;
  }

  function show(text) {
    // 문장이 깜빡이지 않게 0.5초 이어질 때만 바꿔요
    if (text === shown) { waiting = undefined; return; }
    const now = performance.now();
    if (waiting !== text) { waiting = text; waitingSince = now; }
    if (shown !== undefined && now - waitingSince < 500) return;
    shown = text;
    advice.textContent = text ?? rule.ready ?? "좋아요. 지금 찍으세요";
    app.classList.toggle("is-ready", text === null);
    if (text === null) navigator.vibrate?.(60);
  }

  function tick() {
    if (!running) return;
    const started = performance.now();
    if (video.videoWidth) {
      const v = visible();
      view.style.setProperty("--ratio", v.tall ? 0.75 : 4 / 3);
      if (needsPerson && detector) {
        canvas.width = v.tall ? 384 : 512;
        canvas.height = v.tall ? 512 : 384;
        pen.drawImage(video, v.sx, v.sy, v.sw, v.sh, 0, 0, canvas.width, canvas.height);
        const all = detector.detectForVideo(canvas, started).landmarks;
        const isGroup = rule.kind === "group";
        const next = isGroup ? together(all.map((p) => readPerson(p, 255))) : readPerson(all[0], all[0] && faceLight(all[0]));
        if (!next) { missed += 1; if (missed > 4) person = null; }
        else {
          missed = 0;
          if (person && !isGroup) for (const key in next) next[key] = person[key] + (next[key] - person[key]) * 0.5;
          person = next;
        }
      }
      level.hidden = !phone || rule.kind === "flat";
      if (phone) level.style.transform = `rotate(${phone.roll}deg)`;
      show(needsPerson && !detector ? "분석 도구를 받는 중이에요" : rule.kind !== "flat" && v.tall && phone && !phone.upright ? "폰을 세로로 드세요"
        : advise(rule, person, phone, v.half));
    }
    timer = setTimeout(tick, Math.max(30, 120 - (performance.now() - started)));
  }

  $(".live-start button").addEventListener("click", async (event) => {
    const button = event.currentTarget;
    button.disabled = true;
    error.textContent = "";
    try {
      if (!navigator.mediaDevices?.getUserMedia) throw new Error("unsupported");
      // 아이폰은 버튼을 누른 순간에만 기울기 센서 허락을 물을 수 있어요
      const motion = window.DeviceMotionEvent?.requestPermission?.().catch(() => "denied");
      stream = await navigator.mediaDevices.getUserMedia({
        audio: false,
        video: { facingMode: { ideal: "environment" }, width: { ideal: 1920 }, height: { ideal: 1440 } },
      });
      await motion;
      if (cancelled) { stream.getTracks().forEach((t) => t.stop()); return; }
      window.addEventListener("devicemotion", onMotion);
      document.addEventListener("visibilitychange", onHide);
      video.srcObject = stream;
      await video.play();
      baseZoom = stream.getVideoTracks()[0].getSettings?.().zoom || 1;
      $(".live-start").hidden = true;
      $(".live").hidden = $(".toggle").hidden = false;
      await setZoom(rule.zoom);
      running = true;
      tick();
      navigator.wakeLock?.request("screen").then((lock) => { if (running) wakeLock = lock; else lock.release(); }).catch(() => {});
      if (needsPerson) {
        getDetector().then(async (d) => { await d.setOptions({ numPoses: rule.kind === "group" ? 5 : 1 }); detector = d; }, () => {
          if (!running) return;
          stop();
          liveView(scene);
          app.querySelector(".photo-error").textContent = "분석 도구를 받지 못했어요. 인터넷 연결을 확인하고 다시 켜세요.";
        });
      }
    } catch (e) {
      stream?.getTracks().forEach((t) => t.stop());
      button.disabled = false;
      error.textContent = e.name === "NotAllowedError"
        ? "카메라가 막혀 있어요. 브라우저의 사이트 설정에서 카메라를 허용하세요."
        : e.name === "NotFoundError" ? "카메라를 찾지 못했어요. 폰에서 열어 주세요."
        : "여기서는 카메라를 켤 수 없어요. Safari나 Chrome에서 열어 주세요.";
    }
  });

  app.querySelectorAll("[data-zoom]").forEach((b) => b.addEventListener("click", () => setZoom(+b.dataset.zoom)));

  $(".shutter").addEventListener("click", () => {
    const v = visible();
    const photo = document.createElement("canvas");
    photo.width = Math.round(v.sw);
    photo.height = Math.round(v.sh);
    photo.getContext("2d").drawImage(video, v.sx, v.sy, v.sw, v.sh, 0, 0, photo.width, photo.height);
    photo.toBlob((blob) => {
      if (!blob || !running) return;
      running = false;
      clearTimeout(timer);
      shotFile = new File([blob], `jaljjiknam-${Date.now()}.jpg`, { type: "image/jpeg" });
      if (shotUrl) URL.revokeObjectURL(shotUrl);
      shotUrl = URL.createObjectURL(shotFile);
      $(".taken img").src = shotUrl;
      $(".live").hidden = $(".toggle").hidden = true;
      $(".taken").hidden = false;
    }, "image/jpeg", 0.95);
  });

  $("[data-do=save]").addEventListener("click", async () => {
    // 폰에서는 공유 창의 "이미지 저장"이 사진 앱에 넣는 방법이에요
    if (navigator.canShare?.({ files: [shotFile] })) {
      await navigator.share({ files: [shotFile] }).catch(() => {});
      return;
    }
    const link = document.createElement("a");
    link.href = shotUrl;
    link.download = shotFile.name;
    link.click();
  });

  $("[data-do=again]").addEventListener("click", () => {
    $(".taken").hidden = true;
    $(".live").hidden = $(".toggle").hidden = false;
    person = null;
    shown = undefined;
    running = true;
    tick();
  });
}
