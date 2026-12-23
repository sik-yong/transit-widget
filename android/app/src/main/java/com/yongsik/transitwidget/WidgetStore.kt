package com.yongsik.transitwidget

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** 위젯 한 행에 표시할 내용. */
data class Row(
    val badge: String,
    val title: String,
    val sub: String,
    val value: String,
    val color: Int,
    val failed: Boolean,
)

/**
 * 즐겨찾기 1개. request는 서버 /v1/arrivals 항목 그대로.
 * lineKey는 색 띠용("subway:1075", "gbis:30", "seoul_bus:3").
 */
data class Favorite(
    val id: String,
    val title: String,
    val direction: String,
    val lineKey: String,
    val request: JSONObject,
) {
    /** 기본 색 키. 노선 묶음은 특정 노선이 아니므로 정류장 중립색(LineColors가 모르는 키 → 회색). */
    val colorKey: String get() = if (request.has("routes")) "bundle" else lineKey

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("title", title).put("direction", direction)
        .put("lineKey", lineKey).put("request", request)

    companion object {
        fun fromJson(o: JSONObject) = Favorite(
            o.getString("id"), o.getString("title"), o.optString("direction"),
            o.optString("lineKey"), o.getJSONObject("request"),
        )

        fun create(title: String, direction: String, lineKey: String, request: JSONObject) =
            Favorite(UUID.randomUUID().toString(), title, direction, lineKey, request)
    }
}

object WidgetStore {
    const val MAX_FAVORITES = 4

    private const val PREFS = "widget_store"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_REFRESH_COUNT = "refresh_count"
    private const val KEY_LAST_MS = "last_ms"
    private const val KEY_LAST_AT = "last_at"
    private const val KEY_LAST_RESULT = "last_result"
    private const val KEY_BUSY_SINCE = "busy_since"

    private val hhmm = SimpleDateFormat("HH:mm", Locale.KOREA)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ---------- 즐겨찾기 ----------

