"""가상 기기에서 실제로 켜 보는 시험. GitHub Actions에서 실행해요."""
import os, re, subprocess, sys, time
import urllib.request
from PIL import Image

PKG = "io.github.ksjajhub.jaljjiknam"
OUT = "shots"
os.makedirs(OUT, exist_ok=True)
failed = []

def adb(*a, check=True):
    return subprocess.run(["adb", *a], capture_output=True, text=True, timeout=60, check=check).stdout

def shot(name):
    with open(f"{OUT}/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout)

def tap(label):
    for _ in range(8):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
        xml = adb("shell", "cat", "/sdcard/ui.xml", check=False)
        m = re.search(r'(?:text|content-desc)="%s"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(label), xml)
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            return True
        time.sleep(1)
    print("못 찾음:", label)
    return False

def last():
    lines = [l for l in adb("logcat", "-d", "-v", "raw", "-s", "jaljjiknam").splitlines() if l and not l.startswith("---")]
    return lines[-1] if lines else ""

def expect(name, want, seconds=12):
    end = time.time() + seconds
    while time.time() < end and want not in last():
        time.sleep(.5)
    time.sleep(1)
    got = last()
    ok = want in got
    print("OK  " if ok else "FAIL", name, "|", got)
    if not ok: failed.append(name)
    shot(name)

w, h = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
print("screen", w, h, "sdk", adb("shell", "getprop", "ro.build.version.sdk").strip())
urllib.request.urlretrieve("https://storage.googleapis.com/mediapipe-assets/pose.jpg", "pose.jpg")
photo = Image.open("pose.jpg").convert("RGB")

def screen(name, scale, center):
    """위아래가 검은 카메라 화면 흉내. scale: 3:4 미리보기 높이에 대한 사람 키 비율"""
    tall = w * 4 // 3
    view = Image.new("RGB", (w, tall), (120, 170, 215))
    k = scale * tall / 400
    p = photo.resize((int(1000 * k), int(667 * k)))
    view.paste(p, (int(w / 2 - 495 * k), int(center * tall - 438 * k)))
    full = Image.new("RGB", (w, h))
    full.paste(view, (0, int((h - tall) * .35)))
    full.save(name)
    adb("push", name, f"/sdcard/Android/data/{PKG}/files/{name}")

def open_image(name):
    adb("shell", "am", "start", "-f", "0x14008000", "-n", f"{PKG}/.TestScreen", "--es", "image", name)

adb("install", "-r", "-g", sys.argv[1])
adb("shell", "appops", "set", PKG, "SYSTEM_ALERT_WINDOW", "allow")
adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed")
adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
time.sleep(2)
adb("shell", "mkdir", "-p", f"/sdcard/Android/data/{PKG}/files", check=False)
screen("good.png", .72, .5)
screen("far.png", .4, .5)
shot("01-home")
adb("logcat", "-c")
tap("전신")
tap("Start")
time.sleep(6)
shot("02-camera-app")
print("front:", re.findall(r"topResumedActivity=.*", adb("shell", "dumpsys", "activity", "activities"))[:1])
adb("emu", "sensor", "set", "acceleration", "0:9.81:0")
open_image("good.png"); expect("03-good", "좋아요")
adb("emu", "sensor", "set", "acceleration", "1.4:9.7:0"); expect("04-roll", "기울었어요")
adb("emu", "sensor", "set", "acceleration", "0:9.81:0"); expect("05-level-again", "좋아요")
open_image("far.png"); expect("06-far", "다가가세요")
dp = int(re.findall(r"\d+", adb("shell", "wm", "density"))[-1]) / 160
adb("shell", "input", "tap", str(int(w - 40 * dp)), str(int((h - w * 4 // 3) * .35 - 30 * dp)))  # 안내 옆의 ✕
time.sleep(3)
shot("07-closed")
alive = PKG + "/.GuideService" in adb("shell", "dumpsys", "activity", "services", PKG)
print("OK   닫기" if not alive else "FAIL 닫기")
if alive: failed.append("close")
crash = adb("logcat", "-d", "-b", "crash")
if PKG in crash: print(crash[-4000:]); failed.append("crash")
print(adb("logcat", "-d", "-s", "jaljjiknam:E", "AndroidRuntime:E")[-3000:])
sys.exit(1 if failed else 0)
