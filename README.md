# 출퇴근 위젯

내가 타는 버스와 지하철이 몇 분 뒤에 오는지, 앱을 열지 않고 홈 화면과 잠금화면에서 바로 보는 Android 위젯입니다.

## 왜 만들었나

출근길에 정류장으로 걸어가면서 "지금 뛰어야 하나"를 판단하려면 지도 앱을 열고, 정류장을 찾고, 노선을 고르는 몇 단계를 거쳐야 했습니다. 매일 보는 정류장과 역은 몇 개로 정해져 있으니, 그것만 위젯 하나에 모아 두고 탭 한 번으로 새로 고치면 됩니다.

## 핵심 기능

**위젯**
- 즐겨찾기 1~4개(버스·지하철 섞어서)를 한 위젯에 스크롤 없이 표시
- **새로고침 버튼을 눌렀을 때만 조회**. 자동 갱신은 없습니다. 위젯을 놓은 직후에도 조회하지 않습니다.
- 버스는 `4분`처럼 분 단위, 지하철은 `2정거장 전`, `전역 도착`처럼 정거장 단위로 표시합니다. 원천 데이터의 초 단위 값이 0으로 오는 경우가 많아 분으로 바꾸지 않습니다.
- 지하철은 열차마다 행선지를 보여 줍니다(예: `고색행 · 다음 인천행 8정거장 전`).
- **정류장 노선 묶음**: 한 정류장에서 타는 노선 여러 개(최대 10개)를 즐겨찾기 1개로 묶으면, 그중 가장 먼저 오는 버스를 한 줄에 보여 줍니다(예: 배지 `150` · `곧 도착` · `150 곧 도착 · 다음 160 8분`). 배지 색은 가장 먼저 오는 노선의 유형 색이고, 조회 전에는 중립 회색입니다. 서버는 정류장을 한 번만 조회합니다.
- 조회 시각은 위젯 머리줄에 하나만 표시합니다(예: `13:38 조회`).
- 행별로 결과를 처리합니다. 한 행이 실패해도 다른 행은 그대로 보이고, 실패한 행만 `갱신 실패 · 마지막 HH:mm`으로 바뀝니다.
- 노선 배지: 노선 색 바탕에 노선 번호나 짧은 호선 이름(`150`, `수인`, `2`)을 넣습니다. 바탕이 밝으면 검정 글자, 어두우면 흰 글자를 씁니다.
- 큰 숫자와 작은 단위, 글자 그림자로 밝은 배경화면 위에서도 읽기 쉽게 했습니다.
- 위젯 높이에 들어가는 만큼만 행을 표시하고, 좁으면 1행 축약형으로 바뀝니다.
- **위젯을 길게 누른 뒤 설정**에서 바탕 투명도(0~100%)를 위젯마다 따로 정할 수 있습니다.
- 갤럭시 홈 화면, 굿락 LockStar 잠금화면(잠금 해제 없이 새로고침 가능), AOD 표시를 실기기에서 확인했습니다.

**앱**
- 버스 정류장 검색: 경기와 서울 결과를 함께 보여 줍니다. 길 건너편에 같은 이름의 정류장이 있어도 구분할 수 있도록 **다음 정류장**과 지나는 노선을 함께 표시합니다.
- 노선과 방향 선택: 노선 배지 색으로 유형을 구분하고, 방향은 `○○행` 또는 `○○ 방면`으로 표시합니다. 노선을 눌러 여러 개 체크하면 묶음으로 저장됩니다.
- 저장한 버스 즐겨찾기 줄을 누르면 삭제 없이 노선만 고칠 수 있습니다(저장한 노선이 미리 체크됨).
- 검색 화면에 최근 고른 정류장·역을 탭별로 5개까지 보여 줍니다.
- 지하철역 검색과 방향 선택(`상행 · 왕십리방면`, 2호선은 `내선/외선`)
- 즐겨찾기는 최대 4개입니다. ≡ 손잡이를 끌어서 순서를 바꿀 수 있습니다(애니메이션 포함).

## 구조

```
[Android 위젯·앱] ──HTTPS──> [Cloudflare Workers 서버] ──> 공공 API (경기 GBIS, 서울 버스, 서울 지하철)
  즐겨찾기·마지막 응답은        공공 API 키 보관(secret)
  기기 안에 저장                정류장·역 단위 30초 캐시
```

- **공공 API 키는 서버에만 둡니다.** 앱에는 키가 들어가지 않습니다.
- 서버는 같은 정류장·역을 가리키는 즐겨찾기를 묶어 공공 API를 한 번만 부르고, 결과에서 노선과 방향을 골라냅니다.
- 캐시는 데이터센터별 Workers Cache API를 씁니다. 성공 응답은 30초, 빈 응답은 15초 동안 둡니다. 캐시 적중이어도 원천 데이터의 기준 시각은 유지합니다.
- 공공 API 대기 시간은 3초이고 재시도는 1회입니다. 앱의 응답 대기(15초)보다 서버가 항상 먼저 끝나므로, 느린 제공처가 있어도 그 행만 실패로 처리됩니다.

### 서버 API

| 경로 | 용도 |
| --- | --- |
| `POST /v1/arrivals` | 즐겨찾기 최대 4개의 도착 정보. 항목에 `routes`(같은 정류장 노선 최대 10개)를 넣으면 묶음으로 처리 |
| `GET /v1/search/bus?q=` | 정류장 검색(경기·서울, 경계 정류장 중복 제거, 다음 정류장 포함) |
| `GET /v1/bus/routes` | 정류장을 지나는 노선과 방향 |
| `GET /v1/search/subway?q=` | 지하철역 검색(실시간 도착을 제공하는 호선만) |
| `GET /v1/subway/directions` | 역·호선의 방향 선택지 |

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| 앱 | Kotlin, Android AppWidget(RemoteViews, 크기별 레이아웃), 기본 Android View. 추가 라이브러리 없음 |
| 빌드 | Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, minSdk 31, targetSdk 36 |
| 서버 | Cloudflare Workers 무료 플랜(JavaScript), Workers Cache API, wrangler 4 |
| 시험 기기 | Galaxy S26 Ultra(SM-S948N, Android 17, One UI 9.0) |

