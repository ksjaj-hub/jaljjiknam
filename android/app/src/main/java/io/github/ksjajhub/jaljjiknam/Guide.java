package io.github.ksjajhub.jaljjiknam;

/** 웹앱의 guide.js와 같은 판단 규칙이에요. 한쪽을 고치면 다른 쪽도 고쳐 주세요. */
final class Guide {
    enum Kind { FULL, BUST, TRAVEL, HORIZON, PLACE }

    /** 화면 속 위치. 0 = 맨 위, 1 = 맨 아래. light는 얼굴 밝기 0~255 */
    static final class Person {
        float x, top, eye, shoulder, hip, foot, light;
    }

    /** roll: 좌우 기울기(도), pitch: 아래를 볼수록 +(도), shake: 흔들림 */
    static final class Phone {
        float roll, pitch, shake;
        boolean upright = true;
    }

    static final class Rule {
        final String name;
        final Kind kind;
        final int zoom;
        boolean steady, upright;
        String dark;
        float[] lines = {};

        Rule(String name, Kind kind, int zoom) { this.name = name; this.kind = kind; this.zoom = zoom; }
        Rule dark(String text) { dark = text; return this; }
        Rule steady() { steady = true; return this; }
        Rule upright() { upright = true; return this; }
        Rule lines(float... at) { lines = at; return this; }
        boolean needsPerson() { return kind == Kind.FULL || kind == Kind.BUST || kind == Kind.TRAVEL; }
    }

    static final Rule[] RULES = {
        new Rule("전신", Kind.FULL, 2),
        new Rule("상반신", Kind.BUST, 2),
        new Rule("카페", Kind.BUST, 2).dark("얼굴이 어두워요. 창 쪽을 보게 하세요"),
        new Rule("풍경과 함께", Kind.TRAVEL, 1),
        new Rule("야경", Kind.BUST, 1).steady().dark("얼굴이 어두워요. 불빛 쪽을 보게 하세요"),
        new Rule("역광", Kind.BUST, 2).dark("얼굴이 어두워요. 몸을 조금 돌리게 하세요"),
        new Rule("산과 바다", Kind.HORIZON, 1).lines(1 / 3f, 2 / 3f),
        new Rule("노을", Kind.HORIZON, 1).lines(2 / 3f),
        new Rule("골목", Kind.PLACE, 1),
        new Rule("건물", Kind.PLACE, 1).upright(),
        new Rule("도시 야경", Kind.PLACE, 2).steady(),
        new Rule("실내 공간", Kind.PLACE, 1).upright(),
    };

    private Guide() {}

    /** 고칠 것이 있으면 문장을, 없으면 null을 돌려줘요. half: 화면 세로 시야각 절반의 탄젠트 */
    static String advise(Rule rule, Person p, Phone phone, float half) {
        if (phone != null && !phone.upright) return "폰을 세로로 드세요";
        if (rule.needsPerson() && p == null) return "사람을 화면에 담으세요";
        if (phone != null && Math.abs(phone.roll) > 2.5) return "기울었어요. 수평을 맞추세요";
        double horizon = phone == null ? 0 : 0.5 - Math.tan(Math.toRadians(phone.pitch)) / (2 * half);

        if (rule.kind == Kind.FULL) {
            if (p.foot > 0.985) return "발끝이 잘려요. 뒤로 물러나세요";
            if (p.top < 0.04) return "머리가 잘려요. 뒤로 물러나세요";
            if (phone != null) {
                double height = (horizon - p.shoulder) / (p.hip - p.shoulder);
                if (height < 0.35) return "폰을 배꼽 높이까지 내리세요";
                if (height > 1.6) return "폰을 배꼽 높이까지 올리세요";
                if (Math.abs(phone.pitch) > 7) return "폰을 똑바로 세우세요";
            }
            float size = p.foot - p.top;
            if (size > 0.88) return "한 걸음 물러나세요";
            if (size < 0.5) return "두 걸음 다가가세요";
            if (p.foot < 0.8) return "발밑이 많이 남아요. 폰을 살짝 위로 향하세요";
        }
        if (rule.kind == Kind.BUST) {
            float size = p.shoulder - p.eye;
            if (size > 0.27) return "너무 가까워요. 한 걸음 물러나세요";
            if (size < 0.1) return "조금 더 다가가세요";
            if (phone != null) {
                double height = (horizon - p.eye) / size;
                if (height < -1.5) return "폰을 상대 눈높이까지 내리세요";
                if (height > 2.2) return "폰을 상대 눈높이까지 올리세요";
            }
            if (p.eye < 0.22) return "머리 위가 좁아요. 폰을 살짝 위로 향하세요";
            if (p.eye > 0.44) return "머리 위가 비었어요. 폰을 살짝 아래로 향하세요";
        }
        if (rule.kind == Kind.TRAVEL) {
            float size = p.foot - p.top;
            if (size < 0.3) return "사람이 작아요. 상대를 내 쪽으로 부르세요";
            if (p.top < 0.04 || size > 0.85) return "너무 가까워요. 뒤로 물러나세요";
            if (Math.min(Math.abs(p.x - 1 / 3f), Math.abs(p.x - 2 / 3f)) > 0.09) return "폰을 옆으로 돌려 상대를 세로선에 맞추세요";
        }
        if (rule.kind == Kind.HORIZON && phone != null) {
            float near = rule.lines[0];
            for (float line : rule.lines) if (Math.abs(line - horizon) < Math.abs(near - horizon)) near = line;
            if (horizon - near > 0.06) return "수평선이 낮아요. 폰을 조금 아래로 향하세요";
            if (near - horizon > 0.06) return "수평선이 높아요. 폰을 조금 위로 향하세요";
        }
        if (rule.upright && phone != null && Math.abs(phone.pitch) > 3) {
            return phone.pitch < 0 ? "위로 꺾였어요. 폰을 똑바로 세우세요" : "아래로 숙였어요. 폰을 똑바로 세우세요";
        }
        if (rule.dark != null && p.light < 70) return rule.dark;
        if (rule.steady && phone != null && phone.shake > 0.35) return "흔들려요. 팔꿈치를 몸에 붙이세요";
        return null;
    }
}
