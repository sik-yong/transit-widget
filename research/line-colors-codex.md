# 위젯 노선 색 띠 자료

확인일 2026-12-02 KST. **공식 표준**은 운영기관·지자체가 직접 공개한 RGB다. **공식 화면**은 운영기관 웹사이트의 실제 CSS·JS 값 또는 아이콘의 불투명 배경 픽셀이다. 화면 표기색과 차량 도색 규격은 적용 대상이 다르다. 표준 RGB는 명시된 RGB 열을 HEX로 변환했고, 색을 특정할 수 없는 경우에는 미확인으로 뒀다.

## 1. 서울 실시간 지하철 `subwayId`

코드표와 최신 첨부 역 목록(`실시간도착_역정보(20261102).xlsx`, 696행)의 합집합은 아래 20개다. **19개 호선에서 공개 샘플 `realtimePosition`의 실제 코드 반환을 12월 2일 재확인**했다. `1061`은 코드표에만 나온다. 이날 역별 서울역과 일괄의 공개 샘플에는 `1001, 1003, 1004, 1009, 1065, 1093`이 나왔다. 위치 API에서 실측한 19개와 역별 도착을 검증한 범위는 다르다. [역별 도착 명세·역 목록](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do) · [일괄 도착](https://data.seoul.go.kr/dataList/OA-15799/A/1/datasetView.do) · [호선별 위치](https://data.seoul.go.kr/dataList/OA-12601/A/1/datasetView.do)

| 코드 | 호선 | HEX | 출처·구분 |
| --- | --- | --- | --- |
| 1001 | 1호선 | `#004A85` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1002 | 2호선 | `#00A23F` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1003 | 3호선 | `#ED6C00` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1004 | 4호선 | `#009BCE` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1005 | 5호선 | `#794698` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1006 | 6호선 | `#7C4932` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1007 | 7호선 | `#6E7E31` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1008 | 8호선 | `#D11D70` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1009 | 9호선 | `#A49D87` | 공식 표준 RGB · [서울시 색상표 1쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=1) |
| 1032 | GTX-A | 미확인 | 공식 종합 노선도에는 노선과 기호가 있다. 서울시 색상표에 GTX-A RGB는 없다. 공식 웹사이트 제작사의 GTX Blue `#505996`은 웹 브랜드 팔레트이며 노선 표준 HEX는 미확인. [서울시 종합 노선도](https://news.seoul.go.kr/culture/files/2023/12/202603030941470009-scaled.jpg) · [설계사 웹 디자인 자료](https://www.by-bk.com/our/experience/1) |
| 1061 | 중앙선 | 미확인 | 공식 문서에 코드만 있음. 별도 역 목록·현재 응답·표준 RGB 모두 미확인. [역별 도착 명세](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do) |
| 1063 | 경의중앙선 | `#6AC2B3` | 공식 표준 RGB · [서울시 색상표 2쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=2) |
| 1065 | 공항철도 | `#0079AC` | 공식 표준 RGB · [서울시 색상표 2쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=2) |
| 1067 | 경춘선 | `#007A62` | 공식 표준 RGB · [서울시 색상표 3쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=3) |
| 1075 | 수인분당선 | `#ECA300` | 공식 표준 RGB · [서울시 색상표 2쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=2) |
| 1077 | 신분당선 | `#B81B30` | 공식 표준 RGB · [서울시 색상표 2쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=2) |
| 1081 | 경강선 | `#0B318F` | 공식 표준 RGB · [서울시 색상표 3쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=3) |
| 1092 | 우이신설선 | `#BACC50` | 공식 표준 RGB · [서울시 색상표 3쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=3) |
| 1093 | 서해선 | `#5EAC41` | 공식 표준 RGB · [서울시 색상표 3쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=3) |
| 1094 | 신림선 | `#5E7DBB` | 공식 표준 RGB. API 출력 설명에 누락됐으나 역 목록과 위치 응답에서 확인. [서울시 색상표 3쪽](https://news.seoul.go.kr/culture/files/2025/05/68219503904018.57272657.pdf#page=3) |

**개편 시점.** 서울시는 2023년 12월 발표한 최종 개선안에서 노선 색의 명도·채도를 바꾸고 색과 패턴을 개선했다고 명시했다. 서울시가 현재 배포하는 색상표 PDF는 **2025년 5월 12일 생성**이며 위 표는 이 문서의 `RGB` 열이다. 별도의 2025년 일괄 재변경 여부와 호선별 전후 전체 대응표는 미확인이다. 역사·차량마다 개편 색이 적용된 시점도 다를 수 있다. [2023년 최종 발표](https://mediahub.seoul.go.kr/news/article/newsArticlePrintPopup.do?articleNo=2009879) · [서울시 최신 디자인 안내 및 색상표](https://news.seoul.go.kr/culture/archives/522224)

## 2. 경기도 GBIS `routeTypeCd`

공식 매뉴얼의 **16개 코드 전체**를 대조했다. HEX는 GBIS 통합검색의 **정류소 도착 목록 유형 배지**로 통일했다. `routeTypeCross=1`과 `2/3` 분기에 따라 같은 코드의 배지가 달라진다. 표의 기본값은 해당 분기값이 없을 때 GBIS 화면의 값이다. 색상 참조 링크는 [GBIS 노선 유형 명세](https://www.gbis.go.kr/gbis2014/publicService.action?cmd=mBaseInfo) · [통합검색](https://www.gbis.go.kr/gbis2014/schBus.action?mapTabCd=1) · [코드별 배지 연결 JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) · [배지 CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23).

| 코드 | 명세상 유형 | HEX | 출처·구분 |
| --- | --- | --- | --- |
| 11 | 직행좌석형 시내 | `#FF0000` | 공식 화면 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |
| 12 | 좌석형 시내 | `#0000FF` 기본·2/3, `#0B7240` 1 | 공식 화면 · [GBIS 분기 JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 13 | 일반형 시내 | `#0B7240` 기본·1, `#0000FF` 2/3 | 공식 화면 · [GBIS 분기 JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 14 | 광역급행형 시내 | `#FF0000` | 공식 화면 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |
| 15 | 따복형 시내 | 미확인 | 공식 지도 차량 아이콘은 초록 계열. 유형 배지 전용값이 없고 화면별 기본 분기가 달라 단일 HEX는 미확인. [GBIS JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 16 | 경기순환 | `#FF0000` | 공식 화면에서 11·21과 같은 배지색 · [GBIS JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 21 | 직행좌석형 농어촌 | `#FF0000` | 공식 화면 · [GBIS JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 22 | 좌석형 농어촌 | 미확인 | 유형 배지 전용값 미확인. 코드 12와 같은 색이라는 근거는 확보하지 못했다. [GBIS JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 23 | 일반형 농어촌 | `#0B7240` 기본·1, `#0000FF` 2/3 | 공식 화면 · [GBIS 분기 JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 30 | 마을 | `#EFE600` | 공식 화면 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |
| 41 | 고속형 시외 | `#8400FF` | 공식 화면 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |
| 42 | 좌석형 시외 | `#8400FF` | 공식 화면 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |
| 43 | 일반형 시외 | `#8400FF` | 공식 화면 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |
| 51 | 리무진 공항 | `#808080` | 공식 화면 목록 배지. 노선 상세 패널의 같은 유형 배경은 `#6D6D6D`. [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) · [GBIS JS](https://www.gbis.go.kr/gbis2014/js/map/searchTotal_2025.js?ver=1.31) |
| 52 | 좌석형 공항 | `#808080` | 공식 화면 목록 배지 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |
| 53 | 일반형 공항 | `#808080` | 공식 화면 목록 배지 · [GBIS CSS](https://www.gbis.go.kr/gbis2014/resources/css/sub_2025.css?ver1.23) |

**차량 도색 기준.** 경기도의 종전 G-BUS 공식 도색은 일반 초록(Pantone 334 C), 좌석 파랑(Process Blue C), 직행좌석 빨강(1788 C), 마을 노랑(130 C), 공항 프리미엄 갈색(8603 C, 바니시)이다. 자료에는 Pantone·CMYK가 있으며 HEX는 미확인이다. 현재 차량 전체에 단일 도색이 일괄 적용된다는 근거는 확인하지 못했다. 화면 색 용도에는 위 공식 GBIS 배지값을 우선 사용한다. [경기도 브랜드 발표](https://gnews.gg.go.kr/briefing/brief_gongbo_view.do?BS_CODE=S017&number=415) · [경기버스 브랜드 적용 매뉴얼 AS01](https://memory.library.kr/files/original/8339897d6a2d45c233e6d3d6184b4b81.pdf#page=18)

## 3. 서울 버스 `routeType`

공공데이터포털 노선정보의 공식 코드를 TOPIS 노선 검색 템플릿의 `rtCd`와 대조했다. HEX는 CSS로 연결된 PNG에서 흰색을 제외한 **가장 빈번한 완전 불투명 색상**이다. 7·8은 TOPIS에서 타 지역 노선을 표시한 색이다. [서울 노선 API 명세](https://www.data.go.kr/data/15000193/openapi.do) · [TOPIS 버스 지도](https://topis.seoul.go.kr/map/openBusMap.do) · [TOPIS 아이콘 CSS](https://topis.seoul.go.kr/common/css/map.css)

| 코드 | 유형 | HEX | 출처·구분 |
| --- | --- | --- | --- |
| 0 | 공용 | 미확인 | 지도 템플릿의 일반 분기에는 코드 전용 아이콘이 없다. [TOPIS 버스 지도](https://topis.seoul.go.kr/map/openBusMap.do) |
| 1 | 공항 | `#70AFDF` | 공식 화면 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_06.png) |
| 2 | 마을 | `#D36300` | 공식 화면 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_town.png) |
| 3 | 간선 | `#4569CF` | 공식 화면 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_02.png) |
| 4 | 지선 | `#46AE1D` | 공식 화면 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_01.png) |
| 5 | 순환 | `#CA9300` | 공식 화면 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_04.png) |
| 6 | 광역 | `#BD1D1E` | 공식 화면 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_03.png) |
| 7 | 인천 | `#243D9A` | 서울 TOPIS의 공식 표시색 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_07.png) |
| 8 | 경기 | `#F7941D` | 서울 TOPIS의 공식 표시색 · [TOPIS 아이콘](https://topis.seoul.go.kr/common/img/map/bus_icon_08.png) |
| 9 | 폐지 | 미확인 | API에 정의된 운영 상태. 지도에 별도 색상 없음. [서울 노선 API](https://www.data.go.kr/data/15000193/openapi.do) |

서울시는 도색의 기본 구분을 간선 파랑·지선 초록·순환 노랑·광역 빨강으로 안내했다. 위 숫자는 TOPIS 디지털 화면에 쓰인 색이다. TOPIS 화면의 추가 분기 `10 관광 / 12 자율 / 13 동행 / 14 한강`은 해당 노선정보 API 코드표에서 반환 여부가 확인되지 않아 이 매핑에 넣지 않았다. [서울 버스 체계 안내](https://news.seoul.go.kr/traffic/archives/1706) · [서울시 버스 색 설명](https://mediahub.seoul.go.kr/archives/144006) · [TOPIS 지도](https://topis.seoul.go.kr/map/openBusMap.do)

## 4. 4dp 띠 판독성

`#1E2A36`을 60% 불투명, 띠를 100% 불투명으로 가정했다. sRGB에서 검정 배경 위 합성색은 `#121920`, 흰 배경 위는 `#787F86`이다. 아래 값은 두 극단과 기준 배경을 비교한 계산값이다. 실제 바탕화면, LockStar·AOD, 색각 보정은 미실측이다. 비텍스트 식별의 **3:1**을 참고값으로 삼고 노선명·번호를 텍스트로 유지한다. [W3C 비텍스트 대비](https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html) · [색상 단독 사용](https://www.w3.org/WAI/WCAG22/Understanding/use-of-color.html)

| 살피기 어려운 항목 | 계산 및 관찰 |
| --- | --- |
| 어두운 바탕에서 묻히는 색 | 검정 바탕 위 합성 기준 경강 1.56:1, 서울 표기 인천 1.86:1, 1호선 1.96:1, GBIS 파랑 2.06:1, 6호선 2.41:1, 5호선 2.65:1, 신분당 2.73:1, 서울 광역 2.83:1, GBIS 시외 2.89:1, GBIS 초록 2.95:1. |
| 밝은 배경의 투과 | 흰 바탕 위 합성 기준 신림 1.01:1, GBIS 빨강 1.01:1, GBIS 공항 1.03:1, 서울 마을 1.07:1. 이 조건에서는 조사한 대표색 대부분이 3:1 아래다. |
| 색이 가까운 쌍 | D65 sRGB→CIE Lab 거리(ΔE76, 작을수록 가까움) 경강–서울 표기 인천 5.6, 3호선–서울 마을 9.6, 신분당–서울 광역 11.7, 수인분당–서울 순환 12.2, 4호선–공항철도 13.6. 2호선–서해선–서울 지선도 녹색 계열에서 혼동 후보. 이 값은 4dp에서 읽히는 정도를 실측한 값과는 다르다. |
| 색이 같은 유형 | GBIS 11·14·16·21은 빨강, 41·42·43은 보라, 51·52·53은 회색을 공유한다. 시계 분기에 따라 12·13·23도 파랑 또는 초록을 공유한다. |

**베타 적용안.** 색 띠는 보조 정보로 쓰고 행에 버스 번호 또는 지하철 호선명을 남긴다. 색 대비 확보가 필요한 화면은 띠 바로 뒤를 불투명하게 만들거나 대비가 높은 가는 경계를 시험한다. 미확인 코드는 색상 미지정 상태로 두거나 앱의 공용 중립색을 쓴다. 중립색은 공식 노선색과 다른 역할로 문서화한다. 밝고 어두운 배경 각각에서 같은 계열의 두 행을 나란히 배치해 S26 Ultra 홈·LockStar·AOD에서 확인한다.
