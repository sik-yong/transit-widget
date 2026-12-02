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
    val BG = Color.parseColor("#1E2A36")
    val SURFACE = Color.parseColor("#26354A")
    val INK = Color.parseColor("#F3F5F7")
    val INK_DIM = Color.parseColor("#B4BFCA")
    val ACCENT = Color.parseColor("#ECA300")
    val WARN = Color.parseColor("#FF8A73")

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
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(if (filled) BG else INK)
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(if (filled) ACCENT else SURFACE, dp(14).toFloat())
        setPadding(dp(16), dp(12), dp(16), dp(12))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    /**
     * 목록 한 줄: [노선 색 띠] 제목 / 보조 줄 + 오른쪽 부가 영역.
     * 선택 가능한 줄이면 onClick을 준다.
     */
    fun Activity.lineRow(
        title: String,
        sub: String?,
        color: Int?,
        trailing: View? = null,
        onClick: (() -> Unit)? = null,
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = rounded(SURFACE, dp(14).toFloat())
        setPadding(dp(14), dp(12), dp(10), dp(12))
        if (color != null) {
            addView(View(context).apply { background = rounded(color, dp(2).toFloat()) }, LinearLayout.LayoutParams(dp(4), dp(34)).apply { marginEnd = dp(12) })
        }
        val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(text(title, 16f, INK, bold = true))
        if (!sub.isNullOrBlank()) texts.addView(text(sub, 13f, INK_DIM))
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
