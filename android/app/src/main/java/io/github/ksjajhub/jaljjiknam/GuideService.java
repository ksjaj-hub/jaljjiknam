package io.github.ksjajhub.jaljjiknam;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.PixelFormat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 화면에 보이는 카메라 미리보기를 읽고, 그 위쪽에 고칠 점을 한 문장씩 띄워요. 화면은 저장하지 않아요. */
public class GuideService extends Service implements SensorEventListener {
    private static final String TAG = "jaljjiknam";
    private static final String STOP = "stop";
    private static final int CAPTURE_WIDTH = 540;

    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread thread;
    private Handler worker;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private WindowManager windows;
    private GuideView guide;
    private TextView close;
    private WindowManager.LayoutParams closeAt;
    private int screenWidth, screenHeight;

    // worker 스레드에서만 써요
    private PoseLandmarker detector;
    private Bitmap frame;
    private int[] area;
    private Guide.Person person;
    private int missed, lastTurn;

    private volatile Guide.Rule rule;
    private volatile Guide.Phone phone;
    private volatile boolean running;
    private int side;

    // main 스레드에서만 써요
    private String shown = "", waiting = "";
    private long waitingSince, holdUntil;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (running) release(); // 장면을 바꿔 다시 시작
        rule = Guide.find(intent.getStringExtra("scene"));

        NotificationManager notices = getSystemService(NotificationManager.class);
        notices.createNotificationChannel(new NotificationChannel("guide", "촬영 안내", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 0,
            new Intent(this, GuideService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        Notification notice = new Notification.Builder(this, "guide")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("촬영 안내가 켜져 있어요")
            .addAction(new Notification.Action.Builder(null, "끄기", stop).build())
            .build();
        startForeground(1, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);

        Intent data = Build.VERSION.SDK_INT >= 33
            ? intent.getParcelableExtra("data", Intent.class) : intent.getParcelableExtra("data");
        projection = getSystemService(MediaProjectionManager.class)
            .getMediaProjection(intent.getIntExtra("result", Activity.RESULT_CANCELED), data);
        MediaProjection mine = projection;
        projection.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { if (projection == mine) stopSelf(); } // 화면을 잠그면 여기로 와요
        }, main);

        windows = getSystemService(WindowManager.class);
        DisplayMetrics real = new DisplayMetrics();
        getSystemService(DisplayManager.class).getDisplay(0).getRealMetrics(real);
        screenWidth = Math.min(real.widthPixels, real.heightPixels);
        screenHeight = Math.max(real.widthPixels, real.heightPixels);
        int width = CAPTURE_WIDTH, height = Math.round((float) CAPTURE_WIDTH * screenHeight / screenWidth);
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);
        display = projection.createVirtualDisplay("guide", width, height, real.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, null);

        area = savedArea(height);
        addGuide(readLines(intent.getStringExtra("guides")));
        holdUntil = SystemClock.uptimeMillis() + 3000;
        paint("카메라를 " + rule.zoom + "배, 3:4 비율로 맞추세요", Guide.Move.NONE, false, false);