## 폴더 구성

```
android/                 Android 앱·위젯
  app/src/main/java/...  WidgetStore(즐겨찾기·조회), TransitWidgetProvider(위젯),
                         MainActivity·SearchActivity(앱 화면), WidgetSettingsActivity(위젯 설정),
                         LineColors(노선 색), Api(서버 호출), Ui(공통 스타일)
server/                  Cloudflare Workers 서버
  src/index.js           도착 정보 API, 캐시
  src/search.js          검색 API
  src/providers/         제공처별 호출·정리(gbis, seoulBus, seoulSubway)
research/                API·경쟁 앱·노선 색 조사 문서, 코드리뷰 기록
transit-widget-plan.md   기획 문서
```

## 직접 실행하기

**1. 공공 API 키 발급**
- 공공데이터포털: 아래 "데이터 출처"의 경기·서울 버스 API 활용신청(키 하나에 여러 API가 묶임)
- 서울 열린데이터광장: 실시간 지하철 인증키

**2. 서버 배포**
```bash
cd server
npm install
npx wrangler login
echo -n "tw-$(openssl rand -hex 6)" > .worker-name   # Worker 이름 = 서버 주소. 커밋 제외
npx wrangler secret put DATA_GO_KR_KEY   --name "$(cat .worker-name)"   # 공공데이터포털 키
npx wrangler secret put SEOUL_SUBWAY_KEY --name "$(cat .worker-name)"   # 서울 실시간 지하철 키
npm run deploy
```
- 서버 주소는 `https://<Worker 이름>.<계정 workers.dev 하위 도메인>.workers.dev`입니다. 서버에 인증이 없으므로 주소를 저장소에 올리지 않습니다.

**3. 앱 빌드**
- `android/local.properties`(커밋 제외)에 `transit.server=https://...`로 서버 주소를 적습니다. 빌드할 때 앱에 들어갑니다.
```bash
cd android
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

키는 `.env`(커밋 제외)와 Workers secret에만 둡니다.

## 릴리스

[Releases](../../releases)에는 버전별 변경 내용만 적고 APK는 올리지 않습니다. APK 안에 서버 주소가 들어가기 때문입니다. 개인용이라 Play 스토어에도 올리지 않으며, 위 "직접 실행하기"대로 빌드해 설치합니다.

## 데이터 출처

**실시간 도착·검색 API**
- 경기도 버스 도착: [경기도_버스도착정보 조회](https://www.data.go.kr/data/15080346/openapi.do) (`apis.data.go.kr/6410000/busarrivalservice/v2`)
- 경기도 정류소: [경기도_정류소 조회](https://www.data.go.kr/data/15080666/openapi.do) (`apis.data.go.kr/6410000/busstationservice/v2`)
- 경기도 노선: 경기도_버스노선 조회 (`apis.data.go.kr/6410000/busrouteservice/v2`)
- 서울 버스 도착: [서울특별시_버스도착정보조회](https://www.data.go.kr/data/15000314/openapi.do)
- 서울 정류소: [서울특별시_정류소정보조회](https://www.data.go.kr/data/15000303/openapi.do)
- 서울 노선: [서울특별시_노선정보조회](https://www.data.go.kr/data/15000193/openapi.do)
- 서울 실시간 지하철 역별 도착: [서울 열린데이터광장 OA-12764](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do)
- 서울 지하철역 정보 검색: 서울 열린데이터광장 `SearchInfoBySubwayNameService`

**노선 색** (자세한 표와 근거: `research/line-colors-codex.md`)
- 지하철: [서울시 노선 색상표(2025)](https://news.seoul.go.kr/culture/archives/522224)
- 경기 버스: [GBIS](https://www.gbis.go.kr/) 공식 화면의 노선 유형 배지색
- 서울 버스: [TOPIS](https://topis.seoul.go.kr/) 공식 화면의 노선 아이콘색

**플랫폼**
- [Cloudflare Workers 한도](https://developers.cloudflare.com/workers/platform/limits/): 무료 플랜 하루 10만 요청, 요청당 외부 호출 50회
- [Workers Cache API](https://developers.cloudflare.com/workers/runtime-apis/cache/)

공공 데이터의 이용 조건(출처 표시 등)은 각 데이터 페이지의 이용허락범위를 따릅니다.

## 알려진 한계

- 서울 실시간 지하철 데이터는 원천 갱신이 2~3분 늦을 때가 있습니다. 머리줄의 조회 시각보다 실제 정보가 오래됐을 수 있습니다.
- 경기 버스는 노선 목록에 다음 정류장 정보가 없어 노선 방향을 종점(`○○행`)으로 표시합니다.
- 인천 1·2호선, 경전철(용인·의정부·김포)은 서울 실시간 도착 API에서 제공하지 않아 지원하지 않습니다.
- 모든 위젯이 같은 즐겨찾기 목록을 씁니다. 위젯마다 다른 것은 바탕 투명도뿐입니다.
- 서버 주소를 아는 사람은 누구나 호출할 수 있습니다. 개인용이라 별도 인증은 두지 않았습니다.

## 개발 방식

구현은 Claude Code가 맡고, 기획·설계 검토·코드리뷰·자료 조사는 Codex가 맡았습니다. 조사와 리뷰 결과는 `research/` 폴더에 남겼습니다.
