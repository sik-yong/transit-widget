package com.yongsik.transitwidget

/**
 * 행 왼쪽 노선 색 띠. 출처: research/line-colors-codex.md (2026-12-02)
 * - 지하철: 서울시 공식 색상표(2025) RGB
 * - 경기 버스: GBIS 공식 화면 배지색 (routeTypeCross 분기는 기본값 사용)
 * - 서울 버스: TOPIS 공식 화면 아이콘색
 * 색을 확인하지 못한 코드는 중립색.
 */
object LineColors {
    private const val NEUTRAL = 0xFF8A97A6.toInt()

    private val SUBWAY = mapOf(
        "1001" to 0xFF004A85, "1002" to 0xFF00A23F, "1003" to 0xFFED6C00, "1004" to 0xFF009BCE,
        "1005" to 0xFF794698, "1006" to 0xFF7C4932, "1007" to 0xFF6E7E31, "1008" to 0xFFD11D70,
        "1009" to 0xFFA49D87, "1063" to 0xFF6AC2B3, "1065" to 0xFF0079AC, "1067" to 0xFF007A62,
        "1075" to 0xFFECA300, "1077" to 0xFFB81B30, "1081" to 0xFF0B318F, "1092" to 0xFFBACC50,
        "1093" to 0xFF5EAC41, "1094" to 0xFF5E7DBB,
    ).mapValues { it.value.toInt() }

    private val GBIS = mapOf(
        "11" to 0xFFFF0000, "12" to 0xFF0000FF, "13" to 0xFF0B7240, "14" to 0xFFFF0000,
        "16" to 0xFFFF0000, "21" to 0xFFFF0000, "23" to 0xFF0B7240, "30" to 0xFFEFE600,
        "41" to 0xFF8400FF, "42" to 0xFF8400FF, "43" to 0xFF8400FF,
        "51" to 0xFF808080, "52" to 0xFF808080, "53" to 0xFF808080,
    ).mapValues { it.value.toInt() }

    private val SEOUL_BUS = mapOf(
        "1" to 0xFF70AFDF, "2" to 0xFFD36300, "3" to 0xFF4569CF, "4" to 0xFF46AE1D,
        "5" to 0xFFCA9300, "6" to 0xFFBD1D1E, "7" to 0xFF243D9A, "8" to 0xFFF7941D,
    ).mapValues { it.value.toInt() }

    /** 지하철 배지용 짧은 이름. 1~9호선은 숫자. */
    private val SUBWAY_SHORT = mapOf(
        "1001" to "1", "1002" to "2", "1003" to "3", "1004" to "4", "1005" to "5",
        "1006" to "6", "1007" to "7", "1008" to "8", "1009" to "9", "1063" to "경의",
        "1065" to "공항", "1067" to "경춘", "1075" to "수인", "1077" to "신분", "1081" to "경강",
        "1092" to "우이", "1093" to "서해", "1094" to "신림", "1032" to "A",
    )

    /**
     * 배지 글자. 버스는 노선 번호(제목 앞부분), 지하철은 짧은 호선 이름.
     * 제목 형식: 버스 "150 · 서울역버스환승센터", 지하철 "수인분당 · 왕십리"
     */
    fun badge(lineKey: String, title: String): String =
        if (lineKey.startsWith("subway:")) SUBWAY_SHORT[lineKey.substringAfter(":")] ?: title.substringBefore(" · ")
        else title.substringBefore(" · ")

    /** 제목에서 배지 부분을 뺀 장소 이름. */
    fun place(title: String): String = title.substringAfter(" · ", title)

    /** 배지 바탕색 위 글자색: 밝은 색(노랑 등)이면 검정, 아니면 흰색. */
    fun onColor(color: Int): Int {
        val r = (color shr 16 and 0xFF) / 255.0
        val g = (color shr 8 and 0xFF) / 255.0
        val b = (color and 0xFF) / 255.0
        val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return if (lum > 0.55) 0xFF141414.toInt() else 0xFFFFFFFF.toInt()
    }

    /** lineKey 예: "subway:1075", "gbis:30", "seoul_bus:3" */
    fun forKey(key: String): Int {
        val kind = key.substringBefore(":")
        val code = key.substringAfter(":", "")
        return when (kind) {
            "subway" -> SUBWAY[code]
            "gbis" -> GBIS[code]
            "seoul_bus" -> SEOUL_BUS[code]
            else -> null
        } ?: NEUTRAL
    }
}