    fun favorites(ctx: Context): List<Favorite> {
        val raw = prefs(ctx).getString(KEY_FAVORITES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Favorite.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveFavorites(ctx: Context, list: List<Favorite>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs(ctx).edit().putString(KEY_FAVORITES, arr.toString()).commit()
    }

    /** 추가. 최대 4개를 넘거나 같은 항목이 이미 있으면 false. */
    fun addFavorite(ctx: Context, f: Favorite): Boolean {
        val list = favorites(ctx)
        if (list.size >= MAX_FAVORITES) return false
        if (list.any { it.request.toString() == f.request.toString() }) return false
        saveFavorites(ctx, list + f)
        return true
    }

    fun removeFavorite(ctx: Context, id: String) {
        saveFavorites(ctx, favorites(ctx).filterNot { it.id == id })
        clearRow(ctx, id)
    }

    /** 같은 자리(id·순서 유지)에서 내용만 바꾼다. 이전 조회 값은 지워 `갱신 필요`로 돌아간다. 다른 즐겨찾기와 같으면 false. */
    fun replaceFavorite(ctx: Context, id: String, f: Favorite): Boolean {
        val list = favorites(ctx)
        if (list.any { it.id != id && it.request.toString() == f.request.toString() }) return false
        saveFavorites(ctx, list.map { if (it.id == id) f.copy(id = id) else it })
        clearRow(ctx, id)
        return true
    }

    private fun clearRow(ctx: Context, id: String) {
        val e = prefs(ctx).edit()
        listOf("value", "sub", "ok_at", "failed", "badge", "color").forEach { e.remove("f_${id}_$it") }
        e.commit()
    }

    fun moveFavorite(ctx: Context, id: String, delta: Int) {
        val list = favorites(ctx).toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        list.add(j, list.removeAt(i))
        saveFavorites(ctx, list)
    }

    // ---------- 설정 ----------

    /** 위젯별 바탕 불투명도(%). 기본 60. 홈 화면과 잠금화면 위젯을 따로 정할 수 있다. */
    fun bgOpacity(ctx: Context, widgetId: Int): Int =
        prefs(ctx).getInt("bg_opacity_$widgetId", 60).coerceIn(0, 100)

    fun setBgOpacity(ctx: Context, widgetId: Int, percent: Int) {
        prefs(ctx).edit().putInt("bg_opacity_$widgetId", percent.coerceIn(0, 100)).apply()
    }

    fun forgetWidget(ctx: Context, widgetId: Int) {
        prefs(ctx).edit().remove("bg_opacity_$widgetId").apply()
    }

    // ---------- 위젯 표시 ----------

    /** 저장된 행. 한 번도 성공하지 않은 행은 `갱신 필요`. */
    fun rows(ctx: Context): List<Row> {
        val p = prefs(ctx)
        return favorites(ctx).map { f ->
            Row(
                // 묶음 즐겨찾기는 가장 먼저 오는 노선 번호를 배지로 쓴다.
                badge = p.getString("f_${f.id}_badge", null) ?: LineColors.badge(f.lineKey, f.title),
                title = LineColors.place(f.title),
                sub = p.getString("f_${f.id}_sub", null) ?: f.direction,
                value = p.getString("f_${f.id}_value", null) ?: "갱신 필요",
                // 묶음 즐겨찾기는 배지에 나온 노선의 종류 색을 쓴다.
                color = LineColors.forKey(p.getString("f_${f.id}_color", null) ?: f.colorKey),
                failed = p.getBoolean("f_${f.id}_failed", false),
            )
        }
    }

    /** 머리줄: 조회 시각은 위젯 전체에 하나만 둔다(모든 행을 한 번에 조회하므로). */
    fun header(ctx: Context): String {
        val p = prefs(ctx)
        if (favorites(ctx).isEmpty()) return "앱에서 즐겨찾기를 추가하세요"
        if (isBusy(ctx)) return "갱신 중…"
        if (p.getInt(KEY_REFRESH_COUNT, 0) == 0) return "새로고침을 눌러 조회"
        val at = p.getString(KEY_LAST_AT, "") ?: ""
        return when (p.getString(KEY_LAST_RESULT, "")) {
            "fail" -> "$at 연결 실패"
            "partial" -> "$at 조회 · 일부 실패"
            else -> "$at 조회"
        }
    }

    /** 앱 화면용 진단 문구. */
    fun debugLine(ctx: Context): String {
        val p = prefs(ctx)
        return "새로고침 ${p.getInt(KEY_REFRESH_COUNT, 0)}회 · 마지막 ${p.getString(KEY_LAST_AT, "-")} · ${p.getLong(KEY_LAST_MS, 0)}ms"
    }

    fun isBusy(ctx: Context): Boolean {
        val since = prefs(ctx).getLong(KEY_BUSY_SINCE, 0L)
        // 비정상 종료로 표시가 남는 것을 막기 위해 25초(앱 최대 대기 20초 + 여유) 지나면 해제로 본다.
        return since != 0L && SystemClock.elapsedRealtime() - since in 0..25_000
    }

    fun setBusy(ctx: Context, busy: Boolean) {
        prefs(ctx).edit().putLong(KEY_BUSY_SINCE, if (busy) SystemClock.elapsedRealtime() else 0L).commit()
    }

    /**
     * 서버에서 도착 정보를 받아 즐겨찾기별로 저장한다. 네트워크 스레드에서 호출.
     * 성공은 값 갱신, 빈 응답은 `도착정보 없음`(또는 대기·종료 사유),
     * 실패는 이전 값을 두고 보조 줄에 `갱신 실패 · 마지막 HH:mm`.
     */
    fun refresh(ctx: Context) {
        val started = SystemClock.elapsedRealtime()
        val favs = favorites(ctx)
        if (favs.isEmpty()) return
        val items = JSONArray()
        favs.forEach { f -> items.put(JSONObject(f.request.toString()).put("id", f.id)) }

        val response: JSONObject? = try {
            Api.post("/v1/arrivals", JSONObject().put("items", items).toString())
        } catch (e: Exception) {
            null
        }

        val now = hhmm.format(Date())
        val p = prefs(ctx)
        val e = p.edit()
        var ok = 0
        favs.forEachIndexed { i, f ->
            val k = "f_${f.id}"
            val item = response?.optJSONArray("items")?.optJSONObject(i)
            when (item?.optString("status")) {
                "ok" -> {
                    val (value, sub) = format(item, f)
                    val names = f.request.optJSONArray("routes")
                    val firstIdx = item.optJSONArray("arrivals")?.optJSONObject(0)?.optInt("routeIndex", -1) ?: -1
                    val firstRoute = if (firstIdx >= 0) names?.optJSONObject(firstIdx) else null
                    if (firstRoute != null) e.putString("${k}_badge", firstRoute.optString("name")) else e.remove("${k}_badge")
                    // 예전에 저장한 묶음엔 type이 없어 즐겨찾기 기본 색을 쓴다.
                    val type = firstRoute?.optString("type").orEmpty()
                    if (type.isNotEmpty()) e.putString("${k}_color", "${f.request.optString("provider")}:$type") else e.remove("${k}_color")
                    e.putString("${k}_value", value)
                    e.putString("${k}_sub", sub)
                    e.putString("${k}_ok_at", now)
                    e.putBoolean("${k}_failed", false)
                    ok++
                }
                "empty" -> {
                    val note = item.optString("note", "").takeIf { it.isNotBlank() && it != "null" }
                    e.remove("${k}_badge")
                    e.remove("${k}_color")
                    e.putString("${k}_value", note ?: "도착정보 없음")
                    e.putString("${k}_sub", f.direction)
                    e.putString("${k}_ok_at", now)
                    e.putBoolean("${k}_failed", false)
                    ok++
                }
                else -> {
                    // 실패: 값은 그대로 두고 보조 줄만 바꾼다.
                    e.putString("${k}_sub", "갱신 실패 · 마지막 ${p.getString("${k}_ok_at", null) ?: "-"}")
                    e.putBoolean("${k}_failed", true)
                }
            }
        }
        e.putInt(KEY_REFRESH_COUNT, p.getInt(KEY_REFRESH_COUNT, 0) + 1)
        e.putString(KEY_LAST_AT, now)
        e.putString(KEY_LAST_RESULT, if (response == null || ok == 0) "fail" else if (ok < favs.size) "partial" else "ok")
        e.putLong(KEY_LAST_MS, SystemClock.elapsedRealtime() - started)
        e.commit()
    }

    /**
     * (큰 값, 보조 줄).
     * 버스: `4분` / `종점A행 · 다음 21분`
     * 지하철: `2정거장 전` / `왕십리행 · 다음 인천행 7정거장 전` (열차마다 행선지가 다르므로 열차별로 표시)
     */
    private fun format(item: JSONObject, f: Favorite): Pair<String, String> {
        val arr = item.optJSONArray("arrivals")
        val first = arr?.optJSONObject(0) ?: return "도착정보 없음" to f.direction
        val second = arr.optJSONObject(1)
        return if (first.optString("kind") == "stops") {
            val sub = listOfNotNull(
                destination(first),
                second?.let { "다음 ${listOfNotNull(destination(it), subway(it)).joinToString(" ")}" },
            ).joinToString(" · ").ifEmpty { f.direction }
            subway(first) to sub
        } else if (f.request.has("routes")) {
            // 묶음: `4분` / `51-1 4분 · 다음 1560B 9분` (배지와 같은 첫 버스도 번호·남은 시간을 함께 적는다)
            val routes = f.request.getJSONArray("routes")
            val name = { a: JSONObject -> routes.optJSONObject(a.optInt("routeIndex", -1))?.optString("name") }
            val label = { a: JSONObject -> listOfNotNull(name(a), bus(a)).joinToString(" ") }
            bus(first) to listOfNotNull(
                label(first),
                second?.let { "다음 ${label(it)}" },
            ).joinToString(" · ").ifEmpty { f.direction }
        } else {
            bus(first) to listOfNotNull(f.direction, second?.let { "다음 ${bus(it)}" }).joinToString(" · ")
        }
    }

    private fun destination(a: JSONObject): String? =
        a.optString("destination", "").takeIf { it.isNotBlank() && it != "null" }?.let { "${it}행" }

    private fun bus(a: JSONObject): String {
        // `곧 도착` 같은 상태 문구는 숫자로 바꾸지 않는다.
        if (a.optString("kind") == "status" || !a.has("seconds") || a.isNull("seconds")) return a.optString("message", "-")
        val sec = a.optInt("seconds")
        return if (sec < 60) "곧 도착" else "${sec / 60}분"
    }

    private fun subway(a: JSONObject): String {
        val stops = if (a.isNull("stopsAway")) -1 else a.optInt("stopsAway", -1)
        return when (a.optString("state")) {
            "entering" -> "진입"
            "arrived" -> "도착"
            "departed" -> "출발"
            "prev_arrived" -> "전역 도착"
            "prev_entering" -> "전역 진입"
            "prev_departed" -> "전역 출발"
            else -> if (stops > 0) "${stops}정거장 전" else a.optString("message", "-")
        }
    }
}
