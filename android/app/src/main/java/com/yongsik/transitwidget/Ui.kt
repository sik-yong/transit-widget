package com.yongsik.transitwidget

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/** 앱 화면 공통 스타일. 위젯과 같은 남색 바탕·노선 색 띠 체계를 쓴다. 별도 라이브러리 없음. */
object Ui {
    // 위젯과 같은 깊은 남색 계열. 강조는 수인분당선 노랑 하나만.
    val BG = Color.parseColor("#0E1621")
    val SURFACE = Color.parseColor("#1A2535")
    val SURFACE_HI = Color.parseColor("#243247")
    val INK = Color.parseColor("#FFFFFF")
    val INK_DIM = Color.parseColor("#9FB0C2")
    val ACCENT = Color.parseColor("#ECA300")
    val WARN = Color.parseColor("#FF9A85")

    fun Activity.dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    fun rounded(color: Int, radiusPx: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radiusPx
    }

    fun Activity.text(s: String, sizeSp: Float, color: Int = INK, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = sizeSp
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    /** 버튼처럼 쓰는 글자 상자. */
    fun Activity.button(label: String, filled: Boolean = false, onClick: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 16f
        gravity = Gravity.CENTER
        setTextColor(if (filled) BG else INK)
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(if (filled) ACCENT else SURFACE_HI, dp(16).toFloat())
        setPadding(dp(16), dp(15), dp(16), dp(15))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    /** 노선 배지: 노선 색 바탕 + 노선 번호/짧은 호선 이름. 위젯 배지와 같은 모양. */
    fun Activity.badge(label: String, color: Int) = TextView(this).apply {
        text = label
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        maxLines = 1
        setTextColor(LineColors.onColor(color))
        background = rounded(color, dp(8).toFloat())
        minWidth = dp(44)
        setPadding(dp(8), dp(4), dp(8), dp(4))
    }

    /**
     * 목록 한 줄: [노선 배지] 제목 / 보조 줄 + 오른쪽 부가 영역.
     * 배지가 없으면(정류장 목록) 글자만. 선택 가능한 줄이면 onClick을 준다.
     */
    fun Activity.lineRow(
        title: String,
        sub: String?,
        color: Int?,
        trailing: View? = null,
        badgeLabel: String? = null,
        onClick: (() -> Unit)? = null,
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = rounded(SURFACE, dp(16).toFloat())
        setPadding(dp(14), dp(14), dp(10), dp(14))
        if (color != null && badgeLabel != null) {
            addView(badge(badgeLabel, color), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(12) })
        }
        val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(text(title, 17f, INK, bold = true))
        if (!sub.isNullOrBlank()) texts.addView(text(sub, 14f, INK_DIM).apply { setPadding(0, dp(2), 0, 0) })
        addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (trailing != null) addView(trailing)
        if (onClick != null) {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    fun Activity.gap(heightDp: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(heightDp)) }
}
