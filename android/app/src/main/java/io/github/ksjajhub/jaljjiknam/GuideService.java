package io.github.ksjajhub.jaljjiknam;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
import android.view.WindowManager;
import android.widget.TextView;

import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker;

import java.nio.ByteBuffer;
import java.util.List;

/** 화면에 보이는 카메라 미리보기를 읽고, 그 위쪽에 고칠 점을 한 문장씩 띄워요. 화면은 저장하지 않아요. */
public class GuideService extends Service implements SensorEventListener {
    private static final String TAG = "jaljjiknam";
    private static final String STOP = "stop";
    private static final int CAPTURE_WIDTH = 540;
    private static final int NAVY = Color.rgb(22, 36, 63);
    private static final int YELLOW = Color.rgb(255, 210, 31);

    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread thread;
    private Handler worker;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private WindowManager windows;
    private TextView banner, close;
    private WindowManager.LayoutParams bannerAt, closeAt;
    private int screenWidth, screenHeight;

    // worker 스레드에서만 써요
    private PoseLandmarker detector;
    private Bitmap frame;
    private int[] area;
    private Guide.Person person;
    private int missed;

    private volatile Guide.Rule rule;
    private volatile Guide.Phone phone;
    private volatile boolean running;
    private int sign = 1;

    // main 스레드에서만 써요
    private String shown = "", waiting = "";
    private long waitingSince, holdUntil;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (running) release(); // 장면을 바꿔 다시 시작
        rule = Guide.RULES[intent.getIntExtra("scene", 0)];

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

        addBanner();
        holdUntil = SystemClock.uptimeMillis() + 3000;
        paint("카메라를 " + rule.zoom + "배, 3:4 비율로 맞추세요", false);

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

    private void addBanner() {
        float density = getResources().getDisplayMetrics().density;
        int closeSize = Math.round(48 * density), inset = Math.round(16 * density);
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        banner = new TextView(this);
        banner.setTextSize(20);
        banner.setTypeface(Typeface.DEFAULT_BOLD);
        banner.setGravity(Gravity.CENTER);
        banner.setAutoSizeTextTypeUniformWithConfiguration(13, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        bannerAt = new WindowManager.LayoutParams(screenWidth - inset * 2 - closeSize, Math.round(60 * density),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT);
        bannerAt.alpha = 0.8f; // 이보다 진하면 안드로이드가 아래 카메라 버튼 터치를 막아요
        bannerAt.gravity = Gravity.TOP | Gravity.LEFT;
        bannerAt.x = inset;

        close = new TextView(this);
        close.setText("✕");
        close.setContentDescription("안내 끄기");
        close.setTextSize(20);
        close.setTextColor(Color.WHITE);
        close.setBackgroundColor(NAVY);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> stopSelf());
        closeAt = new WindowManager.LayoutParams(closeSize, bannerAt.height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT);
        closeAt.gravity = Gravity.TOP | Gravity.LEFT;
        closeAt.x = screenWidth - inset - closeSize;

        if (Build.VERSION.SDK_INT >= 28) { // 카메라 구멍 옆까지 쓸 수 있게
            bannerAt.layoutInDisplayCutoutMode = closeAt.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        bannerAt.y = closeAt.y = bannerTop(Preview.guess(screenWidth, screenHeight)[0]);
        windows.addView(banner, bannerAt);
        windows.addView(close, closeAt);
    }

    /** 미리보기 바로 위에 붙여요. 자리가 모자라면 화면 맨 위에 둬요. */
    private int bannerTop(int previewTop) { return Math.max(0, previewTop - bannerAt.height); }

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
                if (found != null) area = found;
                if (area == null) area = Preview.guess(frame.getWidth(), frame.getHeight());
                if (detector != null) detect(started);
                String advice = Guide.advise(rule, person, phone,
                    Preview.half(frame.getWidth(), area[1] - area[0], rule.zoom));
                int top = area[0] * screenWidth / frame.getWidth();
                main.post(() -> show(advice, top));
            }
        } catch (RuntimeException e) {
            Log.e(TAG, "분석 실패", e);
            main.post(() -> { if (running) paint("안내를 만들지 못했어요. 껐다가 다시 켜세요", false); });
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
                ByteBuffer pixels = plane.getBuffer();
                wide.copyPixelsFromBuffer(pixels);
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

    private void detect(long now) {
        Bitmap view = Bitmap.createBitmap(frame, 0, area[0], frame.getWidth(), area[1] - area[0]);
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

    private void show(String advice, int previewTop) {
        if (!running) return;
        int y = bannerTop(previewTop);
        if (Math.abs(y - bannerAt.y) > 8) {
            bannerAt.y = closeAt.y = y;
            windows.updateViewLayout(banner, bannerAt);
            windows.updateViewLayout(close, closeAt);
        }
        String text = advice == null ? "좋아요. 지금 찍으세요" : advice;
        long now = SystemClock.uptimeMillis();
        if (now < holdUntil || text.equals(shown)) { waiting = ""; return; }
        // 문장이 깜빡이지 않게 0.5초 이어질 때만 바꿔요
        if (!text.equals(waiting)) { waiting = text; waitingSince = now; }
        if (now - waitingSince < 500) return;
        paint(text, advice == null);
        if (advice == null) getSystemService(Vibrator.class).vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    private void paint(String text, boolean ready) {
        shown = text;
        Log.i(TAG, text);
        GradientDrawable back = new GradientDrawable();
        back.setColor(ready ? YELLOW : NAVY);
        banner.setBackground(back);
        banner.setTextColor(ready ? NAVY : Color.WHITE);
        banner.setText(text);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float x = event.values[0], y = event.values[1], z = event.values[2];
        double size = Math.sqrt(x * x + y * y + z * z);
        if (size < 1) return;
        Guide.Phone next = new Guide.Phone();
        next.upright = Math.abs(y) > Math.abs(x);
        if (next.upright) sign = y < 0 ? -1 : 1;
        next.roll = (float) Math.toDegrees(Math.atan(next.upright ? x / y : -y / x));
        next.pitch = (float) Math.toDegrees(Math.atan2(z * sign, Math.hypot(x, y)));
        next.shake = (float) Math.abs(size - SensorManager.GRAVITY_EARTH);
        Guide.Phone last = phone;
        if (last != null) {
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
        if (banner != null) { windows.removeView(banner); windows.removeView(close); banner = close = null; }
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
