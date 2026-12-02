// 서울 실시간 지하철: 역 이름 단위 도착(realtimeStationArrival) 1회 호출 → 호선·상하행으로 고른다.
// 표시는 분이 아니라 정거장 단위(barvlDt가 0으로 오는 경우가 있음).
import { fetchJson, kstToIso, toInt } from "../util.js";

// arvlCd: 0 진입, 1 도착, 2 출발, 3 전역출발, 4 전역진입, 5 전역도착, 99 운행중
const STATE = { 0: "entering", 1: "arrived", 2: "departed", 3: "prev_departed", 4: "prev_entering", 5: "prev_arrived", 99: "running" };

export const seoulSubway = {
  name: "seoul_subway",
  perArrivalBasis: true,

  validate(item) {
    if (!/^[가-힣0-9A-Za-z.()·]{1,20}$/.test(String(item.station))) return "station";
    if (!/^\d{4}$/.test(String(item.subwayId))) return "subwayId";
    if (!["상행", "하행", "내선", "외선"].includes(item.updnLine)) return "updnLine";
    return null;
  },
  cacheKey: (item) => `seoul_subway/${item.station}`,

  async fetchStation(item, env) {
    const url =
      `http://swopenAPI.seoul.go.kr/api/subway/${encodeURIComponent(env.SEOUL_SUBWAY_KEY)}` +
      `/json/realtimeStationArrival/0/30/${encodeURIComponent(item.station)}`;
    const r = await fetchJson(url, env);
    if (!r.ok) return { ok: false, reason: r.reason };
    const j = r.json;
    const code = j?.errorMessage?.code ?? j?.code;
    // INFO-200 = 해당하는 데이터 없음 → 정상 빈 응답
    if (code === "INFO-200") return { ok: true, basisTime: null, trains: [] };
    if (code !== "INFO-000") return { ok: false, reason: `${code} ${j?.errorMessage?.message ?? j?.message ?? ""}`.trim() };

    const raw = j.realtimeArrivalList ?? [];
    const trains = (Array.isArray(raw) ? raw : []).map((x) => {
      const arvlCd = toInt(x.arvlCd);
      // ordkey: 상하행(1) + 순번(1) + 남은 정거장 수(3) + 행선지 + 급행(1)
      const ordDigits = String(x.ordkey ?? "").slice(2, 5);
      const fromOrd = /^\d{3}$/.test(ordDigits) ? Number(ordDigits) : null;
      const atStation = arvlCd === 0 || arvlCd === 1;
      return {
        subwayId: String(x.subwayId),
        updnLine: x.updnLine,
        destination: x.bstatnNm,
        lineLabel: x.trainLineNm,
        stopsAway: atStation ? 0 : fromOrd,
        state: STATE[arvlCd] ?? "unknown",
        message: x.arvlMsg2,
        express: x.btrainSttus,
        lastTrain: x.lstcarAt === "1",
        basisTime: kstToIso(x.recptnDt),
      };
    });
    const times = trains.map((t) => t.basisTime).filter(Boolean).sort();
    return { ok: true, basisTime: times[times.length - 1] ?? null, trains };
  },

  pick(station, item) {
    // 이 역을 이미 출발한 열차(arvlCd=2)는 다음 열차 후보에서 뺀다.
    const arrivals = station.trains
      .filter((t) => t.subwayId === String(item.subwayId) && t.updnLine === item.updnLine && t.state !== "departed")
      .sort((a, b) => (a.stopsAway ?? 99) - (b.stopsAway ?? 99))
      .slice(0, 2)
      .map((t) => ({ kind: "stops", ...t }));
    return { arrivals };
  },
};
