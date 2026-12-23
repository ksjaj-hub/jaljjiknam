package io.github.ksjajhub.jaljjiknam;

import static org.junit.Assert.*;
import org.junit.Test;

public class GuideTest {
    private static Guide.Person person(float x, float top, float eye, float shoulder, float hip, float foot, float light) {
        Guide.Person p = new Guide.Person();
        p.x = x; p.top = top; p.eye = eye; p.shoulder = shoulder; p.hip = hip; p.foot = foot; p.light = light;
        return p;
    }
    private static Guide.Phone phone(float roll, float pitch, float shake) {
        Guide.Phone p = new Guide.Phone();
        p.roll = roll; p.pitch = pitch; p.shake = shake;
        return p;
    }
    private static final Guide.Person FULL = person(.5f, .15f, .2f, .29f, .52f, .9f, 150);
    private static final Guide.Person BUST = person(.5f, .17f, .32f, .52f, 1, 1.6f, 150);

    private static void check(String scene, Guide.Person p, Guide.Phone phone, String want) {
        for (Guide.Rule rule : Guide.RULES) if (rule.id.equals(scene)) {
            Guide.Advice advice = Guide.advise(rule, p, phone, Preview.half(540, 720, rule.zoom, false));
            String got = advice == null ? null : advice.text;
            if (want == null) assertNull(scene + ": " + got, got);
            else assertTrue(scene + ": " + got, got != null && got.contains(want));
            return;
        }
        fail(scene);
    }

    @Test public void fullBody() {
        check("fullbody", FULL, phone(0, 0, 0), null);
        check("fullbody", FULL, null, null);
        check("fullbody", null, phone(0, 0, 0), "사람");
        check("fullbody", person(.5f, .15f, .2f, .29f, .52f, 1, 150), phone(0, 0, 0), "발끝");
        check("fullbody", person(.5f, .3f, .33f, .38f, .5f, .7f, 150), phone(0, 0, 0), "다가");
        check("fullbody", FULL, phone(0, 14, 0), "내리");
        check("fullbody", FULL, phone(0, -14, 0), "올리");
        check("fullbody", FULL, phone(5, 0, 0), "수평");
    }
    @Test public void bust() {
        check("halfbody", BUST, phone(0, 0, 0), null);
        check("cafe", person(.5f, .17f, .32f, .52f, 1, 1.6f, 40), phone(0, 0, 0), "창");
        check("night", BUST, phone(0, 0, 1), "팔꿈치");
    }
    @Test public void places() {
        check("landscape", person(.66f, .4f, .45f, .5f, .65f, .9f, 150), phone(0, 0, 0), null);
        check("landscape", person(.5f, .4f, .45f, .5f, .65f, .9f, 150), phone(0, 0, 0), "왼쪽");
        check("landscape", person(.47f, .4f, .45f, .5f, .65f, .9f, 150), phone(0, 0, 0), "오른쪽");
        check("nature", null, phone(0, 0, 0), "수평선");
        check("sunset", null, phone(0, -12.5f, 0), null);
        check("building", null, phone(0, -10, 0), "위로 꺾");
        check("street", null, phone(0, 0, 0), null);
    }
    private static Guide.Person at(float x) {
        Guide.Person p = person(x, .3f, .35f, .42f, .6f, .9f, 150);
        p.left = x - .06f; p.right = x + .06f;
        return p;
    }
    private static Guide.Person group(float... xs) {
        java.util.List<Guide.Person> all = new java.util.ArrayList<>();
        for (float x : xs) all.add(at(x));
        return Guide.together(all);
    }
    @Test public void groups() {
        check("group", group(.7f, .3f, .5f), phone(0, 0, 0), null);
        check("group", group(.5f), phone(0, 0, 0), "모두");
        check("group", group(.2f, .8f), phone(0, 0, 0), "붙");
        check("group", group(.1f, .4f, .7f), phone(0, 0, 0), "옆 사람");
    }
    private static Guide.Person look(Guide.Person p, float turn, float facing) { p.turn = turn; p.facing = facing; return p; }
    @Test public void insta() {
        Guide.Phone still = phone(0, 0, 0);
        check("space", person(.66f, .55f, .57f, .61f, .72f, .9f, 150), still, null);
        check("space", null, still, "못 찾았어요");
        check("space", FULL, still, "커요");
        check("space", person(.5f, .55f, .57f, .61f, .72f, .9f, 150), still, "세로선");
        check("space", person(.66f, .8f, .81f, .82f, .86f, .9f, 150), still, "너무 작아요");
        check("candid", look(person(.5f, .17f, .32f, .52f, 1, 1.6f, 150), .9f, .2f), still, null);
        check("candid", look(person(.5f, .17f, .32f, .52f, 1, 1.6f, 150), .05f, .2f), still, "먼 곳");
        check("back", look(person(.66f, .4f, .43f, .5f, .7f, .95f, 150), 0, -.6f), still, null);
        check("back", look(person(.66f, .4f, .43f, .5f, .7f, .95f, 150), 0, .35f), still, null); // 앞뒤가 애매하면 말하지 않음
        check("candid", look(person(.5f, .17f, .32f, .52f, 1, 1.6f, 150), .05f, -.6f), still, null);
        check("back", look(person(.66f, .4f, .43f, .5f, .7f, .95f, 150), 0, .8f), still, "뒤돌아");
        assertTrue(Guide.find("candid").ready.contains("여러 장"));
    }
    @Test public void food() {
        check("food", null, phone(40, 88, 0), null); // 눕히면 좌우 기울기는 뜻이 없음
        check("food", null, phone(0, 30, 0), "바로 위");
        check("food", null, phone(0, 75, 0), "조금 더");
    }
    @Test public void sideways() { // 가로로 들면 세로 시야가 3/4로 좁아져요
        assertEquals(Preview.WIDE * .75f, Preview.half(540, 720, 1, true), .001f);
        assertEquals(Preview.WIDE * .5625f, Preview.half(540, 960, 1, true), .001f);
        assertEquals(Preview.WIDE / 2, Preview.half(540, 960, 2, false), .001f);
    }
    @Test public void previewArea() {
        int[] edge = new int[1170];
        for (int y = 150; y < 870; y++) edge[y] = 120;
        for (int y = 400; y < 406; y++) edge[y] = 0; // 미리보기 안의 어두운 줄
        assertArrayEquals(new int[] {150, 870}, Preview.find(edge, 540));
        assertNull(Preview.find(new int[1170], 540)); // 온통 어두운 밤
        java.util.Arrays.fill(edge, 150, 500, 0); // 밤하늘이 검어 일부만 보일 때는 믿지 않음
        assertNull(Preview.find(edge, 540));
        java.util.Arrays.fill(edge, 90);
        assertArrayEquals(new int[] {0, 1170}, Preview.find(edge, 540));
    }
}
