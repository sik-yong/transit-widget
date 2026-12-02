// 경기버스 GBIS: 정류소 단위 도착 목록(getBusArrivalListv2) 1회 호출 → 노선별로 정리.
import { fetchJson, kstToIso, toInt } from "../util.js";

export const gbis = {
  name: "gbis",

  /** 요청 항목 검증. 통과하면 캐시 키(정류소 단위)를 돌려준다. */
  validate(item) {
    if (!/^\d{6,12}$/.test(String(item.stationId))) return "stationId";
    if (!/^\d{6,12}$/.test(String(item.routeId))) return "routeId";
    if (item.staOrder != null && !/^\d{1,4}$/.test(String(item.staOrder))) return "staOrder";
    return null;
  },
  cacheKey: (item) => `gbis/${item.stationId}`,

  async fetchStation(item, env) {
    const url =
      "https://apis.data.go.kr/6410000/busarrivalservice/v2/getBusArrivalListv2" +
      `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}&stationId=${item.stationId}&format=json`;
    const r = await fetchJson(url, env);
    if (!r.ok) return { ok: false, reason: r.reason };

    const resp = r.json?.response;
    const header = resp?.msgHeader;
    if (!header) {
      const auth = r.json?.OpenAPI_ServiceResponse?.cmmMsgHeader;
      return { ok: false, reason: auth?.returnAuthMsg ?? `http ${r.status}` };
    }
    const basisTime = kstToIso(header.queryTime);
    // resultCode 4 = 결과 없음(운행 없음 등)으로 정상 빈 응답
    if (header.resultCode === 4) return { ok: true, basisTime, routes: [] };
    if (header.resultCode !== 0) return { ok: false, reason: `resultCode ${header.resultCode} ${header.resultMessage}` };

    let list = resp?.msgBody?.busArrivalList ?? [];
    if (!Array.isArray(list)) list = typeof list === "object" ? [list] : [];
    const routes = list.map((x) => ({
      routeId: String(x.routeId),
      staOrder: toInt(x.staOrder),
      routeName: x.routeName,
      arrivals: [1, 2]
        .map((i) => ({
          seconds: toInt(x[`predictTimeSec${i}`]) ?? (toInt(x[`predictTime${i}`]) != null ? toInt(x[`predictTime${i}`]) * 60 : null),
          stopsAway: toInt(x[`locationNo${i}`]),
          remainSeats: toInt(x[`remainSeatCnt${i}`]),
        }))
        .filter((a) => a.seconds != null),
    }));
    return { ok: true, basisTime, routes };
  },

  /** 정류소 데이터에서 요청한 노선(·순번)만 고른다. */
  pick(station, item) {
    const r = station.routes.find(
      (x) => x.routeId === String(item.routeId) && (item.staOrder == null || x.staOrder === Number(item.staOrder)),
    );
    return { arrivals: r ? r.arrivals.map((a) => ({ kind: "time", ...a })) : [] };
  },
};
