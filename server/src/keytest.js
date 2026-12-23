// 실제 키 시험용 Worker. 세 제공처를 한 번씩 호출해 성공 여부와 요약만 돌려준다.
// 키는 secret(DATA_GO_KR_KEY, SEOUL_SUBWAY_KEY)에서 읽고, 응답에는 절대 넣지 않는다.
// 접근은 secret TEST_TOKEN과 같은 ?t= 값이 있을 때만 허용한다.

const PROVIDERS = {
  gbis: (env) => ({
    url:
      "https://apis.data.go.kr/6410000/busarrivalservice/v2/getBusArrivalItemv2" +
      `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}` +
      "&stationId=000000002&routeId=000000009&staOrder=38&format=json", // 키 확인용. 실제 정류소·노선 ID로 바꿔 쓴다
    summarize: (j) => {
      const h = j?.response?.msgHeader;
      const it = j?.response?.msgBody?.busArrivalItem;
      return {
        resultCode: h?.resultCode,
        resultMessage: h?.resultMessage,
        queryTime: h?.queryTime,
        routeName: it?.routeName,
        predictTimeSec1: it?.predictTimeSec1,
        locationNo1: it?.locationNo1,
      };
    },
  }),
  seoulBus: (env) => ({
    url:
      "http://ws.bus.go.kr/api/rest/arrive/getArrInfoByRoute" +
      `?serviceKey=${encodeURIComponent(env.DATA_GO_KR_KEY)}` +
      "&stId=108000378&busRouteId=100100029&ord=13&resultType=json",
    summarize: (j) => {
      const it = j?.msgBody?.itemList?.[0];
      return {
        headerCd: j?.msgHeader?.headerCd,
        headerMsg: j?.msgHeader?.headerMsg,
        error: j?.message,
        stNm: it?.stNm,
        rtNm: it?.rtNm,
        mkTm: it?.mkTm,
        arrmsg1: it?.arrmsg1,
      };
    },
  }),
  seoulSubway: (env) => ({
    url:
      `http://swopenAPI.seoul.go.kr/api/subway/${encodeURIComponent(env.SEOUL_SUBWAY_KEY)}` +
      `/json/realtimeStationArrival/0/5/${encodeURIComponent("서울")}`,
    summarize: (j) => ({
      code: j?.errorMessage?.code ?? j?.code,
      message: j?.errorMessage?.message ?? j?.message,
      count: j?.realtimeArrivalList?.length,
      first: j?.realtimeArrivalList?.[0]
        ? {
            trainLineNm: j.realtimeArrivalList[0].trainLineNm,
            arvlMsg2: j.realtimeArrivalList[0].arvlMsg2,
            recptnDt: j.realtimeArrivalList[0].recptnDt,
          }
        : null,
    }),
  }),
};

function scrub(text, env) {
  let out = text;
  for (const k of [env.DATA_GO_KR_KEY, env.SEOUL_SUBWAY_KEY]) {
    if (k) out = out.split(k).join("***").split(encodeURIComponent(k)).join("***");
  }
  return out;
}

async function probe(name, env) {
  const { url, summarize } = PROVIDERS[name](env);
  const started = Date.now();
  try {
    const res = await fetch(url, { headers: { Accept: "application/json" } });
    const text = await res.text();
    let summary;
    try {
      summary = summarize(JSON.parse(text));
    } catch {
      summary = { nonJsonBody: scrub(text.slice(0, 300), env) };
    }
    return { name, httpStatus: res.status, ms: Date.now() - started, summary };
  } catch (e) {
    return { name, fetchError: scrub(String(e), env), ms: Date.now() - started };
  }
}

export const keytest = {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (!env.TEST_TOKEN || url.searchParams.get("t") !== env.TEST_TOKEN) {
      return new Response("forbidden", { status: 403 });
    }
    const results = await Promise.all(Object.keys(PROVIDERS).map((n) => probe(n, env)));
    return Response.json({
      colo: request.cf?.colo,
      at: new Date().toISOString(),
      results,
    });
  },
};
