package io.github.ksjajhub.jaljjiknam;

/** 웹앱의 guide.js와 같은 판단 규칙이에요. 한쪽을 고치면 다른 쪽도 고쳐 주세요. */
final class Guide {
    enum Kind { FULL, BUST, TRAVEL, HORIZON, PLACE }

    enum Move { NONE, UP, DOWN, LEFT, RIGHT, CLOSER, BACK, TILT_UP, TILT_DOWN, LEVEL }

    static final class Advice {
        final String text;
        final Move move;
        Advice(String text, Move move) { this.text = text; this.move = move; }
    }

    /** 화면에 그리는 맞출 선. at: 위나 왼쪽에서부터 0~1 */
    static final class Line {
        final float at;
        final String text;
        final boolean vertical;
        Line(float at, String text, boolean vertical) { this.at = at; this.text = text; this.vertical = vertical; }
    }

    /** 화면 속 위치. 0 = 맨 위, 1 = 맨 아래. light는 얼굴 밝기 0~255 */
    static final class Person {
        float x, top, eye, shoulder, hip, foot, light;
    }

    /** roll: 좌우 기울기(도), pitch: 아래를 볼수록 +(도), shake: 흔들림 */
    static final class Phone {
        float roll, pitch, shake;
        int side; // 0 세로, 1 폰의 오른쪽이 위, -1 폰의 왼쪽이 위
    }

    static final class Rule {
        final String id;
        final Kind kind;
        final int zoom;
        boolean steady, upright;
        String dark;
        float[] lines = {};

        Rule(String id, Kind kind, int zoom) { this.id = id; this.kind = kind; this.zoom = zoom; }
        Rule dark(String text) { dark = text; return this; }
        Rule steady() { steady = true; return this; }
        Rule upright() { upright = true; return this; }
        Rule lines(float... at) { lines = at; return this; }
        boolean needsPerson() { return kind == Kind.FULL || kind == Kind.BUST || kind == Kind.TRAVEL; }
    }

    static final Rule[] RULES = {
        new Rule("fullbody", Kind.FULL, 2),
        new Rule("halfbody", Kind.BUST, 2),
        new Rule("cafe", Kind.BUST, 2).dark("얼굴이 어두워요. 창 쪽을 보게 하세요"),
        new Rule("landscape", Kind.TRAVEL, 1),
        new Rule("night", Kind.BUST, 1).steady().dark("얼굴이 어두워요. 불빛 쪽을 보게 하세요"),
        new Rule("backlight", Kind.BUST, 2).dark("얼굴이 어두워요. 몸을 조금 돌리게 하세요"),
        new Rule("nature", Kind.HORIZON, 1).lines(1 / 3f, 2 / 3f),
        new Rule("sunset", Kind.HORIZON, 1).lines(2 / 3f),
        new Rule("street", Kind.PLACE, 1),
        new Rule("building", Kind.PLACE, 1).upright(),
        new Rule("city", Kind.PLACE, 2).steady(),
        new Rule("room", Kind.PLACE, 1).upright(),
    };

    private Guide() {}

    static Rule find(String id) {
        for (Rule rule : RULES) if (rule.id.equals(id)) return rule;
        return RULES[0];
    }

