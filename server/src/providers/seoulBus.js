// 서울 버스: 정류소 고유번호(arsId) 단위 도착(getStationByUid) 1회 호출 → 노선별로 정리.
// 이 응답에는 생성 시각(mkTm)이 없어 기준 시각은 서버 조회 시각을 쓴다.
import { fetchJson, nowKstIso, toInt } from "../util.js";

const NO_BUS = new Set(["출발대기", "운행종료", "회차대기"]);

export const seoulBus = {
  name: "seoul_bus",

  validate(item) {
    if (!/^\d{5}$/.test(String(item.arsId))) return "arsId";
    if (!/^\d{6,12}$/.test(String(item.busRouteId))) return "busRouteId";
    if (item.staOrd != null && !/^\d{1,4}$/.test(String(item.staOrd))) return "staOrd";
    return null;
  },
  cacheKey: (item) => `seoul_bus/${item.arsId}`,

  async fetchStation(item, env) {
    const url =
      "http://ws.bus.go.kr/api/rest/stationinfo/getStationByUid" +
      `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}&arsId=${item.arsId}&resultType=json`;
    const r = await fetchJson(url, env);
    if (!r.ok) return { ok: false, reason: r.reason };
    const j = r.json;
    if (j?.error || !j?.msgHeader) return { ok: false, reason: j?.message ?? `http ${r.status}` };

    const basisTime = nowKstIso();
    const cd = String(j.msgHeader.headerCd);
    if (cd === "4") return { ok: true, basisTime, basisSource: "server", routes: [] };
    if (cd !== "0") return { ok: false, reason: `headerCd ${cd} ${j.msgHeader.headerMsg}` };

    const rawList = j.msgBody?.itemList ?? [];
    const list = Array.isArray(rawList) ? rawList : typeof rawList === "object" ? [rawList] : [];
    const routes = list.map((x) => ({
      busRouteId: String(x.busRouteId),
      staOrd: toInt(x.staOrd),
      routeName: x.rtNm,
      direction: x.adirection,
      nextStop: x.nxtStn,
      arrivals: [1, 2]
        .map((i) => {
          const msg = String(x[`arrmsg${i}`] ?? "").trim();
          if (!msg || NO_BUS.has(msg)) return null;
          const stops = /\[(\d+)번째 전\]/.exec(msg);
          const sec = toInt(x[`traTime${i}`]);
          // `곧 도착`이나 시간 값이 없는 문구는 숫자 ETA로 만들지 않고 상태로 넘긴다(0분 표시 방지).
          if (msg === "곧 도착" || sec == null || sec <= 0) {
            return { kind: "status", message: msg, stopsAway: stops ? Number(stops[1]) : null };
          }
          return { kind: "time", seconds: sec, stopsAway: stops ? Number(stops[1]) : null, message: msg };
        })
        .filter(Boolean),
      status: String(x.arrmsg1 ?? "").trim(),
    }));
    return { ok: true, basisTime, basisSource: "server", routes };
  },

  pick(station, item) {
    const r = station.routes.find(
      (x) => x.busRouteId === String(item.busRouteId) && (item.staOrd == null || x.staOrd === Number(item.staOrd)),
    );
    if (!r) return { arrivals: [] };
    // 접근 차량이 없을 때 대기·종료 사유를 note로 전달한다.
    return { arrivals: r.arrivals, note: r.arrivals.length ? null : r.status || null };
  },
};
