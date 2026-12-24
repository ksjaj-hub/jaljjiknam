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

def tap(label, scroll=False, overlay=False):
    for _ in range(10):
        adb("shell", "uiautomator", "dump", *(["--windows"] if overlay else []), "/sdcard/ui.xml", check=False)
        xml = adb("shell", "cat", "/sdcard/ui.xml", check=False)
        m = re.search(r'(?:text|content-desc)="%s"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(label), xml)
        if m and int(m[4]) - int(m[2]) > 40 and int(m[4]) < h - 60:
            x1, y1, x2, y2 = map(int, m.groups())
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            return True
        if scroll: adb("shell", "input", "swipe", str(w // 2), str(h * 3 // 4), str(w // 2), str(h // 3), "300")
        time.sleep(1)
    print("못 찾음:", label)
    return False

def last():
    lines = [l for l in adb("logcat", "-d", "-v", "raw", "-s", "jaljjiknam").splitlines() if l and not l.startswith("---")]
    return lines[-1] if lines else ""

def expect(name, want, seconds=12):
    end = time.time() + seconds
    got = last()
    while time.time() < end and want not in got:
        time.sleep(.5)
        got = last()
    time.sleep(.7)
    ok = want in got
    print("OK  " if ok else "FAIL", name, "|", got)
    if not ok: failed.append(name)
    shot(name)

def serving():
    return PKG + "/.GuideService" in adb("shell", "dumpsys", "activity", "services", PKG)

def check(name, ok):
    print("OK  " if ok else "FAIL", name)
    if not ok: failed.append(name)

w, h = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
print("screen", w, h, "sdk", adb("shell", "getprop", "ro.build.version.sdk").strip())
urllib.request.urlretrieve("https://storage.googleapis.com/mediapipe-assets/pose.jpg", "pose.jpg")
photo = Image.open("pose.jpg").convert("RGB")

def screen(name, scale, center, sideways=False, at=.5):
    """위아래가 검은 카메라 화면 흉내. scale: 3:4 미리보기 높이에 대한 사람 키 비율"""
    tall = w * 4 // 3
    vw, vh = (tall, w) if sideways else (w, tall)
    view = Image.new("RGB", (vw, vh), (120, 170, 215))
    k = scale * vh / 400
    p = photo.resize((int(1000 * k), int(667 * k)))
    view.paste(p, (int(vw * at - 495 * k), int(center * vh - 438 * k)))
    if sideways: view = view.rotate(-90, expand=True)  # 폰의 오른쪽이 위
    full = Image.new("RGB", (w, h))
    full.paste(view, (0, int((h - tall) * .35)))
    full.save(name)
    adb("push", name, f"/sdcard/Android/data/{PKG}/files/{name}")

def camera_starts():
    return adb("logcat", "-d", "-v", "raw", "-s", "jaljjiknam").count("카메라 켜짐")

def open_image(name):
    """화면을 바꾸면 시험용 카메라가 껐다 켜져요. 그동안 열린 창은 닫히니, 다시 켜질 때까지 기다려요"""
    before = camera_starts()
    adb("shell", "am", "start", "-f", "0x14008000", "-n", f"{PKG}/.TestScreen", "--es", "image", name)
    end = time.time() + 8
    while time.time() < end and camera_starts() == before: time.sleep(.3)
    time.sleep(1)

adb("install", "-r", "-g", sys.argv[1])
adb("shell", "appops", "set", PKG, "SYSTEM_ALERT_WINDOW", "allow")
adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed")
adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
time.sleep(6)
adb("shell", "mkdir", "-p", f"/sdcard/Android/data/{PKG}/files", check=False)
screen("good.png", .72, .5)
screen("far.png", .4, .5)
screen("space.png", .36, .7, at=.667)
screen("bust.png", 1.6, .94)
one = photo.crop((230, 225, 770, 650)).resize((w // 2, w // 2 * 425 // 540))  # 두 사람이 멀찍이 선 사진
pair = Image.new("RGB", (w, w * 4 // 3), (120, 170, 215))
for x in (0, w // 2): pair.paste(one, (x, w // 2))
full = Image.new("RGB", (w, h)); full.paste(pair, (0, int((h - w * 4 // 3) * .35))); full.save("pair.png")
adb("push", "pair.png", f"/sdcard/Android/data/{PKG}/files/pair.png")
screen("side.png", .72, .5, sideways=True)
shot("01-home")
adb("logcat", "-c")
tap("전신")
time.sleep(2)
shot("01b-card")
tap("기본 카메라로 안내받기", scroll=True)
time.sleep(2)
shot("01c-allow")
check("동의 전에는 안 켜짐", not serving())
tap("동의하고 켜기", scroll=True)
time.sleep(3)
shot("01d-share")
tap("Start")
time.sleep(6)
shot("02-camera-app")
print("front:", re.findall(r"topResumedActivity=.*", adb("shell", "dumpsys", "activity", "activities"))[:1])
adb("emu", "sensor", "set", "acceleration", "0:9.81:0")
open_image("good.png"); expect("03-good", "좋아요"); expect("03b-say", "한쪽 발만")
adb("emu", "sensor", "set", "acceleration", "1.4:9.7:0"); expect("04-roll", "기울었어요")
adb("emu", "sensor", "set", "acceleration", "0:9.81:0"); expect("05-level-again", "좋아요")
open_image("far.png"); expect("06-far", "다가가세요")
adb("emu", "sensor", "set", "acceleration", "0:9.4:-2.6"); expect("06b-low", "올리세요")
adb("emu", "sensor", "set", "acceleration", "9.81:0:0")
open_image("side.png"); expect("06c-side", "좋아요")
adb("emu", "sensor", "set", "acceleration", "9.7:1.4:0"); expect("06d-side-roll", "기울었어요")

# 카메라를 닫지 않고 장면 바꾸기
adb("emu", "sensor", "set", "acceleration", "0:9.81:0")
open_image("pair.png"); time.sleep(3)
tap("장면 바꾸기", overlay=True); time.sleep(1); shot("08-panel")
tap("단체", overlay=True); expect("08b-group", "붙")
tap("장면 바꾸기", overlay=True); time.sleep(1); tap("음식", overlay=True)
adb("emu", "sensor", "set", "acceleration", "0:7:7"); expect("08c-food", "바로 위에서")
adb("emu", "sensor", "set", "acceleration", "0:0.1:9.81"); expect("08d-food-flat", "좋아요")
tap("장면 바꾸기", overlay=True); time.sleep(1); tap("소리로도 듣기", overlay=True); time.sleep(4); shot("08e-voice")

# 인스타 장면
def scene(name):
    tap("장면 바꾸기", overlay=True); time.sleep(1); tap(name, overlay=True)
adb("emu", "sensor", "set", "acceleration", "0:9.81:0")
open_image("good.png"); scene("여백 샷"); expect("09-space-big", "세 걸음 물러나")
open_image("space.png"); expect("09b-space", "좋아요")
scene("뒷모습"); expect("09c-back-front", "뒤돌아")
scene("안 보는 척"); open_image("bust.png"); expect("09d-candid", "말을 걸면서")

# 안내가 카메라 버튼 터치를 막지 않는지: 안내 위와 미리보기 가운데를 눌러 봐요
top = int((h - w * 4 // 3) * .35)
adb("logcat", "-c")
for y in (top - 60, h // 2):
    adb("shell", "input", "tap", str(w // 3), str(y)); time.sleep(1)
touches = adb("logcat", "-d", "-v", "raw", "-s", "jaljjiknam-touch").count("touch ")
print("OK   터치 통과" if touches == 2 else f"FAIL 터치 통과 {touches}/2")
if touches != 2: failed.append("touch")

# 카메라를 벗어나면 화면 읽기를 멈추고, 돌아오면 이어요
adb("shell", "input", "keyevent", "KEYCODE_HOME"); expect("10-left", "화면 읽기 멈춤")
time.sleep(3)
check("멈춘 동안 안내 없음", "화면 읽기 멈춤" in last())
open_image("bust.png"); expect("10b-back", "말을 걸면서"); check("돌아와도 켜져 있음", serving())
dp = int(re.findall(r"\d+", adb("shell", "wm", "density"))[-1]) / 160
adb("shell", "input", "tap", str(int(w - 40 * dp)), str(int((h - w * 4 // 3) * .35 - 30 * dp)))  # 안내 옆의 ✕
time.sleep(3)
shot("07-closed")
check("닫기", not serving())
# 다시 켤 때는 동의를 또 묻지 않고, 카메라를 2분 동안 안 쓰면 저절로 꺼져요
adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity"); time.sleep(4)
tap("전신"); time.sleep(2)  # 시험용 화면을 띄울 때 앱이 닫혀서 첫 화면부터예요
tap("기본 카메라로 안내받기", scroll=True); time.sleep(3); tap("Start"); time.sleep(5)
adb("shell", "input", "keyevent", "KEYCODE_HOME"); time.sleep(5)
check("다시 켜기", serving())
time.sleep(125)
check("2분 뒤 저절로 꺼짐", not serving())
updated = adb("install", "-r", sys.argv[2], check=False)  # 같은 열쇠라 덮어쓰기가 돼야 해요
print("OK   덮어쓰기 설치" if "Success" in updated else "FAIL 덮어쓰기 설치")
if "Success" not in updated: failed.append("update")
crash = adb("logcat", "-d", "-b", "crash")
if PKG in crash: print(crash[-4000:]); failed.append("crash")
print(adb("logcat", "-d", "-s", "jaljjiknam:E", "AndroidRuntime:E")[-3000:])
sys.exit(1 if failed else 0)