        SensorManager sensors = getSystemService(SensorManager.class);
        Sensor accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (accelerometer != null) sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);

        running = true;
        thread = new HandlerThread("guide");
        thread.start();
        worker = new Handler(thread.getLooper());
        worker.post(this::tick);
        return START_NOT_STICKY;
    }

    /** 웹 화면의 맞출 선을 그대로 받아요. 풍경과 함께 찍을 때는 세로 3분할선을 더해요 */
    private Guide.Line[] readLines(String json) {
        List<Guide.Line> lines = new ArrayList<>();
        try {
            JSONArray guides = new JSONArray(json == null ? "[]" : json);
            for (int i = 0; i < guides.length(); i++) {
                JSONObject line = guides.getJSONObject(i);
                lines.add(new Guide.Line((float) line.getDouble("y") / 100, line.getString("text"), false));
            }
        } catch (JSONException e) {
            Log.e(TAG, "맞출 선을 읽지 못함", e);
        }
        if (rule.kind == Guide.Kind.TRAVEL) {
            lines.add(new Guide.Line(1 / 3f, "", true));
            lines.add(new Guide.Line(2 / 3f, "", true));
        }
        return lines.toArray(new Guide.Line[0]);
    }

    /** 전에 찾은 미리보기 자리. 어두운 곳에서 시작해도 바로 쓸 수 있어요 */
    private int[] savedArea(int height) {
        SharedPreferences saved = getSharedPreferences("preview", MODE_PRIVATE);
        int bottom = saved.getInt("bottom", 0);
        return bottom > 0 && saved.getInt("height", 0) == height ? new int[] {saved.getInt("top", 0), bottom} : null;
    }

    private void saveArea() {
        getSharedPreferences("preview", MODE_PRIVATE).edit()
            .putInt("top", area[0]).putInt("bottom", area[1]).putInt("height", frame.getHeight()).apply();
    }

    private void addGuide(Guide.Line[] lines) {
        float density = getResources().getDisplayMetrics().density;
        int closeSize = Math.round(48 * density), inset = Math.round(16 * density);
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        guide = new GuideView(this);
        guide.setLines(lines, closeSize);
        WindowManager.LayoutParams guideAt = window(screenWidth, screenHeight, flags | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        guideAt.alpha = 0.8f; // 이보다 진하면 안드로이드가 아래 카메라 버튼 터치를 막아요

        close = new TextView(this);
        close.setText("✕");
        close.setContentDescription("안내 끄기");
        close.setTextSize(20);
        close.setTextColor(Color.WHITE);
        close.setBackgroundColor(GuideView.NAVY);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> stopSelf());
        closeAt = window(closeSize, guide.bannerHeight(), flags);
        closeAt.x = screenWidth - inset - closeSize;

        int[] start = area != null ? area : Preview.guess(CAPTURE_WIDTH, reader.getHeight());
        int top = start[0] * screenWidth / CAPTURE_WIDTH;
        guide.place(top, start[1] * screenWidth / CAPTURE_WIDTH, 0);
        closeAt.y = Math.max(0, top - guide.bannerHeight());
        windows.addView(guide, guideAt);
        windows.addView(close, closeAt);
    }

    private static WindowManager.LayoutParams window(int width, int height, int flags) {
        WindowManager.LayoutParams at = new WindowManager.LayoutParams(width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT);
        at.gravity = Gravity.TOP | Gravity.LEFT;
        at.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30 // 카메라 구멍 옆까지 쓸 수 있게
            ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (Build.VERSION.SDK_INT >= 30) at.setFitInsetsTypes(0);
        return at;
    }

    private void tick() {
        if (!running) return;
        long started = SystemClock.uptimeMillis();
        try {
            if (rule.needsPerson() && detector == null) {
                detector = PoseLandmarker.createFromOptions(this, PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("pose_landmarker_lite.task").build())
                    .setRunningMode(RunningMode.VIDEO).build());
            }
            if (readScreen()) {
                int[] found = findPreview();
                if (found != null && !java.util.Arrays.equals(found, area)) { area = found; saveArea(); }
                if (area == null) area = Preview.guess(frame.getWidth(), frame.getHeight());
                Guide.Phone now = phone;
                int turn = now == null ? 0 : now.side;
                if (detector != null) detect(started, turn);
                Guide.Advice advice = Guide.advise(rule, person, now,
                    Preview.half(frame.getWidth(), area[1] - area[0], rule.zoom, turn != 0));
                int top = area[0] * screenWidth / frame.getWidth(), bottom = area[1] * screenWidth / frame.getWidth();
                boolean right = person != null && person.x < 0.5f;
                main.post(() -> show(advice, top, bottom, turn, right));
            }
        } catch (RuntimeException e) {
            Log.e(TAG, "분석 실패", e);
            main.post(() -> { if (running) paint("안내를 만들지 못했어요. 껐다가 다시 켜세요", Guide.Move.NONE, false, false); });
            return;
        }
        worker.postDelayed(this::tick, Math.max(30, 150 - (SystemClock.uptimeMillis() - started)));
    }

    /** 화면이 그대로면 새 이미지가 안 오니 마지막 화면을 다시 써요. */
    private boolean readScreen() {
        try (Image image = reader.acquireLatestImage()) {
            if (image != null) {
                Image.Plane plane = image.getPlanes()[0];
                int stride = plane.getRowStride() / plane.getPixelStride();
                Bitmap wide = Bitmap.createBitmap(stride, image.getHeight(), Bitmap.Config.ARGB_8888);
                wide.copyPixelsFromBuffer(plane.getBuffer());
                frame = Bitmap.createBitmap(wide, 0, 0, image.getWidth(), image.getHeight());
            }
        }
        return frame != null;
    }

    private int[] findPreview() {
        int width = frame.getWidth(), height = frame.getHeight();
        int[] left = new int[height], right = new int[height], edge = new int[height];
        frame.getPixels(left, 0, 1, 4, 0, 1, height);
        frame.getPixels(right, 0, 1, width - 5, 0, 1, height);
        for (int y = 0; y < height; y++) edge[y] = Math.max(bright(left[y]), bright(right[y]));
        return Preview.find(edge, width);
    }

    private static int bright(int color) {
        return (Color.red(color) * 30 + Color.green(color) * 59 + Color.blue(color) * 11) / 100;
    }

    private void detect(long now, int turn) {
        if (turn != lastTurn) { lastTurn = turn; person = null; } // 방향을 바꾸면 위치를 처음부터
        // 가로로 들면 카메라 화면은 그대로이고 피사체가 옆으로 누워 보여서 바로 세워요
        Matrix upright = new Matrix();
        upright.postRotate(-90 * turn);
        Bitmap view = Bitmap.createBitmap(frame, 0, area[0], frame.getWidth(), area[1] - area[0], upright, true);
        // createBitmap은 크기가 같으면 원본을 돌려줘요. 원본은 다음에도 쓰므로 복사해서 넘겨요
        if (view == frame) view = frame.copy(Bitmap.Config.ARGB_8888, false);
        List<List<NormalizedLandmark>> people =
            detector.detectForVideo(new BitmapImageBuilder(view).build(), now).landmarks();
        if (people.isEmpty()) {
            if (++missed > 4) person = null;
            return;
        }
        missed = 0;
        List<NormalizedLandmark> at = people.get(0);
        Guide.Person next = new Guide.Person();
        next.x = (at.get(11).x() + at.get(12).x()) / 2;
        next.eye = middle(at, 2, 5);
        next.shoulder = middle(at, 11, 12);
        next.top = next.eye - (next.shoulder - next.eye) * 0.75f; // 정수리는 눈과 어깨 거리로 짐작
        next.hip = middle(at, 23, 24);
        next.foot = Math.max(Math.max(at.get(29).y(), at.get(30).y()), Math.max(at.get(31).y(), at.get(32).y()));
        next.light = faceLight(view, at);
        if (person != null) {
            next.x = (next.x + person.x) / 2;
            next.top = (next.top + person.top) / 2;
            next.eye = (next.eye + person.eye) / 2;
            next.shoulder = (next.shoulder + person.shoulder) / 2;
            next.hip = (next.hip + person.hip) / 2;
            next.foot = (next.foot + person.foot) / 2;
            next.light = (next.light + person.light) / 2;
        }
        person = next;
    }

    private static float middle(List<NormalizedLandmark> at, int a, int b) { return (at.get(a).y() + at.get(b).y()) / 2; }

    private static float faceLight(Bitmap view, List<NormalizedLandmark> at) {
        int r = Math.max(4, Math.round(Math.abs(at.get(2).x() - at.get(5).x()) * view.getWidth()));
        int x = Math.round(at.get(0).x() * view.getWidth()), y = Math.round(at.get(0).y() * view.getHeight());
        long sum = 0;
        int count = 0;
        for (int py = Math.max(0, y - r); py < Math.min(view.getHeight(), y + r); py += 2) {
            for (int px = Math.max(0, x - r); px < Math.min(view.getWidth(), x + r); px += 2) {
                sum += bright(view.getPixel(px, py));
                count++;
            }
        }
        return count == 0 ? 255 : (float) sum / count;
    }

    private void show(Guide.Advice advice, int top, int bottom, int turn, boolean right) {
        if (!running) return;
        // 카메라 앱은 세로로 고정돼 있어요. 화면째 돌아가는 앱에서는 자리가 안 맞으니 숨겨요
        boolean turned = getSystemService(DisplayManager.class).getDisplay(0).getRotation() != Surface.ROTATION_0;
        guide.setVisibility(turned ? View.GONE : View.VISIBLE);
        if (turned) return;
        guide.place(top, bottom, turn);
        int y = Math.max(0, top - guide.bannerHeight());
        if (Math.abs(y - closeAt.y) > 8) {
            closeAt.y = y;
            windows.updateViewLayout(close, closeAt);
        }
        String text = advice == null ? "좋아요. 지금 찍으세요" : advice.text;
        long now = SystemClock.uptimeMillis();
        if (now < holdUntil || text.equals(shown)) { waiting = ""; return; }
        // 문장이 깜빡이지 않게 0.5초 이어질 때만 바꿔요
        if (!text.equals(waiting)) { waiting = text; waitingSince = now; }
        if (now - waitingSince < 500) return;
        paint(text, advice == null ? Guide.Move.NONE : advice.move, advice == null, right);
        if (advice == null) getSystemService(Vibrator.class).vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    private void paint(String text, Guide.Move move, boolean ready, boolean right) {
        shown = text;
        Log.i(TAG, text);
        guide.say(text, move, ready, right);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float x = event.values[0], y = event.values[1], z = event.values[2];
        double size = Math.sqrt(x * x + y * y + z * z);
        if (size < 1) return;
        Guide.Phone next = new Guide.Phone();
        // 어중간한 각도에서 방향이 오락가락하지 않게 확실히 넘어갔을 때만 바꿔요
        if (Math.abs(x) > 1.3 * Math.abs(y) && Math.abs(x) > 4) side = x > 0 ? 1 : -1;
        else if (Math.abs(y) > 1.3 * Math.abs(x) && Math.abs(y) > 4) side = 0;
        next.side = side;
        next.roll = (float) Math.toDegrees(side == 0 ? Math.atan2(x, Math.abs(y)) : Math.atan2(-y * side, Math.abs(x)));
        next.pitch = (float) Math.toDegrees(Math.atan2(z, Math.hypot(x, y)));
        next.shake = (float) Math.abs(size - SensorManager.GRAVITY_EARTH);
        Guide.Phone last = phone;
        if (last != null && last.side == side) {
            next.roll = last.roll + (next.roll - last.roll) * 0.15f;
            next.pitch = last.pitch + (next.pitch - last.pitch) * 0.15f;
            next.shake = last.shake + (next.shake - last.shake) * 0.08f;
        }
        phone = next;
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void release() {
        running = false;
        getSystemService(SensorManager.class).unregisterListener(this);
        main.removeCallbacksAndMessages(null);
        if (guide != null) { windows.removeView(guide); windows.removeView(close); guide = null; close = null; }
        MediaProjection old = projection;
        projection = null;
        if (display != null) display.release();
        if (old != null) old.stop();
        ImageReader oldReader = reader;
        if (thread != null) {
            // 분석 중인 화면이 끝난 뒤에 정리해요
            worker.post(() -> {
                if (detector != null) detector.close();
                detector = null;
                if (oldReader != null) oldReader.close();
            });
            thread.quitSafely();
            try { thread.join(1500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        thread = null;
        display = null;
        reader = null;
        frame = null;
        area = null;
        person = null;
        phone = null;
        missed = 0;
    }

    @Override
    public void onDestroy() {
        release();
        super.onDestroy();
    }
}
