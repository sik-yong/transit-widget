# 지하철 실시간 도착 OpenAPI 조사

확인일 2026-11-30 KST. 서울시 공식 명세와 첨부 역 목록을 대조하고 공개 샘플 키로 응답을 확인했다. 시험역 발급 키 표본은 Claude Code 전달 증거다. 현장 도착 검증은 미확인이다.

## 베타 판단

**시험역의 양방향 실시간 운행 상태는 역별 도착 API에서 확인됐다.** 15:58 KST 발급 키로 조회한 네 행에서 전역 도착 및 남은 정거장 메시지가 반환됐다. 확정된 베타 표시 단위는 지하철이 정거장 또는 운행 상태, GBIS 버스가 분이다. 일괄 API의 시험역과 각 방면의 시간대별 안정성은 미확인이다. [서울 역별 도착 및 공식 역 목록](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do) · [일괄 도착](https://data.seoul.go.kr/dataList/OA-15799/A/1/datasetView.do) · [열차 위치](https://data.seoul.go.kr/dataList/OA-12601/A/1/datasetView.do)

**서해선 `1093`의 도착 행을 일괄 API에서 확인했다.** 2026-11-30 15:40 KST 무렵 원시·달미·원종·대곡 행을 받았다. 해당 표본의 `barvlDt`는 모두 0이고 상행 진입·도착 상태였다. 다음 열차의 양수 ETA와 양방향의 품질은 미확인이다. **인천 1·2호선**은 서울 도착 API의 코드표와 첨부 역 목록에 없고, 외부 연결에 쓸 공식 공개 ETA API는 미확인이다. 인천에 위치한 수도권 1·7호선, 수인분당선, 공항철도와는 별개다. [일괄 도착](https://data.seoul.go.kr/dataList/OA-15799/A/1/datasetView.do) · [인천교통공사 사이버스테이션 안내](https://www.ictr.or.kr/main/bbs/bbsMsgDetail.do?bcd=report&msg_seq=1986&pgno=52)

## 1. 서울 TOPIS 연동 명세

공통 호스트는 `http://swopenapi.seoul.go.kr/api/subway/{key}/{format}/`이다. 공개 샘플로 HTTP 동작을 확인했다. 같은 호스트의 HTTPS 요청은 테스트 환경에서 시간 초과했다. 공식 HTTPS 주소와 발급 키의 보안 전송 경로는 미확인이다. 키가 URL 경로에 있으므로 발급 키를 사용하면 서버 접근 로그, 예외 메시지와 HTTP 추적에서 경로를 마스킹해야 한다. 앱에서 서버까지는 HTTPS로 연결한다. [서울 Open API 안내](https://data.seoul.go.kr/together/guide/useGuide.do) · [서울 역별 도착 명세](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do)

| 기능 | 요청 경로 | 응답 필드와 역할 |
| --- | --- | --- |
| 역별 도착 `OA-12764` | `realtimeStationArrival/0/5/{역명}` 형태. 역명 URL 인코딩, 조회용 별칭과 범위 지정. 샘플 키는 `서울` 역명 제한. | `statnId/statnNm`, `subwayId`, `updnLine`, `trainLineNm`, 인접역 `statnFid/statnTid`, 종착 `bstatnId/bstatnNm`, `barvlDt`(초), `recptnDt`(생성 시각), `btrainNo`, `ordkey`, `arvlCd`, `arvlMsg2/3`, `btrainSttus`, `lstcarAt`. 각 방면을 찾으려면 반환 범위와 전체 건수를 확인해야 한다. [역별 명세](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do) |
| 일괄 도착 `OA-15799` | 공식 예시는 `realtimeStationArrival/ALL`. 문서에는 시작·끝 인덱스도 필수로 기재돼 있으나 예시와 차이가 있다. 발급 키의 페이지 계약은 미확인. | 역별과 같은 핵심 도착 필드. HTTP 200이어도 본문의 결과 코드를 확인한다. 샘플에서는 본문 `total`이 약 2,950이고 배열은 30행이었다. 일부 행만 받은 응답으로 특정 역의 미지원 여부를 판정할 수 없다. [일괄 명세](https://data.seoul.go.kr/dataList/OA-15799/A/1/datasetView.do) |
| 호선별 위치 `OA-12601` | `realtimePosition/0/5/{호선명}` 형태. | `subwayId/subwayNm`, 현재 `statnId/statnNm`, `trainNo`, `lastRecptnDt/recptnDt`, `updnLine`(표본 `0/1`), 종착 `statnTid/statnTnm`, `trainSttus`, 급행·막차 관련 필드. 역 단위의 열차 위치와 상태를 준다. 좌표와 도착 ETA는 명세에 없다. [위치 명세](https://data.seoul.go.kr/dataList/OA-12601/A/1/datasetView.do) |

### 2026-11-30 공개 샘플 키 실측

| 호출 | 응답 | 해석 |
| --- | --- | --- |
| `json/realtimeStationArrival/0/5/서울` | HTTP 200 · `INFO-000` · 총 22건 중 5행, `1001/1004/1063/1065` 및 `recptnDt` | 역별 도착 API와 JSON이 실제 동작한다. |
| `json/realtimeStationArrival/0/5/시험역` | HTTP 200 · 본문 `ERROR-336` · 도착 행 없음 | 문서의 서울역 샘플 범위 밖이다. 오류 문구에 건수 제한이 나오더라도 요청 범위는 0~5였다. 시험역 미지원으로 판정할 근거가 없다. |
| `xml/realtimeStationArrival/ALL` 및 `json/realtimeStationArrival/ALL` | HTTP 200 · `INFO-000` · 15:39~15:46 KST에 본문 총 2,955~2,961건, 매번 30행. 서해선 1093과 수도권 1호선 천안·수원 등 서울 밖 도착 행 수신. | 공식 예시 그대로 호출 가능. 이번 표본에서는 시험역·인접역1·인접역2 미관측. URL에 `/0/5`를 붙이면 `ERROR-500`, `?START_INDEX=31&END_INDEX=60`를 붙이면 그대로 1~30행을 받아 페이지 이동을 확인하지 못했다. |
| `json/realtimePosition/0/5/수인분당선` | HTTP 200 · `INFO-000` · 총 33건 중 5행, 시험역 `1075000001`, `updnLine=0`, `trainSttus=1`, `recptnDt=2026-11-30 15:38:14` | 시험역의 실제 열차 위치 관측. `barvlDt`가 없으므로 시험역 도착 ETA 증거로 사용할 수 없다. |
| `json/realtimePosition/0/5/서해선` | HTTP 200 · `INFO-000` · 총 9건 중 5행, 원시·신현·대곡·부천종합운동장 및 `recptnDt` | 서해선의 열차 위치도 확인했다. |

일괄 명세에 나열된 `xmlf`와 `xls`도 같은 샘플 키로 확인했다. 둘 다 HTTP 200에 본문 `ERROR-301`을 반환해 추가 도착 행을 확보하지 못했다.

### 시험역 발급 키 실측 · Claude Code 전달

2026-11-30 15:58 KST `realtimeStationArrival/0/20/시험역`이 HTTP 200 · `INFO-000` · 총 4행을 반환했다. 모두 `subwayId=1075`, `statnId=1075000001`, `barvlDt=0`, `recptnDt=15:57:51~15:57:56`이었다.

| 방면과 행선 | 상태 코드 | 원천 메시지 |
| --- | --- | --- |
| 인접역1 방면 · 왕십리행 | 5 | 전역 도착 |
| 인접역1 방면 · 왕십리행 | 99 | [6]번째 전역 (다른역) |
| 인접역2 방면 · 고색행 | 99 | [2]번째 전역 (다른역) |
| 인접역2 방면 · 인천행 | 99 | [6]번째 전역 (다른역) |

### 시험정류장 시험노선번 실측 · Claude Code 전달

2026-11-30 16:28 KST에 GBIS `getBusArrivalItemv2`로 마을버스 시험노선번(`routeId=000000009`, 종점B↔종점A)을 조회했다. 아래 두 정류소는 같은 이름이며, `getBusRouteStationListv2`의 경유 순번으로 다음 정류소를 확인했다. [GBIS 도착 API](https://www.data.go.kr/data/15080346/openapi.do) · [경기버스 공유서비스](https://gbis.go.kr/gbis2014/publicService.action?cmd=openApiInfo)

| 시험정류장 정류소 ID · 번호 | 순번 · 다음 정류소 · 방면 | 도착 응답 |
| --- | --- | --- |
| `000000001` · `00001` | 11 · 인근정류장1 · 종점A 방면 | `resultCode=0`, 차량 예측 필드가 모두 빈 문자열. 이 시점은 정상 빈 응답이다. |
| `000000002` · `00002` | 38 · 인근정류장2 · 종점B 방면 | `predictTime1=3`분, `predictTimeSec1=204`초, `locationNo1=3`, `stationNm1=인근정류장3`. 차차량은 빈 문자열. |

빈 문자열은 예측값 없음으로 해석한다. 양방향에 동일한 노선이 지나므로 정류소 ID와 경유 순번을 함께 확인한다. 이 한 번의 조회에서 종점A 방면의 양수 ETA와 현장 도착 오차는 미확인이다.

## 2. 수도권 호선 전체 대조

역별 도착 상세 페이지에서 내려받은 `실시간도착_역정보(20261102).xlsx`의 본문 696행을 `SUBWAY_ID`로 집계했다. 아래 건수는 **호선별 역 목록 행 수**다. 같은 역명이 호선마다 별도 ID를 가질 수 있고, 역·방면별 실시간 도착의 상시 제공은 별도 검증이 필요하다. **첨부 파일에 있는 19개 호선을 각각 공개 샘플 위치 API로 호출했고, 19개 모두 `INFO-000`과 각 호선 코드의 열차 위치 행 5개를 반환했다.** 신림선 `1094`와 GTX-A `1032`도 확인했다. 표에는 별도로 관측한 도착 행을 표시했다. [공식 첨부 파일 및 출력 코드표](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do) · [호선별 위치 명세](https://data.seoul.go.kr/dataList/OA-12601/A/1/datasetView.do)

| 코드 | 호선 | 공식 역 목록 행 | 관측 또는 대표 역 |
| --- | --- | ---: | --- |
| 1001 | 수도권 1호선 | 102 | 서울 역별 도착, 수원·천안 일괄 도착 확인. 인천·광명·서동탄은 역 목록에 있음. |
| 1002 | 2호선 | 51 | 시청·까치산 |
| 1003 | 3호선 | 44 | 대화 등 일괄 도착 확인 |
| 1004 | 4호선 | 48 | 서울 역별 도착 확인. 오이도는 역 목록에 있음. |
| 1005 | 5호선 | 56 | 방화·김포공항·마천 |
| 1006 | 6호선 | 39 | 응암순환(상선)·신내 |
| 1007 | 7호선 | 53 | 장암·인천 석남 |
| 1008 | 8호선 | 24 | 별내·모란 |
| 1009 | 9호선 | 38 | 여의도 등 일괄 도착 확인 |
| 1032 | GTX-A | 9 | 운정중앙·킨텍스·대곡·연신내·서울·수서·성남·구성·동탄 |
| 1061 | 중앙선 | 0 | 역별 출력 코드표에만 표기. 현재 별도 운행·응답 미확인. |
| 1063 | 경의중앙선 | 57 | 서울 역별 도착 확인. 왕십리는 역 목록에 있음. |
| 1065 | 공항철도 | 14 | 서울 역별·김포공항 일괄 도착 확인. 청라국제도시는 역 목록에 있음. |
| 1067 | 경춘선 | 25 | 청량리·춘천 |
| 1075 | 수인분당선 | 63 | 시험역 `1075000001`, 인접역1 `1075000002`, 인접역2 `1075000003`. 왕십리·인천도 목록에 있음. 시험역 열차 위치와 역별 양방향 상태 확인, 양수 ETA 미확인. |
| 1077 | 신분당선 | 16 | 신사·판교·광교 |
| 1081 | 경강선 | 12 | 판교·여주 |
| 1092 | 우이신설선 | 13 | 북한산우이·신설동 |
| 1093 | 수도권 전철 서해선 | 21 | 일산~원시. 원시·달미·원종·대곡 일괄 도착 확인. 홍성·서화성은 이 호선의 첨부 역 목록에 없음. |
| 1094 | 신림선 | 11 | 샛강~관악산. 출력 코드 설명에는 누락됐으나 첨부 목록에는 있음. 실시간 도착 미확인. |

상태를 기록하지 않은 역·호선의 실제 도착은 미확인이다. 서울시는 상세 명세에 서울 밖 미제공 예시로 광명·서동탄·춘천을 적고 있다. 세 역 모두 공식 역 목록에는 있고, 이번 직접 호출로는 수원·천안·대화·원시 등 다른 서울 밖 역의 도착 행을 관측했다. 따라서 지역명으로 일괄 차단하거나 목록 포함만으로 지원을 확정하지 않는다. [서울 역별 유의사항과 공식 목록](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do) · [한국철도공사 시간표·노선도](https://info.korail.com/info/contents.do?key=857)

| 서울 역 목록에 없는 노선 | 공개 자료와 현재 판정 |
| --- | --- |
| 인천 1호선·인천 2호선 | 인천교통공사 사이버스테이션과 시간표 공개 자료 확인. 외부 공개 실시간 ETA·열차 위치 API, 인증, HTTPS, 한도 및 이용 조건 미확인. 인천시청처럼 같은 역명으로 다른 호선 행을 받아도 인천 1·2호선 도착으로 간주할 수 없다. [인천교통공사 사이버스테이션](https://www.ictr.or.kr/main/bbs/bbsMsgDetail.do?bcd=report&msg_seq=1986&pgno=52) · [인천 2호선 시간표 예](https://www.data.go.kr/data/15051208/fileData.do) |
| 김포골드라인·의정부경전철·용인 에버라인 | 서울 명세·첨부 목록에 없음. 제3자 제품이 연동 가능한 공개 실시간 ETA API는 미확인. 시간표나 역 정보는 후보를 찾는 참고 자료다. [전국 도시철도 운행정보 표준데이터](https://www.data.go.kr/data/15013206/standard.do) · [용인경전철 공식 사이트](https://www.ever-line.co.kr/) |
| GTX-B·C, 월미바다열차 | 서울 첨부 목록에 없음. 공개 실시간 ETA API 미확인. |

## 3. 부산·대구·광주·대전과 전국 API

아래의 **ETA 미확인**은 공개 공식 자료에서 위젯에 연결할 역별 실시간 도착 API의 명세를 확인하지 못했다는 뜻이다. 해당 API의 요금·한도·증설·인증·HTTPS·상업 이용·캐시·원문 재배포도 모두 미확인이다. 별도 계약을 통한 데이터 공급 가능 여부는 미확인이다.

| 지역 | 확인한 공식 자료 | 실시간 도착 위젯 적용 판단 |
| --- | --- | --- |
| 부산 1~4호선 | 네이버 지도 도움말은 부산 1~4호선 실시간 도착의 제공처로 부산교통공사를 명시한다. 부산교통공사 공공데이터 목록에 있는 열차시각표 조회는 예정 시각이다. 부산시 `15167868`은 운행 상태·이례상황 알림 API로 제목·내용·등록/종료 시각과 노선 정보가 중심이다. [네이버 지도 지원 범위](https://help.naver.com/service/5637/contents/20340?osType=MOBILE) · [부산교통공사 공개 목록](https://data.humetro.busan.kr/homepage/default/page/subLocation.do?menu_no=1001040401) · [부산 도시철도 알림 API](https://www.data.go.kr/data/15167868/openapi.do) | 부산교통공사 원천 데이터가 제휴 서비스에 연동된 점은 확인. 공개 ETA API 미확인. 동해선 광역전철 및 부산김해경전철의 공개 ETA도 미확인. |
| 대구 1~3호선 | 대구교통공사 `15133855`는 역·노선·요일·휴일별 첫차/막차 및 운행 시각표다. 무료 XML 링크형, 포털 이용허락 제한 없음 표기. 공개 호출 한도와 링크 운영기관의 세부 이용 조건은 미확인. [대구교통공사 API](https://www.data.go.kr/data/15133855/openapi.do) · [공식 메타데이터](https://www.data.go.kr/catalog/15133855/openapi.json) | 현재 열차 위치·잔여 ETA 필드 미확인. 대경선의 공개 ETA도 미확인. |
| 광주 | 광주교통공사 운행정보 API 문서는 출발역·도착역 ID, 요일/시각 및 역간 소요시간을 설명한다. 공사 홈페이지에서 열차 위치를 안내한다는 공식 보도자료가 있다. [광주 운행정보 API](https://www.grtc.co.kr/subway/contents/apiRunInfo) · [광주 공공데이터 목록](https://www.grtc.co.kr/subway/contents/openDataList) · [공사 열차 위치 안내 보도자료](https://www.grtc.co.kr/subway/reportBoard/board/22/read/29357?page=13&query=) | 공식 사이트의 표출과 외부 API 이용은 별개다. 외부 공개 ETA·위치 API 미확인. |
| 대전 1호선 | 대전교통공사의 역·방향별 열차시각표 파일 공개. [대전 열차시각표](https://www.data.go.kr/data/15000960/fileData.do) | 공개 ETA·위치 API 미확인. 과거 부산·대전 실시간 위치 API의 현행 공식 제공 및 발급 경로도 미확인. |
| 전국 TAGO | `15098554`는 역 목록·출구·주변시설·시간표 네 가지 조회를 제공한다. 무료, `serviceKey`, JSON/XML, HTTPS 게이트웨이, 포털 개발계정 트래픽 10,000 표기, 활용사례 등록 후 운영 트래픽 증가 신청 가능. 초·월 한도는 미확인. 이용허락 제한 없음 표기 및 중계·원문 재배포 세부 조건 미확인. [공공데이터포털 TAGO 지하철 명세](https://www.data.go.kr/data/15098554/openapi.do) · [TAGO Open API 서비스 목록](https://tago.go.kr/v5/use/openapi.jsp) | 포털의 갱신 주기 표기에 ‘실시간’이 있어도 요청 목록의 `GetSubwaySttnAcctoSchdulList`는 역별 시간표다. 전국 실시간 지하철 ETA API로 사용할 수 없다. |

부산 도시철도 알림 API에는 무료, 개발계정 1,000, 운영 증설 신청, 이용허락 제한 없음이 표시된다. 해당 조건을 부산 도착 ETA에 적용할 근거는 없다. 네이버·카카오의 지도 앱 화면이나 ODsay의 광역 노선 목록도 제3자 위젯의 ETA 제공 계약을 증명하지 않는다. [부산 알림 API](https://www.data.go.kr/data/15167868/openapi.do) · [카카오맵 실시간 위치 공식 발표](https://www.kakaocorp.com/page/detail/11586) · [ODsay 제공 데이터](https://www.odsay.co.kr/tech/api)

## 4. 베타에 필요한 키와 이용 조건

- **인증·요금.** 서울 열린데이터광장은 무료 이용을 안내한다. 회원 로그인 후 일반 키와 구분된 **실시간 지하철 인증키**를 신청한다. 기본 일 1,000회, 회당 최대 1,000건을 공통 안내한다. 초·월 한도, 초기화 시각, 세 엔드포인트의 집계 범위는 미확인이다. 활용사례에 앱과 인증키를 등록하고 심사 승인되면 일 제한 해제 안내가 있다. 이번 베타 판단에는 기본 키 발급과 정상 응답만 필요하다. [무료 이용 안내](https://data.seoul.go.kr/etc/openInfo.do) · [인증키 안내](https://data.seoul.go.kr/together/mypage/actkeyMain.do) · [증설 FAQ](https://data.seoul.go.kr/together/notice/faqList.do)
- **표시·캐시·재배포.** 서울 상세 페이지 세 곳은 이용허락 제한 없음으로 표시한다. 역별 도착 카탈로그에는 자유이용 불가가 별도로 표시되고, 서울 T Data 열차 위치 안내에는 공공누리 제1유형이 표시된다. 제1유형 적용 자료는 출처 표시 조건으로 상업 이용·공유·변경이 가능하다. 세 API 응답에 적용되는 조건, 서버 단기 캐시와 장기 보관 권한, 유료 위젯의 가공 표시와 원문 재배포 범위는 서울시 담당부서 `02-2133-4969`의 답변을 받기 전까지 미확인이다. 베타에는 필요한 도착 필드만 표시하고 원문 덤프 공유나 장기 수집은 범위에서 제외한다. [역별 도착 카탈로그](https://data.seoul.go.kr/dataList/catalogView.do?currentPageNo=1&infId=OA-12764&srvType=A) · [서울 이용약관](https://data.seoul.go.kr/etc/accessTerms.do) · [서울 T Data 위치 라이선스](https://t-data.seoul.go.kr/dataprovide/trafficdataviewopenapi.do?data_id=10354) · [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do)

## 5. 시험역 베타 표시 규칙과 통과 기준

1. **지하철은 원천 정거장·상태를 표시한다.** `고색행 · 2정거장 전 · 15:57 기준`, `왕십리행 · 전역 도착 · 15:57 기준`처럼 행선과 `recptnDt`를 붙인다. `arvlCd=5`는 전역 도착, `99`는 운행 중이다. 정거장 수는 원천 메시지에서 확인한다. 대상역 `진입`과 `도착`은 원천 상태가 명시될 때만 표시한다. `barvlDt` 값과 관계없이 지하철 표시 단위는 정거장 또는 상태로 유지한다. [역별 도착 출력 코드](https://data.seoul.go.kr/dataList/OA-12764/F/1/datasetView.do)
2. **방면별 다음 열차**는 역 ID·호선·방면을 먼저 필터링한 뒤 원천 열차 순번을 확인한다. 순번·상태를 해석할 수 없으면 그 방향의 상태를 `도착정보 없음`으로 표시한다. 너무 오래된 응답은 `갱신 필요`로, 실패는 `갱신 실패`로 표시한다.
3. **베타 통과**는 출퇴근 시간대에 상·하행 각각 두 편성이 접근할 때 남은 정거장·운행 상태·행선이 승강장 안내와 일치하는지 재확인하는 것으로 제안한다. 통합 홈 위젯은 시험정류장 시험노선번의 분 단위 예측과 시험역의 정거장·상태가 각각 기준 시각과 함께 표시되는지 확인한다.
