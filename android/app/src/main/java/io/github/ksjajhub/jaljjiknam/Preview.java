package io.github.ksjajhub.jaljjiknam;

/** 화면 캡처에서 카메라 미리보기가 있는 세로 범위를 찾아요. 카메라 앱은 미리보기 위아래가 검은색이에요. */
final class Preview {
    static final float WIDE = 0.667f; // 1배 카메라의 긴 쪽 시야각 절반의 탄젠트. 26mm 렌즈 기준 근삿값

    private Preview() {}

    /** edge[y]: 화면 양쪽 가장자리의 밝기 0~255. 못 찾으면 null, 찾으면 {위, 아래} */
    static int[] find(int[] edge, int width) {
        int bestTop = 0, best = 0, top = 0, dark = 0;
        for (int y = 0; y <= edge.length; y++) {
            boolean black = y == edge.length || edge[y] < 10;
            dark = black ? dark + 1 : 0;
            // 미리보기 안의 어두운 줄 몇 개는 건너뛰어요
            if (y == edge.length || dark > width / 40) {
                int length = y - dark + 1 - top;
                if (y == edge.length && !black) length = y - top;
                if (length > best) { best = length; bestTop = top; }
                top = y + 1;
            }
        }
        while (best > 0 && edge[bestTop] < 10) { bestTop++; best--; }
        // 1:1부터 전체 화면까지만 미리보기로 봐요
        return best < width * 0.95f ? null : new int[] {bestTop, bestTop + best};
    }

    static int[] guess(int width, int height) {
        int tall = Math.min(height, width * 4 / 3);
        int top = Math.round((height - tall) * 0.3f);
        return new int[] {top, top + tall};
    }

    static float half(int width, int tall, int zoom) {
        return WIDE * Math.min(1, tall * 0.75f / width) / zoom;
    }
}
