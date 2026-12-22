package io.github.ksjajhub.jaljjiknam;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** 찍을 장면을 고르면 권한을 확인하고 기본 카메라를 열어요. */
public class MainActivity extends Activity {
    private static final int CAPTURE = 1;
    private static final int NAVY = Color.rgb(22, 36, 63);
    private int scene;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) scene = state.getInt("scene");
        int pad = dp(16);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(pad, pad, pad, pad);
        list.addView(text("지금 뭐 찍어요?", 28, true));
        list.addView(text("장면을 고르면 기본 카메라가 열리고, 화면 위쪽에 고칠 점이 한 문장씩 나와요.", 16, false));
        list.addView(text("안내하려고 화면을 읽지만, 이 앱에는 인터넷 권한이 없어 폰 밖으로 보낼 수 없어요.", 16, false));
        for (int i = 0; i < Guide.RULES.length; i++) {
            int index = i;
            Button button = new Button(this);
            button.setText(Guide.RULES[i].name);
            button.setTextSize(18);
            button.setMinHeight(dp(56));
            button.setOnClickListener(v -> { scene = index; begin(); });
            list.addView(button);
        }
        Button stop = new Button(this);
        stop.setText("안내 끄기");
        stop.setOnClickListener(v -> stopService(new Intent(this, GuideService.class)));
        list.addView(stop);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.WHITE);
        scroll.addView(list);
        if (Build.VERSION.SDK_INT >= 30) {
            scroll.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }
        setContentView(scroll);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("scene", scene);
    }

    private void begin() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "잘찍남을 켜고 돌아와 다시 골라 주세요", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        MediaProjectionManager manager = getSystemService(MediaProjectionManager.class);
        startActivityForResult(Build.VERSION.SDK_INT >= 34
            ? manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
            : manager.createScreenCaptureIntent(), CAPTURE);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != CAPTURE) return;
        if (result != RESULT_OK || data == null) {
            Toast.makeText(this, "화면 공유를 허용해야 안내할 수 있어요", Toast.LENGTH_LONG).show();
            return;
        }
        startForegroundService(new Intent(this, GuideService.class)
            .putExtra("scene", scene).putExtra("result", result).putExtra("data", data));
        try {
            startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "카메라 앱을 직접 열어 주세요", Toast.LENGTH_LONG).show();
        }
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(NAVY);
        view.setPadding(0, 0, 0, dp(12));
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
