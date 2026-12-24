package io.github.ksjajhub.jaljjiknam;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

/** 웹앱과 같은 카드 화면을 보여 주고, 장면을 고르면 권한을 확인한 뒤 기본 카메라를 열어요. */
public class MainActivity extends Activity {
    private static final int CAPTURE = 1, PICK = 2, NOTICE = 3;
    private static final String HOME = "file:///android_asset/";
    private WebView web;
    private ValueCallback<Uri[]> picked;
    private String scene = "fullbody", scenes = "[]";
    private boolean askedOverlay, askedNotice; // 설정에서 돌아오면 이어서 켜요

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) { scene = state.getString("scene", scene); scenes = state.getString("scenes", scenes); }

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true); // 폰 설정 체크를 기억해요
        web.addJavascriptInterface(new Bridge(), "JaljjikApp");
        web.setWebViewClient(new WebViewClient() {
            // 앱에 든 화면만 여기서 열고, 전문가 글 같은 바깥 주소는 브라우저로 보내요
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (request.getUrl().toString().startsWith(HOME)) return false;
                open(new Intent(Intent.ACTION_VIEW, request.getUrl()), "열 수 있는 앱이 없어요");
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (picked != null) picked.onReceiveValue(null);
                picked = callback;
                try {
                    startActivityForResult(params.createIntent(), PICK);
                } catch (ActivityNotFoundException e) {
                    picked = null;
                    return false;
                }
                return true;
            }
        });
        if (state == null) web.loadUrl(HOME + "index.html"); else web.restoreState(state);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(GuideView.NAVY);
        frame.addView(web);
        if (Build.VERSION.SDK_INT >= 30) {
            frame.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        setContentView(frame);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
    }

    /** 웹 화면의 "기본 카메라로 안내받기" 버튼이 불러요 */
    private final class Bridge {
        @JavascriptInterface
        public void start(String id, String all) {
            runOnUiThread(() -> { scene = id; scenes = all; begin(); });
        }
    }

    private void back() { if (web.canGoBack()) web.goBack(); else finish(); }

    @Override public void onBackPressed() { back(); } // 안드로이드 12까지

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("scene", scene);
        state.putString("scenes", scenes);
        web.saveState(state);
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    private void begin() {
        if (!Settings.canDrawOverlays(this)) {
            askedOverlay = true;
            Toast.makeText(this, "잘찍남을 켠 뒤 뒤로 가기로 돌아오세요", Toast.LENGTH_LONG).show();
            open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())), "설정을 열지 못했어요");
            return;
        }
        // 끄는 버튼이 든 알림이에요. 거절해도 안내는 쓸 수 있어요
        if (Build.VERSION.SDK_INT >= 33 && !askedNotice
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askedNotice = true;
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, NOTICE);
            return;
        }
        MediaProjectionManager manager = getSystemService(MediaProjectionManager.class);
        startActivityForResult(Build.VERSION.SDK_INT >= 34
            ? manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
            : manager.createScreenCaptureIntent(), CAPTURE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!askedOverlay) return;
        askedOverlay = false;
        if (Settings.canDrawOverlays(this)) begin();
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == NOTICE) begin();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK && picked != null) {
            picked.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
            picked = null;
        }
        if (request != CAPTURE) return;
        if (result != RESULT_OK || data == null) {
            Toast.makeText(this, "화면 공유를 허용해야 안내할 수 있어요", Toast.LENGTH_LONG).show();
            return;
        }
        startForegroundService(new Intent(this, GuideService.class)
            .putExtra("scene", scene).putExtra("scenes", scenes).putExtra("result", result).putExtra("data", data));
        open(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "카메라 앱을 직접 열어 주세요");
    }

    private void open(Intent intent, String failed) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, failed, Toast.LENGTH_LONG).show();
        }
    }
}
