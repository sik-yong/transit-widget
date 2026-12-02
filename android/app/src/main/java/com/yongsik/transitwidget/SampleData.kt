package com.yongsik.transitwidget

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/** 위젯 한 행. 샘플 단계에서는 서버 대신 가짜 데이터를 만든다. */
data class Row(
    val title: String,
    val sub: String,
    val value: String,
    val time: String,
)

object SampleStore {
    private const val PREFS = "sample_widget"
    private const val KEY_ROW_COUNT = "row_count"
    private const val KEY_REFRESH_COUNT = "refresh_count"
    private const val KEY_LAST_MS = "last_ms"
    private const val KEY_LAST_AT = "last_at"

    private val hhmm = SimpleDateFormat("HH:mm", Locale.KOREA)
    private val hhmmss = SimpleDateFormat("HH:mm:ss", Locale.KOREA)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun rowCount(ctx: Context): Int = prefs(ctx).getInt(KEY_ROW_COUNT, 4).coerceIn(1, 4)

    fun setRowCount(ctx: Context, n: Int) {
        prefs(ctx).edit().putInt(KEY_ROW_COUNT, n.coerceIn(1, 4)).apply()
    }

    /** 저장된 행. 한 번도 새로고침하지 않았으면 모두 `갱신 필요`. */
    fun rows(ctx: Context): List<Row> {
        val p = prefs(ctx)
        return BASE.mapIndexed { i, (title, sub) ->
            Row(
                title = title,
                sub = sub,
                value = p.getString("r${i}_value", null) ?: "갱신 필요",
                time = p.getString("r${i}_time", null) ?: "",
            )
        }
    }

    fun footer(ctx: Context): String {
        val p = prefs(ctx)
        val n = p.getInt(KEY_REFRESH_COUNT, 0)
        if (n == 0) return "샘플 · 새로고침을 눌러 조회"
        return "샘플 #$n · ${p.getString(KEY_LAST_AT, "")} · 처리 ${p.getLong(KEY_LAST_MS, 0)}ms"
    }

    /** 새로고침 1회: 가짜 도착 정보를 만들어 저장한다. 3행은 상태 표시 시험용으로 돌아가며 바뀐다. */
    fun refresh(ctx: Context, startedAtMs: Long) {
        val now = Date()
        val at = "${hhmm.format(now)} 기준"
        val p = prefs(ctx)
        val n = p.getInt(KEY_REFRESH_COUNT, 0) + 1
        val prevRow3Time = p.getString("r2_last_ok", null)

        val subwayA = Random.nextInt(0, 5).let { if (it == 0) "전역 도착" else "${it}정거장 전" }
        val subwayB = Random.nextInt(0, 5).let { if (it == 0) "전역 도착" else "${it}정거장 전" }

        val values = mutableListOf(
            "${Random.nextInt(1, 16)}분" to at,
            subwayA to at,
            "" to "",
            subwayB to at,
        )
        values[2] = when (n % 3) {
            1 -> "${Random.nextInt(1, 16)}분" to at
            2 -> "도착정보 없음" to at
            else -> "갱신 실패" to "마지막 조회 ${prevRow3Time ?: "-"}"
        }

        val e = p.edit()
        values.forEachIndexed { i, (v, t) ->
            e.putString("r${i}_value", v)
            e.putString("r${i}_time", t)
        }
        if (n % 3 != 0) e.putString("r2_last_ok", hhmm.format(now))
        e.putInt(KEY_REFRESH_COUNT, n)
        e.putString(KEY_LAST_AT, hhmmss.format(now))
        e.putLong(KEY_LAST_MS, android.os.SystemClock.elapsedRealtime() - startedAtMs)
        e.commit()
    }

    private val BASE = listOf(
        "버스 시험노선 · 시험정류장" to "종점A 방면",
        "수인분당선 · 시험역" to "왕십리행",
        "버스 150 · 수유역.강북구청" to "도봉산 방면 (상태 시험)",
        "수인분당선 · 시험역" to "고색행",
    )
}
