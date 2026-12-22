// 앱에 나오는 문구는 모두 여기 있어요. 글만 고치고 싶으면 이 파일만 고치면 됩니다.
//
// steps  : 촬영자가 따라 할 순서 (내 위치 -> 폰 높이와 각도 -> 배율)
// say    : 상대에게 할 말 (배경 사진에는 대신 moment: 셔터를 누를 순간)
// mistake: 가장 흔한 실수
// pros   : 이 카드의 기준이 된 전문가 조언. 원문을 우리말로 줄여 쓴 것이고 link에 원문이 있어요.
//          새로 넣을 때는 원문에서 직접 확인한 내용만 쓰세요.
// group  : people(사람), background(배경), insta(인스타)
// good / bad: 구도 그림. notes의 y는 그림 위에서부터의 위치(%)예요.
// crop   : 첫 화면의 작은 그림에서 보여줄 위치 (안 쓰면 위쪽)
// guides : 사진 점검 화면에 겹치는 선. y는 사진 위에서부터의 위치(%)예요.
// checks : 사진 점검 질문. 중요한 것부터 쓰세요. "아니요"인 첫 질문의 fix를 보여줍니다.
const SCENES = [
  {
    id: "fullbody",
    group: "people",
    name: "전신",
    steps: [
      { do: "여섯 걸음쯤 물러나세요", why: "가까이서 찍으면 몸의 비율이 틀어져 보여요." },
      { do: "폰을 배꼽 높이로 내리고 똑바로 세우세요", why: "눈높이에서 내려 찍으면 다리가 짧아 보여요." },
      { do: "2배로 당기고 발밑을 조금 남기세요", why: "화면이 좁으면 배율은 두고 더 물러나세요." },
    ],
    say: "한쪽 발만 살짝 앞으로 내밀어 봐.",
    mistake: "발목에서 잘린 사진. 찍기 전에 발끝부터 확인하세요.",
    pros: [
      { who: "파이 저사, 웨딩 사진가", tip: "발목, 무릎, 손목 같은 관절에서는 사진을 자르지 않는다.", link: "https://www.slrlounge.com/portrait-cropping-guide-bad-portrait-crops-how-to-fix-them/" },
      { who: "Zoner 사진 강좌 (글쓴이 이름 없음)", tip: "전신은 모델의 배 높이에서, 4m쯤 떨어져 찍는다.", link: "https://learn.zoner.com/shooting-portraits-on-the-right-level/" },
    ],
    good: {
      image: "images/fullbody-good.svg",
      alt: "인물의 발끝이 화면 아래쪽에 가깝고, 머리 위에 여유가 있는 전신 사진",
      notes: [
        { y: 12, text: "머리 위는 넉넉하게" },
        { y: 53, text: "폰은 배꼽 높이" },
        { y: 94, text: "발밑은 조금만" },
      ],
    },
    bad: {
      image: "images/fullbody-bad.svg",
      alt: "위에서 내려 찍어 머리가 크고 다리가 짧으며, 발이 잘리고 기울어진 사진",
      notes: [
        { y: 14, text: "위가 텅 비었어요" },
        { y: 47, text: "머리가 한가운데예요" },
        { y: 94, text: "발이 잘렸어요" },
      ],
    },
    guides: [{ y: 94, text: "발끝은 이쯤" }],
    checks: [
      { q: "발끝까지 다 나왔나요?", fix: "두 걸음 더 물러나서 발끝부터 화면에 넣으세요." },
      { q: "발이 화면 아래쪽에 가까운가요?", fix: "한 걸음 다가가거나 폰을 아주 살짝 위로 향하세요." },
      { q: "다리가 실제만큼 길어 보이나요?", fix: "폰을 배꼽 높이로 내리고 똑바로 세우세요." },
      { q: "배경이 기울지 않았나요?", fix: "격자의 가로선을 바닥이나 건물 선에 맞추세요." },
    ],
  },
  {
    id: "halfbody",
    group: "people",
    name: "상반신",
    steps: [
      { do: "두세 걸음 떨어지세요", why: "너무 가까우면 얼굴 가운데가 커 보여요." },
      { do: "폰을 상대 눈높이에 맞추세요", why: "아래에서 올려 찍으면 턱이 커 보여요." },
      { do: "2배로 당겨 가슴 중간에서 자르세요", why: "어깨나 팔꿈치에서 자르면 어색해 보여요." },
    ],
    say: "어깨만 살짝 옆으로 돌리고 나 봐.",
    mistake: "얼굴이 화면 한가운데 있는 사진. 눈을 위쪽 가로선에 맞추세요.",
    pros: [
      { who: "파이 저사, 웨딩 사진가", tip: "가까운 인물 사진은 팔꿈치나 어깨 말고 가슴 중간에서 자른다.", link: "https://www.slrlounge.com/portrait-cropping-guide-bad-portrait-crops-how-to-fix-them/" },
      { who: "웨슬리 오버클리프트, 사진가", tip: "머리가 배경의 선과 겹치지 않게 두어 사람을 돋보이게 한다.", link: "https://alphauniverse.com/stories/composition-tips-for-portraits/" },
    ],
    good: {
      image: "images/halfbody-good.svg",
      alt: "눈이 위쪽 가로선에 있고 가슴 중간에서 잘린, 배경이 단순한 상반신 사진",
      notes: [
        { y: 7, text: "머리 위는 조금만" },
        { y: 33, text: "눈은 위쪽 선에" },
        { y: 94, text: "가슴 중간에서 자르기" },
      ],
    },
    bad: {
      image: "images/halfbody-bad.svg",
      alt: "얼굴이 화면 한가운데 있고 머리 뒤로 기둥이 솟은 상반신 사진",
      notes: [
        { y: 14, text: "머리에 기둥이 솟았어요" },
        { y: 53, text: "눈이 한가운데예요" },
        { y: 86, text: "배경이 어수선해요" },
      ],
    },
    guides: [{ y: 33.33, text: "눈은 이 선에" }],
    checks: [
      { q: "어깨나 팔꿈치에서 잘리지 않았나요?", fix: "가슴 중간에서 끝나도록 배율이나 거리를 조금 바꾸세요." },
      { q: "눈에 초점이 맞았나요?", fix: "화면에서 얼굴을 한 번 누르고 찍으세요." },
      { q: "눈이 위쪽 가로선 근처인가요?", fix: "폰을 살짝 내려 머리 위 빈 곳을 줄이세요." },
      { q: "머리 뒤가 깔끔한가요?", fix: "옆으로 한 걸음 옮겨 기둥이나 간판을 피하세요." },
    ],
  },
  {
    id: "cafe",
    group: "people",
    name: "카페",
    steps: [
      { do: "상대를 창가에 앉히고 맞은편에 앉으세요", why: "창문 빛이 얼굴을 부드럽게 비춰요." },
      { do: "앉은 채로 폰을 상대 눈높이에 맞추세요", why: "서서 내려 찍으면 머리가 커 보여요." },
      { do: "2배로 당기고 테이블을 조금 넣으세요", why: "컵이나 손이 보이면 분위기가 살아요." },
    ],
    say: "컵 잡고 창밖 한번 봐 봐.",
    mistake: "휴지와 영수증이 나온 사진. 찍기 전에 테이블부터 치우세요.",
    pros: [
      { who: "파이 저사, 웨딩 사진가", tip: "얼굴을 트인 하늘 쪽으로 돌리면 빛이 부드럽고 고르다. 이 카드는 그 원칙을 창가에 적용했다.", link: "https://www.slrlounge.com/mobile-phone-portrait-photography-tips/" },
      { who: "마이크 켈리, 건축 사진가", tip: "찍기 전에 5분쯤 들여 공간을 정리한다.", link: "https://fstoppers.com/location/taking-your-interior-and-architectural-photography-next-level-3130" },
    ],
    good: {
      image: "images/cafe-good.svg",
      alt: "창가에서 컵을 잡고 창 쪽을 보는, 테이블이 깔끔한 카페 사진",
      notes: [
        { y: 16, text: "창문 빛을 얼굴에" },
        { y: 36, text: "눈은 위쪽 선에" },
        { y: 82, text: "테이블은 조금만" },
      ],
    },
    bad: {
      image: "images/cafe-bad.svg",
      alt: "어두운 곳에서 위에서 내려 찍어 휴지와 영수증이 보이는 카페 사진",
      notes: [
        { y: 12, text: "창문이 없어 어두워요" },
        { y: 40, text: "머리가 커 보여요" },
        { y: 82, text: "테이블이 지저분해요" },
      ],
    },
    guides: [
      { y: 33.33, text: "눈은 이 선에" },
      { y: 80, text: "테이블은 이 아래로" },
    ],
    checks: [
      { q: "얼굴이 밝게 나왔나요?", fix: "상대 얼굴이 창 쪽을 보게 자리를 바꾸세요." },
      { q: "테이블이 깔끔한가요?", fix: "휴지와 영수증을 치우고 컵만 남기세요." },
      { q: "앉은 눈높이에서 찍었나요?", fix: "맞은편에 앉아 폰을 상대 눈높이에 맞추세요." },
    ],
  },
  {
    id: "landscape",
    group: "people",
    name: "풍경과 함께",
    steps: [
      { do: "상대를 배경에서 떼어 내 쪽으로 부르세요", why: "배경 앞에 바짝 서면 사람이 너무 작아져요." },
      { do: "폰을 가슴 높이로 들고 수평을 맞추세요", why: "바다나 건물은 조금만 기울어도 티가 나요." },
      { do: "1배로 두고 상대를 세로선에 맞추세요", why: "나머지 자리에 풍경이 들어와요." },
    ],
    say: "저쪽 풍경 보면서 천천히 걸어 봐.",
    mistake: "나무나 기둥이 머리 위로 솟은 사진. 옆으로 한 걸음 옮기세요.",
    pros: [
      { who: "댄 웨스터그렌, 내셔널 지오그래픽 트래블러 사진 디렉터", tip: "주인공도 수평선도 한가운데 두지 않는다. 가운데는 밋밋해 보인다.", link: "https://www.nationalgeographic.com/travel/article/the-simple-truth-about-good-composition" },
      { who: "웨슬리 오버클리프트, 사진가", tip: "수평선을 반듯하게 맞추고, 표정이 나올 때까지 기다린다.", link: "https://alphauniverse.com/stories/composition-tips-for-portraits/" },
    ],
    good: {
      image: "images/landscape-good.svg",
      alt: "바다의 수평이 맞고 사람이 오른쪽 세로선에 크게 서 있는 여행 사진",
      notes: [
        { y: 20, text: "풍경은 옆자리에" },
        { y: 49, text: "수평선은 반듯하게" },
        { y: 80, text: "사람은 세로선에" },
      ],
    },
    bad: {
      image: "images/landscape-bad.svg",
      alt: "바다가 기울고 멀리 있는 작은 사람 머리 위로 나무가 솟은 여행 사진",
      notes: [
        { y: 14, text: "머리에 나무가 솟았어요" },
        { y: 45, text: "바다가 기울었어요" },
        { y: 70, text: "사람이 너무 작아요" },
      ],
    },
    guides: [],
    checks: [
      { q: "수평선이나 건물이 반듯한가요?", fix: "격자의 가로선을 수평선에 맞추고 다시 찍으세요." },
      { q: "표정이 보일 만큼 사람이 큰가요?", fix: "풍경은 두고, 상대만 내 쪽으로 몇 걸음 오게 하세요." },
      { q: "사람이 세로선 근처에 있나요?", fix: "폰을 옆으로 살짝 돌려 상대를 세로선에 맞추세요." },
      { q: "머리 위로 솟은 것이 없나요?", fix: "옆으로 한 걸음 옮겨 나무나 기둥을 피하세요." },
    ],
  },
  {
    id: "night",
    group: "people",
    name: "야경",
    steps: [
      { do: "얼굴이 간판이나 가로등을 보게 하세요", why: "얼굴에 빛이 닿아야 밝고 선명해요." },
      { do: "두 손으로 잡고 팔꿈치를 몸에 붙이세요", why: "어두우면 작은 흔들림도 번져요." },
      { do: "1배로 두고, 찍은 뒤 3초 멈추세요", why: "밤에 당기면 화질이 떨어지기 쉬워요." },
    ],
    say: "셋 셀 동안만 가만히 있어 줘.",
    mistake: "플래시를 터뜨린 사진. 플래시를 끄고 밝은 곳으로 옮기세요.",
    pros: [
      { who: "제임스 랜섬 등 Food52 사진가들", tip: "가로등처럼 흔들리지 않는 빛을 쓰고, 폰을 받치고 여러 장 찍는다.", link: "https://www.yahoo.com/news/5-nighttime-photo-tips-from-the-pros-even-if-your-126018424900.html" },
    ],
    good: {
      image: "images/night-good.svg",
      alt: "간판 불빛이 얼굴을 비추고 뒤로 거리 불빛이 보이는 밤 사진",
      notes: [
        { y: 12, text: "뒤에는 거리 불빛" },
        { y: 37, text: "얼굴에는 간판 빛" },
        { y: 84, text: "플래시는 끄기" },
      ],
    },
    bad: {
      image: "images/night-bad.svg",
      alt: "플래시 때문에 얼굴이 하얗게 뜨고 배경은 까맣고 흔들린 밤 사진",
      notes: [
        { y: 9, text: "배경이 까매요" },
        { y: 38, text: "얼굴이 하얗게 떴어요" },
        { y: 82, text: "흔들렸어요" },
      ],
    },
    guides: [{ y: 33.33, text: "눈은 이 선에" }],
    checks: [
      { q: "흔들리지 않았나요?", fix: "팔꿈치를 몸에 붙이고, 찍은 뒤 3초 멈추세요." },
      { q: "얼굴이 잘 보이나요?", fix: "상대 얼굴이 간판이나 가로등을 보게 하세요." },
      { q: "피부색이 자연스러운가요?", fix: "플래시를 끄고 밝은 곳으로 몇 걸음 옮기세요." },
    ],
  },
  {
    id: "backlight",
    group: "people",
    name: "역광",
    steps: [
      { do: "해를 등지게 하고 머리 뒤에 어두운 곳을 두세요", why: "나무나 그늘 앞에서 머리카락이 빛나 보여요." },
      { do: "렌즈를 닦고 한 손으로 햇빛을 가리세요", why: "빛이 렌즈에 바로 들어오면 사진이 뿌예져요." },
      { do: "2배로 당기고 얼굴을 눌러 밝게 하세요", why: "그냥 찍으면 얼굴이 어둡게 나와요." },
    ],
    say: "턱 살짝 당기고 나 봐.",
    mistake: "얼굴이 까맣게 나온 사진. 밝기로 안 되면 자리를 바꾸세요.",
    pros: [
      { who: "파이 저사, 웨딩 사진가", tip: "머리 뒤에 어두운 배경을 두어 머리카락의 빛이 묻히지 않게 한다.", link: "https://www.slrlounge.com/mobile-phone-portrait-photography-tips/" },
      { who: "로버트 카푸토, 내셔널 지오그래픽 필자·사진가", tip: "렌즈에 해가 들어오면 손으로 그늘을 만든다. 손은 화면에 안 나오게 한다.", link: "https://www.nationalgeographic.com/photography/article/landscape-quick-tips" },
    ],
    good: {
      image: "images/backlight-good.svg",
      alt: "어두운 나무 앞에서 머리카락 테두리가 빛나고 얼굴은 밝은 사진",
      notes: [
        { y: 14, text: "해는 화면 밖에" },
        { y: 37, text: "얼굴은 눌러서 밝게" },
        { y: 58, text: "머리 뒤는 어둡게" },
      ],
    },
    bad: {
      image: "images/backlight-bad.svg",
      alt: "해가 옆에 그대로 보여 얼굴이 까맣고 화면이 뿌연 사진",
      notes: [
        { y: 14, text: "해가 그대로 보여요" },
        { y: 39, text: "얼굴이 까매요" },
        { y: 60, text: "빛이 번졌어요" },
      ],
    },
    guides: [{ y: 33.33, text: "눈은 이 선에" }],
    checks: [
      { q: "얼굴 표정이 잘 보이나요?", fix: "얼굴을 누르고 밝기를 올린 다음 다시 찍으세요." },
      { q: "사진이 뿌옇지 않나요?", fix: "렌즈를 닦고, 손으로 렌즈에 그늘을 만들고 찍으세요." },
      { q: "머리카락의 빛이 배경에서 또렷한가요?", fix: "머리 뒤에 나무나 그늘이 오도록 옆으로 옮기세요." },
    ],
  },
  {
    id: "group",
    group: "people",
    name: "단체",
    steps: [
      { do: "가운데 한두 명을 먼저 세우고 양옆에 붙이세요", why: "가운데를 정해 두면 줄이 넓게 퍼지지 않아요." },
      { do: "폰을 눈높이보다 조금 높이 드세요", why: "뒤에 선 사람 얼굴까지 다 보여요." },
      { do: "한 번에 다섯 장 넘게 찍으세요", why: "그래야 모두 눈 뜬 사진이 남아요." },
    ],
    say: "다 같이 손 흔들어 볼까? 여러 장 찍을게.",
    mistake: "한 장만 찍은 사진. 꼭 한 명은 눈을 감아요.",
    pros: [
      { who: "짐 리처드슨, 내셔널지오그래픽 사진가", tip: "가운데 한두 명을 중심으로 사람을 더하고, 양 끝에 설 사람을 정해 넓게 퍼지지 않게 한다. 모두 눈을 뜨게 하려면 여러 장 찍는다.", link: "https://www.nationalgeographic.com/photography/article/group-photos-richardson" },
    ],
    good: {
      image: "images/group-good.svg",
      alt: "다섯 명이 가운데로 모여 서고 모두의 얼굴이 보이는 단체 사진",
      notes: [
        { y: 14, text: "머리 위는 조금만" },
        { y: 47, text: "얼굴이 모두 보이게" },
        { y: 80, text: "어깨가 닿게 붙기" },
      ],
    },
    bad: {
      image: "images/group-bad.svg",
      alt: "네 명이 멀찍이 떨어져 서서 양 끝 사람이 잘리고 한 명은 눈을 감은 사진",
      notes: [
        { y: 20, text: "하늘만 넓어요" },
        { y: 58, text: "눈을 감았어요" },
        { y: 78, text: "양 끝이 잘렸어요" },
      ],
    },
    guides: [],
    checks: [
      { q: "모두의 얼굴이 보이나요?", fix: "폰을 조금 높이 들고, 가려진 사람을 옆으로 옮기세요." },
      { q: "모두 눈을 떴나요?", fix: "그 자리에서 다섯 장 넘게 이어서 찍으세요." },
      { q: "양 끝 사람이 잘리지 않았나요?", fix: "한 걸음 물러나거나 서로 더 붙으라고 하세요." },
    ],
  },
  {
    id: "nature",
    group: "background",
    name: "산과 바다",
    crop: "50% 100%",
    steps: [
      { do: "앞에 둘 바위나 꽃부터 찾으세요", why: "멀리만 찍으면 넓은 풍경도 납작해 보여요." },
      { do: "폰을 낮추고 그 앞으로 바짝 다가가세요", why: "앞쪽이 커지면서 깊이가 생겨요." },
      { do: "1배로 두고 수평선을 가로선에 맞추세요", why: "하늘이 멋지면 아래 선, 땅이 멋지면 위 선이에요." },
    ],
    moment: "해 뜬 직후나 해 지기 직전에 찍으세요.",
    mistake: "앞이 텅 비고 수평선이 한가운데인 사진. 앞에 둘 것부터 찾으세요.",
    pros: [
      { who: "마이클 포르틸로, 여행 사진 강사", tip: "넓게 찍을 때는 앞쪽 물체에 가까이 가고, 강처럼 이어지는 선을 찾는다.", link: "https://www.zeiss.com/photonics-and-optics/en/photography/blog/7-tips-for-mobile-photography.html" },
      { who: "로버트 카푸토, 내셔널 지오그래픽 필자·사진가", tip: "하늘이 중요하면 수평선을 아래쪽 3분의 1에, 아니면 위쪽 3분의 1에 둔다.", link: "https://www.nationalgeographic.com/photography/article/landscape-photography-tips" },
    ],
    good: {
      image: "images/nature-good.svg",
      alt: "앞에 큰 바위와 꽃이 있고 수평선이 위쪽 가로선에 있는 산과 호수 사진",
      notes: [
        { y: 12, text: "산은 뒤에 작게" },
        { y: 33, text: "수평선은 가로선에" },
        { y: 84, text: "앞에는 바위나 꽃" },
      ],
    },
    bad: {
      image: "images/nature-bad.svg",
      alt: "수평선이 기울어 한가운데 있고 앞이 텅 빈 풍경 사진",
      notes: [
        { y: 20, text: "하늘이 비었어요" },
        { y: 48, text: "기울고 한가운데예요" },
        { y: 84, text: "앞에 볼 게 없어요" },
      ],
    },
    guides: [{ y: 33.33, text: "수평선은 이 선이나" }, { y: 66.67, text: "이 선에" }],
    checks: [
      { q: "수평선이 반듯한가요?", fix: "격자의 가로선을 수평선에 맞추고 다시 찍으세요." },
      { q: "앞쪽에 눈길 가는 것이 있나요?", fix: "바위나 꽃 앞으로 다가가 폰을 낮추고 찍으세요." },
      { q: "수평선이 한가운데를 벗어났나요?", fix: "하늘과 땅 중 멋진 쪽이 3분의 2가 되게 구도를 바꾸세요." },
    ],
  },
  {
    id: "sunset",
    group: "background",
    name: "노을",
    steps: [
      { do: "해 지기 45분 전에 가서 자리를 잡으세요", why: "나무, 배, 사람처럼 모양이 또렷한 것을 찾으세요." },
      { do: "폰을 낮춰 그 모양을 하늘 앞에 두세요", why: "뒤가 하늘이어야 검은 윤곽이 살아나요." },
      { do: "밝은 하늘을 누르고 밝기를 조금 내리세요", why: "하늘 색이 진해지고 앞은 검게 나와요." },
    ],
    moment: "해가 진 뒤에도 바로 가지 말고 하늘 색을 지켜보세요.",
    mistake: "하늘이 하얗게 날아간 사진. 땅 말고 하늘을 눌러 밝기를 맞추세요.",
    pros: [
      { who: "시바니 레디, 웨딩·인물 사진가", tip: "45분 전에 도착하고, 낮은 곳에서 하늘을 뒤에 두고, 밝기는 하늘에 맞춘다.", link: "https://www.slrlounge.com/sunset-silhouettes-photography-tips" },
      { who: "데버라 샌디지, 여행 사진가", tip: "해가 꼭 나올 필요는 없다. 바위나 배에 닿은 빛도 사진이 된다.", link: "https://www.nikonusa.com/en/learn-and-explore/a/tips-and-techniques/best-tips-for-sunrise-and-sunset-photos.html" },
    ],
    good: {
      image: "images/sunset-good.svg",
      alt: "검은 나무 윤곽 옆으로 해가 지고 하늘 색이 진한 노을 사진",
      notes: [
        { y: 16, text: "하늘 색은 진하게" },
        { y: 44, text: "나무는 검은 윤곽" },
        { y: 66, text: "수평선은 아래 선에" },
      ],
    },
    bad: {
      image: "images/sunset-bad.svg",
      alt: "하늘이 하얗게 날아가고 볼거리가 없는 노을 사진",
      notes: [
        { y: 22, text: "하늘이 하얘요" },
        { y: 49, text: "한가운데를 갈랐어요" },
        { y: 80, text: "눈길 둘 곳이 없어요" },
      ],
    },
    guides: [{ y: 66.67, text: "수평선은 이 선에" }],
    checks: [
      { q: "하늘 색이 눈으로 본 것만큼 진한가요?", fix: "밝은 하늘을 누르고 밝기를 내려서 다시 찍으세요." },
      { q: "윤곽이 또렷한 주인공이 있나요?", fix: "나무나 배를 찾아 하늘 앞에 오게 하세요." },
      { q: "수평선이 반듯한가요?", fix: "격자의 가로선을 수평선에 맞추세요." },
    ],
  },
  {
    id: "street",
    group: "background",
    name: "거리",
    steps: [
      { do: "마음에 드는 배경을 고르고 멈춰 서세요", why: "걸으면서 찍으면 화면이 어수선해져요." },
      { do: "벽이나 기둥을 화면 한쪽에 크게 걸치세요", why: "가까운 것과 먼 것이 겹쳐 깊이가 생겨요." },
      { do: "1배로 두고 필요 없는 것은 옮겨 서서 빼세요", why: "간판과 차가 빠지면 주인공이 보여요." },
    ],
    moment: "빛이 드는 빈자리에 사람이 한 명 들어올 때 누르세요.",
    mistake: "다 담으려다 아무것도 안 보이는 사진. 주인공 하나만 정하세요.",
    pros: [
      { who: "팀 제이미슨의 방법, 사진가 알렉스 쿡 소개", tip: "배경을 먼저 고르고, 가까운 물체를 크게 넣고, 빈자리에 사람이 올 때까지 기다린다.", link: "https://fstoppers.com/education/how-build-layered-street-photo-background-905067" },
    ],
    good: {
      image: "images/street-good.svg",
      alt: "어두운 벽을 한쪽에 걸치고 빛이 드는 골목에 한 사람이 걷는 사진",
      notes: [
        { y: 14, text: "한쪽에 가까운 벽" },
        { y: 46, text: "골목 선은 안쪽으로" },
        { y: 70, text: "빛 속에 한 사람" },
      ],
    },
    bad: {
      image: "images/street-bad.svg",
      alt: "간판, 전선, 차, 사람들이 뒤엉킨 거리 사진",
      notes: [
        { y: 16, text: "간판이 너무 많아요" },
        { y: 56, text: "사람들이 겹쳤어요" },
        { y: 80, text: "차가 앞을 막았어요" },
      ],
    },
    guides: [],
    checks: [
      { q: "주인공이 하나로 보이나요?", fix: "한 사람이나 한 가게만 남도록 자리를 옮기세요." },
      { q: "사람들이 서로 겹치지 않았나요?", fix: "빈자리에 한 명만 들어올 때까지 기다리세요." },
      { q: "가까운 것과 먼 것이 함께 있나요?", fix: "벽이나 기둥 옆에 붙어 서서 화면 한쪽에 걸치세요." },
    ],
  },
  {
    id: "building",
    group: "background",
    name: "건물",
    steps: [
      { do: "건물 전체가 들어올 때까지 물러나세요", why: "바로 밑에서 찍으면 건물이 뒤로 넘어가 보여요." },
      { do: "폰을 똑바로 세우고 위로 꺾지 마세요", why: "세로선이 반듯해야 건물이 안정돼 보여요." },
      { do: "1배로 넉넉히 찍고 나중에 잘라 내세요", why: "빈 땅이 남아도 잘라 내면 돼요." },
    ],
    moment: "앞을 지나는 차와 사람이 비켜난 순간에 누르세요.",
    mistake: "폰을 꺾어 올려 찍은 사진. 더 물러나서 폰을 세우세요.",
    pros: [
      { who: "미하엘 브라이퉁, 풍경 사진가", tip: "카메라를 수평으로 두고 필요한 것보다 넓게 찍은 뒤 나중에 바로잡는다.", link: "https://fstoppers.com/architecture/7-tips-better-cityscape-photos-603907" },
      { who: "조너선 리드, 사진가", tip: "정면이면 정면, 모서리면 모서리로 정하고 어중간한 각도는 피한다.", link: "https://fstoppers.com/architecture/are-you-making-these-common-mistakes-your-architectural-photography-371093" },
    ],
    good: {
      image: "images/building-good.svg",
      alt: "세로선이 반듯하고 앞길이 문으로 이어지는 건물 정면 사진",
      notes: [
        { y: 10, text: "위쪽도 여유 있게" },
        { y: 42, text: "세로선은 반듯하게" },
        { y: 88, text: "길이 문으로 이어지게" },
      ],
    },
    bad: {
      image: "images/building-bad.svg",
      alt: "올려 찍어 건물이 좁아지며 기울고 꼭대기가 잘린 사진",
      notes: [
        { y: 6, text: "꼭대기가 잘렸어요" },
        { y: 44, text: "뒤로 넘어가 보여요" },
        { y: 88, text: "너무 가까워요" },
      ],
    },
    guides: [],
    checks: [
      { q: "건물의 세로선이 반듯한가요?", fix: "몇 걸음 물러나 폰을 똑바로 세우고 찍으세요." },
      { q: "꼭대기까지 다 나왔나요?", fix: "폰을 꺾지 말고 더 물러나세요. 안 되면 0.5배로 바꾸세요." },
      { q: "정면이나 모서리 중 하나로 찍었나요?", fix: "정면 한가운데에 서거나, 아예 모서리 쪽으로 옮기세요." },
    ],
  },
  {
    id: "city",
    group: "background",
    name: "도시 야경",
    steps: [
      { do: "해가 질 때 가서 하늘이 파랄 때 찍으세요", why: "하늘이 까매지면 건물 모양이 사라져요." },
      { do: "난간이나 벽에 폰을 받치세요", why: "어두우면 작은 흔들림도 번져요." },
      { do: "2배로 당겨 빛나는 건물만 담으세요", why: "넓게 찍으면 까만 곳이 너무 많아져요." },
    ],
    moment: "하늘은 파랗고 건물 불은 켜진 짧은 시간을 노리세요.",
    mistake: "까만 하늘에 불빛만 번진 사진. 다음에는 해 질 때 가세요.",
    pros: [
      { who: "미하엘 브라이퉁, 풍경 사진가", tip: "해 질 때 시작해 파란 하늘까지 찍는다. 하늘이 까매질 때까지 기다리지 않는다.", link: "https://fstoppers.com/architecture/7-tips-better-cityscape-photos-603907" },
      { who: "제임스 랜섬 등 Food52 사진가들", tip: "어두울 때는 폰을 어딘가에 받치고 여러 장 찍는다.", link: "https://www.yahoo.com/news/5-nighttime-photo-tips-from-the-pros-even-if-your-126018424900.html" },
    ],
    good: {
      image: "images/city-good.svg",
      alt: "파란 저녁 하늘 아래 불 켜진 건물들이 강물에 비치는 사진",
      notes: [
        { y: 10, text: "하늘은 아직 파랗게" },
        { y: 42, text: "불 켜진 건물만" },
        { y: 84, text: "물에 비친 빛까지" },
      ],
    },
    bad: {
      image: "images/city-bad.svg",
      alt: "까만 하늘에 불빛이 흔들려 번진 야경 사진",
      notes: [
        { y: 20, text: "하늘이 까매요" },
        { y: 56, text: "불빛이 흔들렸어요" },
        { y: 84, text: "까만 곳이 너무 많아요" },
      ],
    },
    guides: [{ y: 66.67, text: "건물 바닥은 이 선에" }],
    checks: [
      { q: "불빛이 번지지 않고 또렷한가요?", fix: "난간에 폰을 받치고 여러 장 찍으세요." },
      { q: "하늘에 파란빛이 남아 있나요?", fix: "해가 진 직후에 다시 찍으세요." },
      { q: "화면이 빛나는 건물로 채워졌나요?", fix: "2배로 당겨 까만 곳을 줄이세요." },
    ],
  },
  {
    id: "room",
    group: "background",
    name: "실내 공간",
    steps: [
      { do: "5분만 치우고 방 모서리에 서세요", why: "모서리에서 찍으면 공간 구조가 보여요." },
      { do: "폰을 가슴 높이에서 똑바로 세우세요", why: "기울면 벽과 창문이 삐뚤어져 보여요." },
      { do: "1배로 두고 문틀이 안 나오게 들어가세요", why: "가까운 문틀이나 스탠드는 시선을 가려요." },
    ],
    moment: "창으로 빛이 부드럽게 들어오는 낮에 찍으세요.",
    mistake: "옷과 전선이 보이는 사진. 찍기 전에 바닥부터 치우세요.",
    pros: [
      { who: "애비 퍼거슨, 사진가·사진 교육자", tip: "방 모서리에서, 바닥에서 120~150cm 높이로, 카메라를 수평으로 두고 찍는다.", link: "https://fstoppers.com/education/4-easy-ways-improve-your-real-estate-photography-compositions-563000" },
      { who: "마이크 켈리, 건축 사진가", tip: "찍기 전에 5분쯤 들여 물건을 바로잡고, 세로선을 챙긴다.", link: "https://fstoppers.com/location/taking-your-interior-and-architectural-photography-next-level-3130" },
    ],
    good: {
      image: "images/room-good.svg",
      alt: "모서리에서 찍어 벽 선이 반듯하고 창으로 빛이 드는 깔끔한 방 사진",
      notes: [
        { y: 12, text: "벽 모서리는 반듯하게" },
        { y: 38, text: "빛은 창문에서" },
        { y: 86, text: "바닥은 비우기" },
      ],
    },
    bad: {
      image: "images/room-bad.svg",
      alt: "기울고 문틀이 걸리고 바닥에 물건이 널린 방 사진",
      notes: [
        { y: 12, text: "조명이 번졌어요" },
        { y: 42, text: "벽이 기울었어요" },
        { y: 82, text: "바닥이 어수선해요" },
      ],
    },
    guides: [],
    checks: [
      { q: "벽과 창문의 세로선이 반듯한가요?", fix: "폰을 가슴 높이에서 똑바로 세우고 다시 찍으세요." },
      { q: "바닥과 테이블이 깔끔한가요?", fix: "옷, 전선, 휴지를 치우고 다시 찍으세요." },
      { q: "방의 구조가 보이나요?", fix: "벽 앞 말고 방 모서리로 옮겨 서세요." },
    ],
  },
  {
    id: "food",
    group: "background",
    name: "음식",
    steps: [
      { do: "창가에 앉고 플래시는 끄세요", why: "플래시를 켜면 음식이 딱딱하고 번들거려 보여요." },
      { do: "음식 바로 위에서 폰을 눕히세요", why: "폰으로 비스듬히 찍으면 그릇이 찌그러져 보여요." },
      { do: "60cm쯤 떨어지고 주변을 치우세요", why: "너무 가까우면 폰이 초점을 못 맞춰요." },
    ],
    moment: "음식이 나온 직후, 한 입 먹기 전에 찍으세요.",
    mistake: "내 그림자가 드리운 사진. 창을 등지지 말고 옆에 두세요.",
    pros: [
      { who: "레베카 헤일, 내셔널지오그래픽 스튜디오 사진가", tip: "폰은 45도로 찍으면 모양이 틀어지니 바로 위에서 찍는다. 창문처럼 크고 부드러운 빛을 쓰고 플래시와 조명은 끈다.", link: "https://www.nationalgeographic.com/culture/article/5-tips-for-photographing-food-on-your-phone" },
      { who: "대니얼 크리거, 음식 사진가", tip: "폰은 너무 가까우면 잘 못 찍으니 60~120cm 떨어진다. 접시와 냅킨, 수저 정도만 남기고 식탁을 치운다.", link: "https://www.timeout.com/newyork/restaurants/make-your-instagram-shots-better-with-five-tips-from-daniel-krieger" },
    ],
    good: {
      image: "images/food-good.svg",
      alt: "바로 위에서 찍어 그릇이 동그랗고 주변이 깔끔한 음식 사진",
      notes: [
        { y: 20, text: "빛은 창문에서" },
        { y: 51, text: "그릇은 동그랗게" },
        { y: 84, text: "수저만 살짝" },
      ],
    },
    bad: {
      image: "images/food-bad.svg",
      alt: "비스듬히 찍어 그릇이 찌그러지고 그림자와 휴지, 영수증이 보이는 음식 사진",
      notes: [
        { y: 10, text: "조명이 번졌어요" },
        { y: 45, text: "주변이 어수선해요" },
        { y: 84, text: "그림자가 졌어요" },
      ],
    },
    guides: [],
    checks: [
      { q: "그릇이 찌그러지지 않았나요?", fix: "음식 바로 위에서 폰을 식탁과 나란히 눕히세요." },
      { q: "내 그림자가 없나요?", fix: "창이 옆에 오도록 자리를 옮기세요." },
      { q: "그릇 주변이 깔끔한가요?", fix: "휴지, 영수증, 폰을 치우고 다시 찍으세요." },
    ],
  },
  {
    id: "space",
    group: "insta",
    name: "여백 샷",
    crop: "50% 88%",
    steps: [
      { do: "하늘이나 빈 벽을 배경으로 고르세요", why: "배경이 단순할수록 사람이 눈에 들어와요." },
      { do: "멀찍이 물러나 사람을 작게 담으세요", why: "사진의 절반 넘게 비워야 여백이 살아요." },
      { do: "1배로 두고 상대를 왼쪽이나 오른쪽 세로선에 두세요", why: "한가운데 두면 증명사진 같아 보여요." },
    ],
    say: "카메라 보지 말고 천천히 걸어 봐.",
    mistake: "간판이나 다른 사람이 걸린 사진. 옆으로 옮겨 빼고 찍으세요.",
    pros: [
      { who: "어도비 사진 강좌 (사진가 윌 밀른 등 참여)", tip: "빈 공간을 사진의 절반 이상으로 두고, 사람은 3분할 선에 맞춘다. 시선을 빼앗는 것은 화면에서 뺀다.", link: "https://www.adobe.com/creativecloud/photography/discover/negative-space-photography.html" },
    ],
    good: {
      image: "images/space-good.svg",
      alt: "넓은 빈 벽 앞에 사람이 오른쪽 아래에 작게 서 있는 사진",
      notes: [
        { y: 25, text: "절반 넘게 비우기" },
        { y: 62, text: "사람은 작게" },
        { y: 88, text: "세로선에 맞추기" },
      ],
    },
    bad: {
      image: "images/space-bad.svg",
      alt: "간판이 많은 거리에서 사람이 한가운데 크게 찍히고 발이 잘린 사진",
      notes: [
        { y: 16, text: "배경이 어수선해요" },
        { y: 45, text: "사람이 너무 커요" },
        { y: 92, text: "발이 잘렸어요" },
      ],
    },
    guides: [],
    checks: [
      { q: "사진의 절반 넘게 비어 있나요?", fix: "세 걸음 더 물러나서 사람을 작게 담으세요." },
      { q: "배경이 단순한가요?", fix: "하늘이나 빈 벽만 보이는 쪽으로 옮기세요." },
      { q: "사람이 한가운데에서 벗어났나요?", fix: "폰을 옆으로 돌려 사람을 세로선에 맞추세요." },
    ],
  },
  {
    id: "candid",
    group: "insta",
    name: "안 보는 척",
    steps: [
      { do: "두세 걸음 떨어져 2배로 당기세요", why: "바로 앞에 폰이 있으면 표정이 굳어요." },
      { do: "창밖이나 먼 곳을 보게 하세요", why: "시선만 돌려도 우연히 찍힌 것처럼 보여요." },
      { do: "말을 걸면서 여러 장 찍으세요", why: "웃다가 멈추는 순간이 가장 자연스러워요." },
    ],
    say: "저기 봐 봐. 요즘 제일 재밌었던 일이 뭐야?",
    mistake: "“하나, 둘, 셋” 하고 찍은 사진. 세지 말고 계속 찍으세요.",
    pros: [
      { who: "제임스 마허, ExpertPhotography", tip: "취미나 여행을 물어보며 이야기를 듣다가, 자연스러운 표정이 나오면 카메라를 들어 짧게 이어 찍는다.", link: "https://expertphotography.com/candid-photography-tips" },
      { who: "어도비 사진 강좌 (사진기자 베스 나카무라 등 참여)", tip: "찍히는 사람이 카메라를 잊게 만드는 것이 핵심이다.", link: "https://www.adobe.com/creativecloud/photography/type/candid-photography.html" },
    ],
    good: {
      image: "images/candid-good.svg",
      alt: "창가에서 창밖을 보며 웃는 사람의 상반신 사진",
      notes: [
        { y: 14, text: "빛은 창문에서" },
        { y: 36, text: "시선은 창밖으로" },
        { y: 80, text: "편하게 웃는 순간" },
      ],
    },
    bad: {
      image: "images/candid-bad.svg",
      alt: "정면을 보고 굳은 표정으로 브이를 한 사진",
      notes: [
        { y: 20, text: "배경이 칙칙해요" },
        { y: 43, text: "카메라만 봐요" },
        { y: 62, text: "늘 하는 브이예요" },
      ],
    },
    guides: [{ y: 33.33, text: "눈은 이 선에" }],
    checks: [
      { q: "시선이 카메라 밖을 향하나요?", fix: "창밖이나 먼 곳을 보라고 하세요." },
      { q: "표정이 자연스러운가요?", fix: "질문을 하나 던지고, 대답하는 동안 찍으세요." },
      { q: "눈이 위쪽 가로선 근처인가요?", fix: "폰을 살짝 내려 머리 위 빈 곳을 줄이세요." },
    ],
  },
  {
    id: "back",
    group: "insta",
    name: "뒷모습",
    crop: "50% 78%",
    steps: [
      { do: "상대를 풍경 쪽으로 돌려세우세요", why: "무엇을 보고 있는지 보여야 이야기가 생겨요." },
      { do: "뒤로 물러나 발끝까지 담으세요", why: "풍경과 사람이 함께 보여야 해요." },
      { do: "1배로 두고 상대를 세로선에 맞추세요", why: "사람이 보는 풍경이 가려지지 않아요." },
    ],
    say: "저 앞으로 천천히 걸어가 봐.",
    mistake: "아무것도 없는 곳에서 찍은 뒷모습. 바라볼 풍경이 있어야 해요.",
    pros: [
      { who: "톰 호건, 카메라·사진 저술가", tip: "뒷모습은 이유가 있을 때 좋다. 무언가를 보고 있거나 어디로 가는 중일 때 찍으면 앞에 있는 풍경까지 이어진다.", link: "https://bythom.com/technique/teaching-points/28--things-you-cant-shoot.html" },
    ],
    good: {
      image: "images/back-good.svg",
      alt: "바다를 바라보는 사람의 뒷모습이 오른쪽 세로선에 있는 사진",
      notes: [
        { y: 20, text: "보는 풍경을 넓게" },
        { y: 52, text: "뒤돌아 바다 보기" },
        { y: 92, text: "발끝까지 담기" },
      ],
    },
    bad: {
      image: "images/back-bad.svg",
      alt: "기울어진 바다 앞에서 정면을 보고 한가운데 크게 선 사진",
      notes: [
        { y: 22, text: "풍경을 가렸어요" },
        { y: 46, text: "수평선이 기울었어요" },
        { y: 70, text: "한가운데 서 있어요" },
      ],
    },
    guides: [],
    checks: [
      { q: "무엇을 보고 있는지 보이나요?", fix: "한 걸음 옆으로 옮겨 상대 앞의 풍경을 담으세요." },
      { q: "발끝까지 나왔나요?", fix: "두 걸음 더 물러나세요." },
      { q: "수평선이 반듯한가요?", fix: "격자의 가로선을 수평선에 맞추세요." },
    ],
  },
];

