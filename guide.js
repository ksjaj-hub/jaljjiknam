// 실시간 가이드의 판단 규칙이에요. 카메라와 상관없이 숫자만 받아 한 문장을 돌려줍니다.
//
// person: 화면 속 위치 (0 = 맨 위, 1 = 맨 아래). 사람이 없으면 null
//   { x, top, eye, shoulder, hip, foot, light }   light: 얼굴 밝기 0~255
// phone : 폰 센서 값. 센서를 못 쓰면 null
//   { roll, pitch, shake }   roll: 좌우 기울기(도), pitch: 아래를 볼수록 + (도), shake: 흔들림
// half  : 화면 세로 시야각 절반의 탄젠트 (배율이 클수록 작아짐)
//
// 원리: 카메라 높이에 있는 것은 화면의 "눈높이 선"에 놓여요. 폰을 똑바로 세우면
// 그 선이 화면 한가운데이고, 아래로 숙이면 위로 올라가요. 그래서 그 선이 몸의
// 어디를 지나는지 보면 폰이 배꼽 높이인지, 눈높이인지 알 수 있어요.

const LIVE = {
  fullbody: { kind: "full", zoom: 2 },
  halfbody: { kind: "bust", zoom: 2 },
  cafe: { kind: "bust", zoom: 2, dark: "얼굴이 어두워요. 창 쪽을 보게 하세요" },
  landscape: { kind: "travel", zoom: 1 },
  night: { kind: "bust", zoom: 1, steady: true, dark: "얼굴이 어두워요. 불빛 쪽을 보게 하세요" },
  backlight: { kind: "bust", zoom: 2, dark: "얼굴이 어두워요. 몸을 조금 돌리게 하세요" },
  nature: { kind: "horizon", zoom: 1, lines: [1 / 3, 2 / 3] },
  sunset: { kind: "horizon", zoom: 1, lines: [2 / 3] },
  street: { kind: "place", zoom: 1 },
  building: { kind: "place", zoom: 1, upright: true },
  city: { kind: "place", zoom: 2, steady: true },
  room: { kind: "place", zoom: 1, upright: true },
};

const horizonOf = (phone, half) => 0.5 - Math.tan(phone.pitch * Math.PI / 180) / (2 * half);

// 고칠 것이 있으면 문장을, 없으면 null을 돌려줘요. 위에 있는 규칙이 먼저예요.
function advise(rule, person, phone, half) {
  const people = ["full", "bust", "travel"].includes(rule.kind);
  if (people && !person) return "사람을 화면에 담으세요";
  if (phone && Math.abs(phone.roll) > 2.5) return "기울었어요. 노란 선을 수평으로 맞추세요";

  const horizon = phone && horizonOf(phone, half);

  if (rule.kind === "full") {
    if (person.foot > 0.985) return "발끝이 잘려요. 뒤로 물러나세요";
    if (person.top < 0.04) return "머리가 잘려요. 뒤로 물러나세요";
    if (phone) {
      // 0 = 어깨, 1 = 골반. 배꼽은 0.8쯤
      const height = (horizon - person.shoulder) / (person.hip - person.shoulder);
      if (height < 0.35) return "폰을 배꼽 높이까지 내리세요";
      if (height > 1.6) return "폰을 배꼽 높이까지 올리세요";
      if (Math.abs(phone.pitch) > 7) return "폰을 똑바로 세우세요";
    }
    const size = person.foot - person.top;
    if (size > 0.88) return "한 걸음 물러나세요";
    if (size < 0.5) return "두 걸음 다가가세요";
    if (person.foot < 0.8) return "발밑이 많이 남아요. 폰을 살짝 위로 향하세요";
  }

  if (rule.kind === "bust") {
    const size = person.shoulder - person.eye;
    if (size > 0.27) return "너무 가까워요. 한 걸음 물러나세요";
    if (size < 0.1) return "조금 더 다가가세요";
    if (phone) {
      const height = (horizon - person.eye) / size;
      if (height < -1.5) return "폰을 상대 눈높이까지 내리세요";
      if (height > 2.2) return "폰을 상대 눈높이까지 올리세요";
    }
    if (person.eye < 0.22) return "머리 위가 좁아요. 폰을 살짝 위로 향하세요";
    if (person.eye > 0.44) return "머리 위가 비었어요. 폰을 살짝 아래로 향하세요";
  }

  if (rule.kind === "travel") {
    const size = person.foot - person.top;
    if (size < 0.3) return "사람이 작아요. 상대를 내 쪽으로 부르세요";
    if (person.top < 0.04 || size > 0.85) return "너무 가까워요. 뒤로 물러나세요";
    const off = person.x < 0.5 ? person.x - 1 / 3 : person.x - 2 / 3; // 가까운 세로선에서 벗어난 정도
    if (Math.abs(off) > 0.09) return `폰을 ${off > 0 ? "오른쪽" : "왼쪽"}으로 돌려 상대를 세로선에 맞추세요`;
  }

  if (rule.kind === "horizon" && phone) {
    const near = rule.lines.reduce((a, b) => (Math.abs(b - horizon) < Math.abs(a - horizon) ? b : a));
    if (horizon - near > 0.06) return "수평선이 낮아요. 폰을 조금 아래로 향하세요";
    if (near - horizon > 0.06) return "수평선이 높아요. 폰을 조금 위로 향하세요";
  }

  if (rule.upright && phone && Math.abs(phone.pitch) > 3) {
    return phone.pitch < 0 ? "위로 꺾였어요. 폰을 똑바로 세우세요" : "아래로 숙였어요. 폰을 똑바로 세우세요";
  }
  if (rule.dark && person.light < 70) return rule.dark;
  if (rule.steady && phone && phone.shake > 0.35) return "흔들려요. 팔꿈치를 몸에 붙이세요";
  return null;
}
