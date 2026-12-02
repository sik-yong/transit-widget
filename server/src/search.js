// 검색 API: 즐겨찾기 등록용. 결과는 데이터센터 캐시에 오래 둔다(정류소·노선 정보는 자주 안 바뀜).
//   GET /v1/search/bus?q=        경기·서울 정류소 이름 검색
//   GET /v1/bus/routes?provider=gbis&stationId=  | provider=seoul_bus&arsId=   정류소 경유 노선·방면
//   GET /v1/search/subway?q=     지하철역 검색(실시간 도착을 제공하는 호선만)
//   GET /v1/subway/directions?station=&subwayId=  역·호선의 방향(상행/하행) 선택지
import { fetchJson, toInt } from "./util.js";
import { seoulSubway } from "./providers/seoulSubway.js";

// 역 정보 검색 API의 호선 이름 → 실시간 도착 API subwayId. 여기 없는 호선은 실시간 도착 미제공.
const LINE_TO_SUBWAY_ID = {
  "01호선": "1001", "02호선": "1002", "03호선": "1003", "04호선": "1004", "05호선": "1005",
  "06호선": "1006", "07호선": "1007", "08호선": "1008", "09호선": "1009",
  경의선: "1063", 공항철도: "1065", 경춘선: "1067", 수인분당선: "1075", 신분당선: "1077",
  경강선: "1081", 우이신설경전철: "1092", 서해선: "1093", 신림선: "1094", "GTX-A": "1032",
};
const LINE_LABEL = {
  "1001": "1호선", "1002": "2호선", "1003": "3호선", "1004": "4호선", "1005": "5호선",
  "1006": "6호선", "1007": "7호선", "1008": "8호선", "1009": "9호선", "1063": "경의중앙",
  "1065": "공항철도", "1067": "경춘", "1075": "수인분당", "1077": "신분당", "1081": "경강",
  "1092": "우이신설", "1093": "서해", "1094": "신림", "1032": "GTX-A",
};

// 역 정보 검색 API의 역명과 실시간 도착 API의 조회 역명이 다른 경우 (2026-12-02 실측)
function realtimeName(station, subwayId) {
  if (station === "서울역" && subwayId !== "1032") return "서울";
  if (station === "서울" && subwayId === "1032") return "서울역";
  return station;
}

/**
 * 경계 정류소는 경기·서울 검색에 모두 나온다. 같은 정류소 번호면 하나만 남긴다.
 * 서울 지역 정류소는 서울 버스 데이터를, 그 외는 경기(GBIS) 데이터를 쓴다(등록 후 제공처 고정).
 */
function dedupeStops(gbisItems, seoulItems) {
  const seoulCodes = new Set(seoulItems.map((x) => x.code));
  const gbisNonSeoulCodes = new Set(gbisItems.filter((x) => x.region !== "서울").map((x) => x.code));
  return [
    ...gbisItems.filter((x) => !(x.region === "서울" && seoulCodes.has(x.code))),
    ...seoulItems.filter((x) => !gbisNonSeoulCodes.has(x.code)),
  ];
}

const Q_RE = /^[가-힣0-9A-Za-z.()·\- ]{1,20}$/;

async function cached(key, ttlSec, ctx, producer) {
  const url = `https://cache.transit-widget.internal/search/${encodeURIComponent(key)}`;
  try {
    const hit = await caches.default.match(url);
    if (hit) return await hit.json();
  } catch {
    // 캐시 실패는 무시
  }
  const value = await producer();
  // 일부 실패(partial) 결과는 캐시하지 않는다. 일시 장애가 1시간 동안 남지 않게.
  if (value.ok && !value.partial) {
    ctx.waitUntil(
      caches.default.put(
        url,
        new Response(JSON.stringify(value), {
          headers: { "Content-Type": "application/json", "Cache-Control": `max-age=${ttlSec}` },
        }),
      ),
    );
  }
  return value;
}