// 폰 설정 화면. 메뉴 이름은 폰 업데이트로 바뀔 수 있어요.
// 인스타 카드 아래에 함께 보여 주는 안내
const UPLOAD = {
  tips: [
    "3:4 비율 그대로 올리세요. 프로필 목록도 3:4라서 잘리지 않아요.",
    "카메라의 필터 아이콘에서 하나를 골라 계속 쓰세요. 색이 비슷해야 피드가 정돈돼 보여요.",
  ],
  who: "비율은 버퍼의 2026년 인스타 크기 안내에서 확인했어요",
  link: "https://buffer.com/resources/instagram-image-size/",
};

const PHONES = {
  iphone: {
    name: "아이폰",
    items: [
      { id: "grid", title: "격자와 수준기 켜기", how: "설정 앱 > 카메라에서 ‘격자’와 ‘수준기’를 켜세요." },
      { id: "lens", title: "렌즈 닦기", how: "안경닦이나 부드러운 천으로 뒷면 렌즈를 닦으세요." },
      { id: "zoom", title: "2배 버튼 찾기", how: "카메라 화면 아래쪽 숫자에서 2를 누르세요. 없으면 두 손가락으로 벌리세요." },
      { id: "focus", title: "초점과 밝기 연습하기", how: "얼굴을 누르고, 옆에 나온 해 모양을 위아래로 밀어 보세요." },
    ],
  },
  galaxy: {
    name: "갤럭시",
    items: [
      { id: "grid", title: "안내선 켜기", how: "카메라 앱 > 설정에서 ‘수직/수평 안내선’을 켜세요. 안 보이면 ‘촬영 가이드’ 안을 보세요." },
      { id: "lens", title: "렌즈 닦기", how: "안경닦이나 부드러운 천으로 뒷면 렌즈를 닦으세요." },
      { id: "zoom", title: "2배 버튼 찾기", how: "카메라 화면 아래쪽 숫자에서 2를 누르세요. 없으면 두 손가락으로 벌리세요." },
      { id: "focus", title: "초점과 밝기 연습하기", how: "얼굴을 누르고, 옆에 나온 밝기 막대를 밀어 보세요." },
    ],
  },
};
