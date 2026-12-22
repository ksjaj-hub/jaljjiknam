package io.github.ksjajhub.jaljjiknam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

/**
 * 카메라 위에 겹치는 투명한 그림이에요. 터치는 모두 카메라로 넘어가요.
 * 폰을 가로로 들면 글자와 선도 함께 돌아가요.
 */
final class GuideView extends View {
    static final int NAVY = Color.rgb(22, 36, 63);
    static final int YELLOW = Color.rgb(255, 210, 31);

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF(), box2 = new RectF();
    private final float dp;

    private Guide.Line[] lines = {};
    private String message = "";
    private Guide.Move move = Guide.Move.NONE;
    private boolean ready, right;
    private int top, bottom, side, closeSpace;

    GuideView(Context context) {
        super(context);
        dp = context.getResources().getDisplayMetrics().density;
        text.setTypeface(Typeface.DEFAULT_BOLD);
    }

    int bannerHeight() { return Math.round(60 * dp); }

    void setLines(Guide.Line[] lines, int closeSpace) { this.lines = lines; this.closeSpace = closeSpace; }

    /** side: 0 세로, 1 폰의 오른쪽이 위, -1 폰의 왼쪽이 위. top, bottom: 화면에서 미리보기의 위아래 */
    void place(int top, int bottom, int side) {
        if (this.top == top && this.bottom == bottom && this.side == side) return;
        this.top = top; this.bottom = bottom; this.side = side;
        invalidate();
    }

    /** right: 가로일 때 안내를 오른쪽에 둘지. 사람이 없는 쪽에 놓으려고 써요 */
    void say(String message, Guide.Move move, boolean ready, boolean right) {
        this.message = message; this.move = move; this.ready = ready; this.right = right;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.save();
        float width = side == 0 ? getWidth() : bottom - top, height = side == 0 ? bottom - top : getWidth();
        if (side == 0) canvas.translate(0, top);
        else if (side > 0) { canvas.translate(getWidth(), top); canvas.rotate(90); }
        else { canvas.translate(0, bottom); canvas.rotate(-90); }
        for (Guide.Line line : lines) drawLine(canvas, line, width, height);

        float margin = 16 * dp;
        if (side == 0) {
            // 미리보기 바로 위. 자리가 모자라면 화면 맨 위
            float y = Math.max(-top, -bannerHeight());
            box.set(margin, y, width - margin - closeSpace, y + bannerHeight());
        } else {
            float w = width * 0.47f, x = right ? width - margin - w : margin;
            box.set(x, margin, x + w, margin + 48 * dp);
        }
        drawBanner(canvas);
        canvas.restore();
    }

    /** 가장자리에만 짧게 그려 사람을 가리지 않아요 */
    private void drawLine(Canvas canvas, Guide.Line line, float width, float height) {
        float gap = 12 * dp;
        for (int pass = 0; pass < 2; pass++) { // 밝은 배경에서도 보이게 어두운 테두리를 먼저
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth((pass == 0 ? 5 : 2.5f) * dp);
            paint.setColor(pass == 0 ? NAVY : YELLOW);
            if (line.vertical) {
                float x = line.at * width;
                canvas.drawLine(x, height * 0.86f, x, height - gap, paint);
                if (side == 0) canvas.drawLine(x, gap, x, height * 0.14f, paint);
            } else {
                float y = line.at * height;
                canvas.drawLine(gap, y, width * 0.2f, y, paint);
                canvas.drawLine(width * 0.8f, y, width - gap, y, paint);
            }
        }
        if (line.text.isEmpty() || line.vertical) return;
        text.setTextSize(12 * dp);
        float w = text.measureText(line.text) + 12 * dp, y = line.at * height;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(YELLOW);
        canvas.drawRect(gap, y - 22 * dp, gap + w, y - 2 * dp, paint);
        text.setColor(NAVY);
        text.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(line.text, gap + 6 * dp, y - 8 * dp, text);
    }

