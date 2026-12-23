package io.github.ksjajhub.jaljjiknam;

import android.app.Activity;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;

/** 가상 기기 시험용: 카메라 앱 화면처럼 만든 그림을 전체 화면으로 보여 줘요. 배포판에는 없어요. */
public class TestScreen extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        ImageView view = new ImageView(this);
        view.setScaleType(ImageView.ScaleType.FIT_XY);
        view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        view.setImageBitmap(BitmapFactory.decodeFile(getExternalFilesDir(null) + "/" + getIntent().getStringExtra("image")));
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) android.util.Log.i("jaljjiknam-touch", "touch " + (int) event.getY());
            return true;
        });
        setContentView(view);
    }
}