    /** 고칠 것이 있으면 문장을, 없으면 null을 돌려줘요. half: 화면 세로 시야각 절반의 탄젠트 */
    static Advice advise(Rule rule, Person p, Phone phone, float half) {
        if (rule.needsPerson() && p == null) return new Advice("사람을 화면에 담으세요", Move.NONE);
        if (phone != null && Math.abs(phone.roll) > 2.5) return new Advice("기울었어요. 수평을 맞추세요", Move.LEVEL);
        double horizon = phone == null ? 0 : 0.5 - Math.tan(Math.toRadians(phone.pitch)) / (2 * half);

        if (rule.kind == Kind.FULL) {
            if (p.foot > 0.985) return new Advice("발끝이 잘려요. 뒤로 물러나세요", Move.BACK);
            if (p.top < 0.04) return new Advice("머리가 잘려요. 뒤로 물러나세요", Move.BACK);
            if (phone != null) {
                double height = (horizon - p.shoulder) / (p.hip - p.shoulder);
                if (height < 0.35) return new Advice("폰을 배꼽 높이까지 내리세요", Move.DOWN);
                if (height > 1.6) return new Advice("폰을 배꼽 높이까지 올리세요", Move.UP);
                if (Math.abs(phone.pitch) > 7) return new Advice("폰을 똑바로 세우세요", phone.pitch < 0 ? Move.TILT_DOWN : Move.TILT_UP);
            }
            float size = p.foot - p.top;
            if (size > 0.88) return new Advice("한 걸음 물러나세요", Move.BACK);
            if (size < 0.5) return new Advice("두 걸음 다가가세요", Move.CLOSER);
            if (p.foot < 0.8) return new Advice("발밑이 많이 남아요. 폰을 살짝 위로 향하세요", Move.TILT_UP);
        }
        if (rule.kind == Kind.BUST) {
            float size = p.shoulder - p.eye;
            if (size > 0.27) return new Advice("너무 가까워요. 한 걸음 물러나세요", Move.BACK);
            if (size < 0.1) return new Advice("조금 더 다가가세요", Move.CLOSER);
            if (phone != null) {
                double height = (horizon - p.eye) / size;
                if (height < -1.5) return new Advice("폰을 상대 눈높이까지 내리세요", Move.DOWN);
                if (height > 2.2) return new Advice("폰을 상대 눈높이까지 올리세요", Move.UP);
            }
            if (p.eye < 0.22) return new Advice("머리 위가 좁아요. 폰을 살짝 위로 향하세요", Move.TILT_UP);
            if (p.eye > 0.44) return new Advice("머리 위가 비었어요. 폰을 살짝 아래로 향하세요", Move.TILT_DOWN);
        }
        if (rule.kind == Kind.TRAVEL) {
            float size = p.foot - p.top;
            if (size < 0.3) return new Advice("사람이 작아요. 상대를 내 쪽으로 부르세요", Move.CLOSER);
            if (p.top < 0.04 || size > 0.85) return new Advice("너무 가까워요. 뒤로 물러나세요", Move.BACK);
            float off = p.x < 0.5f ? p.x - 1 / 3f : p.x - 2 / 3f; // 가까운 세로선에서 벗어난 정도
            if (off > 0.09) return new Advice("폰을 오른쪽으로 돌려 상대를 세로선에 맞추세요", Move.RIGHT);
            if (off < -0.09) return new Advice("폰을 왼쪽으로 돌려 상대를 세로선에 맞추세요", Move.LEFT);
        }
        if (rule.kind == Kind.HORIZON && phone != null) {
            float near = rule.lines[0];
            for (float line : rule.lines) if (Math.abs(line - horizon) < Math.abs(near - horizon)) near = line;
            if (horizon - near > 0.06) return new Advice("수평선이 낮아요. 폰을 조금 아래로 향하세요", Move.TILT_DOWN);
            if (near - horizon > 0.06) return new Advice("수평선이 높아요. 폰을 조금 위로 향하세요", Move.TILT_UP);
        }
        if (rule.upright && phone != null && Math.abs(phone.pitch) > 3) {
            return phone.pitch < 0 ? new Advice("위로 꺾였어요. 폰을 똑바로 세우세요", Move.TILT_DOWN)
                : new Advice("아래로 숙였어요. 폰을 똑바로 세우세요", Move.TILT_UP);
        }
        if (rule.dark != null && p.light < 70) return new Advice(rule.dark, Move.NONE);
        if (rule.steady && phone != null && phone.shake > 0.35) return new Advice("흔들려요. 팔꿈치를 몸에 붙이세요", Move.NONE);
        return null;
    }
}
