// 공통 도우미: KST 시각 변환, 재시도 fetch, 키 가리기.

/** "2026-12-02 12:25:18(.0)" (KST) → ISO 문자열(+09:00). 형식이 다르면 null. */
export function kstToIso(s) {
  const m = /^(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2}:\d{2})/.exec(String(s ?? "").trim());
  return m ? `${m[1]}T${m[2]}+09:00` : null;
}

/** 현재 시각을 KST ISO 문자열로. */
export function nowKstIso() {
  const d = new Date(Date.now() + 9 * 3600 * 1000);
  return d.toISOString().slice(0, 19) + "+09:00";
}

export function scrub(text, env) {
  let out = String(text);
  for (const k of [env.DATA_GO_KR_KEY, env.SEOUL_SUBWAY_KEY]) {
    if (k) out = out.split(k).join("***").split(encodeURIComponent(k)).join("***");
  }
  return out;
}

/**
 * JSON GET. 네트워크 오류·5xx·시간 초과면 1회 재시도한다.
 * 대기 3초 × 최대 2회 = 약 6초. 앱 대기(15초)보다 항상 먼저 끝나야 행별 실패로 처리된다.
 * 실패하면 { ok:false, reason } (키는 가린다).
 */
export async function fetchJson(url, env, { timeoutMs = 3000 } = {}) {
  let last = "unknown";
  for (let attempt = 0; attempt < 2; attempt++) {
    try {
      const res = await fetch(url, {
        headers: { Accept: "application/json" },
        signal: AbortSignal.timeout(timeoutMs),
      });
      const text = await res.text();
      if (res.status >= 500) {
        last = `http ${res.status}`;
        continue;
      }
      try {
        return { ok: true, status: res.status, json: JSON.parse(text) };
      } catch {
        return { ok: false, reason: `non-json http ${res.status}: ${scrub(text.slice(0, 120), env)}` };
      }
    } catch (e) {
      last = scrub(String(e), env);
    }
  }
  return { ok: false, reason: last };
}

export function toInt(v) {
  const n = Number.parseInt(String(v ?? "").trim(), 10);
  return Number.isFinite(n) ? n : null;
}
