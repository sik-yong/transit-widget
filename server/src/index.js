// 출퇴근 위젯 서버 (Cloudflare Workers 무료 플랜).
//   POST /v1/arrivals   즐겨찾기 최대 4개의 도착 정보 (항목에 routes가 있으면 같은 정류소 노선 묶음)
//   GET  /v1/search/bus, /v1/bus/routes, /v1/search/subway, /v1/subway/directions (search.js)
//   GET  /debug/keytest 실제 키 시험 (TEST_TOKEN 필요)
// 공공 API 키는 secret에만 두고 응답·로그에 넣지 않는다.
import { gbis } from "./providers/gbis.js";
import { seoulBus } from "./providers/seoulBus.js";
import { seoulSubway } from "./providers/seoulSubway.js";
import { keytest } from "./keytest.js";
import { handleSearch } from "./search.js";
import { nowKstIso, scrub } from "./util.js";

const PROVIDERS = { gbis, seoul_bus: seoulBus, seoul_subway: seoulSubway };
const MAX_ITEMS = 4;
const MAX_ROUTES = 10; // 묶음 즐겨찾기 1개에 담을 수 있는 노선 수
const CACHE_TTL_SEC = 30;
const EMPTY_TTL_SEC = 15;

/**
 * 정류소·역 단위 캐시(Workers Cache API, 데이터센터별).
 * 캐시 적중이어도 basisTime은 원천 기준 시각 그대로라 데이터 나이가 초기화되지 않는다.
 * 실패 응답은 캐시하지 않는다.
 */
async function loadStation(provider, item, env, ctx, stats) {
  const key = provider.cacheKey(item);
  const cacheUrl = `https://cache.transit-widget.internal/${encodeURIComponent(key)}`;
  const cache = caches.default;
  try {
    const hit = await cache.match(cacheUrl);
    if (hit) {
      stats.cacheHits++;
      return { ...(await hit.json()), cache: "hit" };
    }
  } catch {
    // 캐시 읽기 실패는 미스로 본다.
  }
  stats.cacheMisses++;
  let data;
  try {
    data = await provider.fetchStation(item, env);
  } catch (e) {
    // 원천 응답 형식이 예상과 다르면 이 정류소·역만 실패로 처리하고 캐시하지 않는다.
    return { ok: false, reason: `bad_upstream_shape: ${String(e).slice(0, 80)}`, cache: "miss" };
  }
  if (data.ok) {
    // 정류소·역 전체에 접근 차량·열차가 하나도 없으면 빈 응답 TTL(15초)
    const units = data.routes ?? data.trains ?? [];
    const empty = units.length === 0 || (data.routes && units.every((r) => r.arrivals.length === 0));
    const body = JSON.stringify({ ...data, fetchedAt: nowKstIso() });
    const res = new Response(body, {
      headers: { "Content-Type": "application/json", "Cache-Control": `max-age=${empty ? EMPTY_TTL_SEC : CACHE_TTL_SEC}` },
    });
    ctx.waitUntil(cache.put(cacheUrl, res));
    return { ...JSON.parse(body), cache: "miss" };
  }
  return { ...data, cache: "miss" };
}

/** 묶음이면 노선마다 고른 뒤 합쳐 빨리 오는 순으로 정렬한다. routeIndex는 routes 안 순서. */
function pickItem(p, station, it) {
  if (!it.routes) return p.pick(station, it);
  const all = it.routes.flatMap((r, i) => p.pick(station, { ...it, ...r }).arrivals.map((a) => ({ ...a, routeIndex: i })));
  all.sort((a, b) => (a.seconds ?? Infinity) - (b.seconds ?? Infinity));
  return { arrivals: all };
}

async function arrivals(request, env, ctx) {
  let body;
  try {
    body = await request.json();
  } catch {
    return Response.json({ error: "invalid_json" }, { status: 400 });
  }
  const items = body?.items;
  if (!Array.isArray(items) || items.length === 0 || items.length > MAX_ITEMS) {
    return Response.json({ error: "items_1_to_4" }, { status: 400 });
  }
  for (const [i, it] of items.entries()) {
    const p = PROVIDERS[it?.provider];
    if (!p) return Response.json({ error: "unknown_provider", index: i }, { status: 400 });
    // 묶음 즐겨찾기: routes 각 항목(노선 ID·순번)을 같은 정류소 값과 합쳐 검사한다.
    if (it.routes != null && (!Array.isArray(it.routes) || it.routes.length < 1 || it.routes.length > MAX_ROUTES)) {
      return Response.json({ error: "invalid_field", index: i, field: "routes" }, { status: 400 });
    }
    const bad = it.routes ? it.routes.map((r) => p.validate({ ...it, ...r })).find(Boolean) : p.validate(it);
    if (bad) return Response.json({ error: "invalid_field", index: i, field: bad }, { status: 400 });
  }

  // 같은 정류소·역을 가리키는 항목은 한 번만 조회한다.
  const stats = { cacheMisses: 0, cacheHits: 0 };
  const stationLoads = new Map();
  for (const it of items) {
    const p = PROVIDERS[it.provider];
    const k = p.cacheKey(it);
    if (!stationLoads.has(k)) stationLoads.set(k, loadStation(p, it, env, ctx, stats));
  }

  const results = await Promise.all(
    items.map(async (it) => {
      const p = PROVIDERS[it.provider];
      const base = { id: it.id ?? null, provider: it.provider };
      try {
        const station = await stationLoads.get(p.cacheKey(it));
        if (!station.ok) return { ...base, status: "error", reason: scrub(station.reason, env) };
        const { arrivals: list, note } = pickItem(p, station, it);
        // 기준 시각: 항목별 시각이 있는 제공처(지하철 recptnDt)는 표시 열차 중 가장 오래된 값.
        // 표시 열차 중 하나라도 시각이 없으면 다른 방면 시각으로 대체하지 않고 서버 조회 시각을 쓴다.
        let basisTime = station.basisTime;
        let basisSource = station.basisSource ?? "provider";
        if (p.perArrivalBasis) {
          const own = list.map((a) => a.basisTime);
          if (own.length && own.every(Boolean)) {
            basisTime = own.sort()[0];
          } else {
            basisTime = station.fetchedAt ?? null;
            basisSource = "server";
          }
        }
        return {
          ...base,
          status: list.length ? "ok" : "empty",
          note: note ?? null,
          basisTime,
          basisSource,
        fetchedAt: station.fetchedAt ?? null,
          cache: station.cache,
          arrivals: list,
        };
      } catch (e) {
        return { ...base, status: "error", reason: "internal" };
      }
    }),
  );

  return Response.json({ serverTime: new Date().toISOString(), colo: request.cf?.colo, stats, items: results });
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (url.pathname === "/v1/arrivals" && request.method === "POST") return arrivals(request, env, ctx);
    if (url.pathname === "/debug/keytest") return keytest.fetch(request, env);
    if (request.method === "GET" && url.pathname.startsWith("/v1/")) {
      const res = await handleSearch(url, env, ctx);
      if (res) return res;
    }
    return Response.json({ error: "not_found" }, { status: 404 });
  },
};