function asList(v) {
  if (Array.isArray(v)) return v;
  return v && typeof v === "object" ? [v] : [];
}

async function searchGbisStops(q, env) {
  const r = await fetchJson(
    "https://apis.data.go.kr/6410000/busstationservice/v2/getBusStationListv2" +
      `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}&keyword=${encodeURIComponent(q)}&format=json`,
    env,
  );
  const h = r.json?.response?.msgHeader;
  if (!r.ok || !h) return { ok: false, items: [] };
  if (h.resultCode === 4) return { ok: true, items: [] };
  if (h.resultCode !== 0) return { ok: false, items: [] };
  return {
    ok: true,
    items: asList(r.json.response.msgBody?.busStationList).map((x) => ({
      provider: "gbis",
      stationId: String(x.stationId),
      name: x.stationName,
      code: String(x.mobileNo ?? "").trim() || null,
      region: x.regionName ?? "경기",
    })),
  };
}

async function searchSeoulStops(q, env) {
  const r = await fetchJson(
    "http://ws.bus.go.kr/api/rest/stationinfo/getStationByName" +
      `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}&stSrch=${encodeURIComponent(q)}&resultType=json`,
    env,
  );
  const cd = String(r.json?.msgHeader?.headerCd ?? "");
  if (!r.ok || !cd) return { ok: false, items: [] };
  if (cd === "4") return { ok: true, items: [] };
  if (cd !== "0") return { ok: false, items: [] };
  return {
    ok: true,
    items: asList(r.json.msgBody?.itemList)
      // 고유번호(arsId)가 없는 정류소는 도착 조회가 안 되므로 뺀다.
      .filter((x) => /^\d{5}$/.test(String(x.arsId)))
      .map((x) => ({ provider: "seoul_bus", arsId: String(x.arsId), name: x.stNm, code: String(x.arsId), region: "서울" })),
  };
}

async function busRoutes(params, env) {
  const provider = params.get("provider");
  if (provider === "gbis") {
    const stationId = params.get("stationId") ?? "";
    if (!/^\d{6,12}$/.test(stationId)) return { ok: false, error: "stationId" };
    const r = await fetchJson(
      "https://apis.data.go.kr/6410000/busstationservice/v2/getBusStationViaRouteListv2" +
        `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}&stationId=${stationId}&format=json`,
      env,
    );
    const h = r.json?.response?.msgHeader;
    if (!r.ok || !h || (h.resultCode !== 0 && h.resultCode !== 4)) return { ok: false, error: "upstream" };
    return {
      ok: true,
      items: asList(r.json.response.msgBody?.busRouteList).map((x) => ({
        provider: "gbis",
        stationId,
        routeId: String(x.routeId),
        routeName: String(x.routeName),
        routeType: String(x.routeTypeCd ?? ""),
        routeTypeName: x.routeTypeName ?? null,
        staOrder: toInt(x.staOrder),
        // GBIS 경유 노선 목록에는 다음 정류소가 없어 종점 방향으로 안내한다.
        direction: x.routeDestName ? `${String(x.routeDestName).replace(/\((중|경유)\)$/, "")}행` : null,
      })),
    };
  }
  if (provider === "seoul_bus") {
    const arsId = params.get("arsId") ?? "";
    if (!/^\d{5}$/.test(arsId)) return { ok: false, error: "arsId" };
    const r = await fetchJson(
      "http://ws.bus.go.kr/api/rest/stationinfo/getStationByUid" +
        `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}&arsId=${arsId}&resultType=json`,
      env,
    );
    const cd = String(r.json?.msgHeader?.headerCd ?? "");
    if (!r.ok || (cd !== "0" && cd !== "4")) return { ok: false, error: "upstream" };
    return {
      ok: true,
      items: asList(r.json.msgBody?.itemList).map((x) => ({
        provider: "seoul_bus",
        arsId,
        busRouteId: String(x.busRouteId),
        routeName: x.rtNm,
        routeType: String(x.routeType ?? ""),
        staOrd: toInt(x.staOrd),
        direction: x.nxtStn ? `${x.nxtStn} 방면` : x.adirection ? `${x.adirection}행` : null,
      })),
    };
  }
  return { ok: false, error: "provider" };
}