    private void drawBanner(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ready ? YELLOW : NAVY);
        canvas.drawRect(box, paint);
        int ink = ready ? NAVY : Color.WHITE;
        float icon = move == Guide.Move.NONE ? 0 : 44 * dp;
        if (icon > 0) drawMove(canvas, box.left + 26 * dp, box.centerY(), 13 * dp);

        float room = box.width() - icon - 20 * dp;
        text.setColor(ink);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(20 * dp);
        float x = box.left + icon + (box.width() - icon) / 2;
        // 한 줄에 안 들어가면 문장 사이에서 두 줄로 나눠요
        int cut = message.indexOf(". ");
        if (cut < 0) { // 문장이 하나면 가운데에 가장 가까운 띄어쓰기에서
            for (int i = message.indexOf(' '); i > 0; i = message.indexOf(' ', i + 1)) {
                if (cut < 0 || Math.abs(i - message.length() / 2) < Math.abs(cut - message.length() / 2)) cut = i;
            }
            if (cut > 0) cut--;
        }
        if (text.measureText(message) > room && cut > 0) {
            String first = message.substring(0, cut + 1), second = message.substring(cut + 2);
            fit(room, first, second, 17);
            canvas.drawText(first, x, box.centerY() - 4 * dp, text);
            canvas.drawText(second, x, box.centerY() + 17 * dp, text);
        } else {
            fit(room, message, "", 20);
            canvas.drawText(message, x, box.centerY() - (text.ascent() + text.descent()) / 2, text);
        }
    }

    private void fit(float room, String a, String b, int size) {
        for (float s = size; s >= 11; s--) {
            text.setTextSize(s * dp);
            if (Math.max(text.measureText(a), text.measureText(b)) <= room) return;
        }
    }

    /** 움직일 방향. 폰을 옮길 때는 화살표, 기울일 때는 휜 화살표, 걸을 때는 벌어지거나 모이는 화살표 */
    private void drawMove(Canvas canvas, float x, float y, float r) {
        paint.setColor(YELLOW);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.5f * dp);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        switch (move) {
            case UP: arrow(canvas, x, y + r, x, y - r, r); break;
            case DOWN: arrow(canvas, x, y - r, x, y + r, r); break;
            case LEFT: arrow(canvas, x + r, y, x - r, y, r); break;
            case RIGHT: arrow(canvas, x - r, y, x + r, y, r); break;
            case CLOSER: // 두 화살표가 가운데로
                arrow(canvas, x, y - r * 1.4f, x, y - r * 0.25f, r * 0.7f);
                arrow(canvas, x, y + r * 1.4f, x, y + r * 0.25f, r * 0.7f);
                break;
            case BACK: // 두 화살표가 바깥으로
                arrow(canvas, x, y - r * 0.25f, x, y - r * 1.4f, r * 0.7f);
                arrow(canvas, x, y + r * 0.25f, x, y + r * 1.4f, r * 0.7f);
                break;
            case TILT_UP: case TILT_DOWN:
                float d = move == Guide.Move.TILT_UP ? -1 : 1;
                box2.set(x - r * 1.6f, y - r, x + r * 0.6f, y + r);
                canvas.drawArc(box2, -70, 140, false, paint);
                float ey = y + d * r * 0.94f, ex = x - r * 0.12f;
                path.rewind();
                path.moveTo(ex + r * 0.7f, ey + d * r * 0.28f);
                path.lineTo(ex, ey);
                path.lineTo(ex + r * 0.4f, ey - d * r * 0.64f);
                canvas.drawPath(path, paint);
                break;
            case LEVEL:
                canvas.drawLine(x - r, y, x + r, y, paint);
                canvas.drawLine(x - r, y + r * 0.6f, x + r, y - r * 0.6f, paint);
                break;
            default:
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private void arrow(Canvas canvas, float x1, float y1, float x2, float y2, float head) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1), dx = (x2 - x1) / length, dy = (y2 - y1) / length, h = head * 0.65f;
        path.rewind();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.moveTo(x2 - dx * h - dy * h, y2 - dy * h + dx * h);
        path.lineTo(x2, y2);
        path.lineTo(x2 - dx * h + dy * h, y2 - dy * h - dx * h);
        canvas.drawPath(path, paint);
    }
}