async function subwayStations(env) {
  const r = await fetchJson(
    `http://openapi.seoul.go.kr:8088/${encodeURIComponent(env.SEOUL_SUBWAY_KEY)}/json/SearchInfoBySubwayNameService/1/1000/`,
    env,
    { timeoutMs: 8000 },
  );
  const rows = r.json?.SearchInfoBySubwayNameService?.row;
  if (!r.ok || !Array.isArray(rows)) return { ok: false, rows: [] };
  return {
    ok: true,
    rows: rows
      .filter((x) => LINE_TO_SUBWAY_ID[x.LINE_NUM])
      .map((x) => {
        const subwayId = LINE_TO_SUBWAY_ID[x.LINE_NUM];
        // name: 화면 표시용, station: 실시간 도착 조회용
        return { name: x.STATION_NM, station: realtimeName(x.STATION_NM, subwayId), subwayId, line: LINE_LABEL[subwayId] };
      }),
  };
}

async function subwayDirections(params, env, ctx) {
  const item = { station: params.get("station") ?? "", subwayId: params.get("subwayId") ?? "", updnLine: "상행" };
  if (seoulSubway.validate(item)) return { ok: false, error: "invalid" };
  // 2호선은 내선/외선, 나머지는 상행/하행. 실시간 열차가 있으면 "○○방면"을 붙인다.
  const base = item.subwayId === "1002" ? ["내선", "외선"] : ["상행", "하행"];
  let trains = [];
  try {
    // 도착 조회와 같은 30초 캐시를 쓴다(방향 선택마다 공공 API를 부르지 않도록).
    const st = await cached(`subwayDir/${item.station}`, 30, ctx, () => seoulSubway.fetchStation(item, env));
    if (st.ok) trains = st.trains.filter((t) => t.subwayId === item.subwayId);
  } catch {
    // 방향 안내만 없을 뿐 선택은 가능하다.
  }
  return {
    ok: true,
    items: base.map((updnLine) => {
      const t = trains.find((x) => x.updnLine === updnLine && x.lineLabel);
      const towards = t ? String(t.lineLabel).split(" - ")[1] ?? null : null;
      return { updnLine, label: towards ? `${updnLine} · ${towards}` : updnLine };
    }),
  };
}

/** GBIS 노선의 정류장 순서표 (getBusRouteStationListv2). */
async function gbisRouteStations(routeId, env) {
  const r = await fetchJson(
    "https://apis.data.go.kr/6410000/busrouteservice/v2/getBusRouteStationListv2" +
      `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}&routeId=${routeId}&format=json`,
    env,
  );
  const h = r.json?.response?.msgHeader;
  if (!r.ok || !h || h.resultCode !== 0) return { ok: false, items: [] };
  return {
    ok: true,
    items: asList(r.json.response.msgBody?.busRouteStationList).map((x) => ({
      stationId: String(x.stationId),
      stationSeq: toInt(x.stationSeq),
      stationName: x.stationName,
    })),
  };
}

/**
 * 정류장 목록에서 방향을 미리 알 수 있게 "다음 정류장"과 지나는 노선을 붙인다.
 * - 서울: 경유 노선 목록의 노선별 다음 정류장(nxtStn) 중 가장 많은 것
 * - 경기: 경유 노선 하나의 정류장 순서표에서 이 정류장 바로 다음 칸
 */
async function stopDetails(stop, env, ctx) {
  const isGbis = stop.provider === "gbis";
  const params = new URLSearchParams(isGbis ? { provider: "gbis", stationId: stop.stationId } : { provider: "seoul_bus", arsId: stop.arsId });
  const routes = await cached(`routes/${stop.provider}/${isGbis ? stop.stationId : stop.arsId}`, 6 * 3600, ctx, () => busRoutes(params, env));
  if (!routes.ok) return {};
  const names = routes.items.map((r) => String(r.routeName));
  let nextStop = null;
  if (!isGbis) {
    const counts = new Map();
    for (const r of routes.items) {
      const m = /^(.+) 방면$/.exec(r.direction ?? "");
      if (m) counts.set(m[1], (counts.get(m[1]) ?? 0) + 1);
    }
    nextStop = [...counts.entries()].sort((a, b) => b[1] - a[1])[0]?.[0] ?? null;
  } else {
    // 외부 호출 수 제한(무료 플랜 요청당 50회) 때문에 노선 하나만 시도한다.
    for (const r of routes.items.slice(0, 1)) {
      const list = await cached(`routeStations/gbis/${r.routeId}`, 24 * 3600, ctx, () => gbisRouteStations(r.routeId, env));
      if (!list.ok) continue;
      const i = list.items.findIndex((x) => x.stationId === stop.stationId && (r.staOrder == null || x.stationSeq === r.staOrder));
      if (i >= 0 && list.items[i + 1]) {
        nextStop = list.items[i + 1].stationName;
        break;
      }
    }
  }
  return { nextStop, routeNames: names.slice(0, 4), routeCount: names.length };
}

export async function handleSearch(url, env, ctx) {
  const p = url.searchParams;
  const json = (body, status = 200) => Response.json(body, { status });

  if (url.pathname === "/v1/search/bus") {
    const q = (p.get("q") ?? "").trim();
    if (!Q_RE.test(q)) return json({ error: "q" }, 400);
    const res = await cached(`bus/v3/${q}`, 3600, ctx, async () => {
      const [g, s] = await Promise.all([searchGbisStops(q, env), searchSeoulStops(q, env)]);
      const items = dedupeStops(g.items, s.items).slice(0, 60);
      // 앞쪽 10개 정류장에만 방향 정보를 붙인다. 최악의 외부 호출 약 22회(재시도 포함 약 44회)로
      // 무료 플랜 요청당 50회 한도 안에 둔다. 실패해도 검색 결과는 그대로 준다.
      const details = await Promise.all(items.slice(0, 10).map((it) => stopDetails(it, env, ctx).catch(() => ({}))));
      details.forEach((d, i) => Object.assign(items[i], d));
      return { ok: g.ok || s.ok, partial: !(g.ok && s.ok), items };
    });
    return res.ok ? json(res) : json({ error: "upstream" }, 502);
  }

  if (url.pathname === "/v1/bus/routes") {
    const key = `routes/${p.get("provider")}/${p.get("stationId") ?? p.get("arsId")}`;
    const res = await cached(key, 6 * 3600, ctx, () => busRoutes(p, env));
    return res.ok ? json(res) : json({ error: res.error }, res.error === "upstream" ? 502 : 400);
  }

  if (url.pathname === "/v1/search/subway") {
    const q = (p.get("q") ?? "").trim().replace(/역$/, "");
    if (!Q_RE.test(q)) return json({ error: "q" }, 400);
    const all = await cached("subway/stations/v2", 24 * 3600, ctx, () => subwayStations(env));
    if (!all.ok) return json({ error: "upstream" }, 502);
    const items = all.rows
      .filter((r) => r.name.includes(q))
      .sort((a, b) => (a.name === q ? -1 : 0) - (b.name === q ? -1 : 0) || a.name.localeCompare(b.name, "ko"))
      .slice(0, 40);
    return json({ ok: true, items });
  }

  if (url.pathname === "/v1/subway/directions") {
    const res = await subwayDirections(p, env, ctx);
    return res.ok ? json(res) : json({ error: res.error }, 400);
  }

  return null;
}
