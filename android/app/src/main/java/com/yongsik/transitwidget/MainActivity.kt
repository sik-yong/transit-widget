package com.yongsik.transitwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.yongsik.transitwidget.Ui.button
import com.yongsik.transitwidget.Ui.dp
import com.yongsik.transitwidget.Ui.gap
import com.yongsik.transitwidget.Ui.lineRow
import com.yongsik.transitwidget.Ui.text

/** 즐겨찾기 관리: 목록(순서 바꾸기·삭제), 추가, 홈 화면에 위젯 추가. */
class MainActivity : Activity() {

    private lateinit var list: LinearLayout
    private lateinit var addButton: TextView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(Ui.BG)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(56), dp(20), dp(24))
        }
        root.addView(text("출퇴근 위젯", 30f, Ui.INK, bold = true))
        root.addView(text("위젯에 보여 줄 정류장·역을 최대 ${WidgetStore.MAX_FAVORITES}개까지 저장합니다. 위에 있는 것부터 표시됩니다.", 14f, Ui.INK_DIM).apply {
            setPadding(0, dp(6), 0, dp(20))
        })

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        root.addView(gap(12))

        addButton = button("즐겨찾기 추가", filled = true) {
            startActivity(Intent(this, SearchActivity::class.java))
        }
        root.addView(addButton)
        root.addView(gap(10))
        root.addView(button("홈 화면에 위젯 놓기") { pinWidget() })

        root.addView(text("위젯 바탕 투명도는 위젯을 길게 누른 뒤 설정에서 바꿀 수 있습니다. 위젯마다 따로 정할 수 있습니다.", 13f, Ui.INK_DIM).apply {
            setPadding(0, dp(20), 0, 0)
        })

        status = text("", 12f, Ui.INK_DIM).apply { setPadding(0, dp(20), 0, 0) }
        root.addView(status)

        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    /** 드래그로 순서를 바꾸는 즐겨찾기 줄들(화면 순서 = 저장 순서). */
    private val rows = mutableListOf<android.view.View>()

    private fun render() {
        list.removeAllViews()
        rows.clear()
        val favs = WidgetStore.favorites(this)
        if (favs.isEmpty()) {
            list.addView(text("아직 저장한 즐겨찾기가 없습니다. 아래 버튼으로 정류장이나 역을 검색해 추가하세요.", 15f, Ui.INK_DIM).apply {
                setPadding(0, dp(8), 0, dp(8))
            })
        }
        favs.forEachIndexed { i, f ->
            val handle = text("≡", 24f, Ui.INK_DIM).apply {
                contentDescription = "길게 눌러 끌어서 순서 바꾸기"
                setPadding(dp(12), dp(4), dp(6), dp(4))
            }
            val controls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(small("삭제", "삭제") { remove(f.id) })
                if (favs.size > 1) addView(handle)
            }
            // 버스 즐겨찾기는 줄을 누르면 저장한 노선을 고칠 수 있다.
            val isBus = f.request.optString("provider") in setOf("gbis", "seoul_bus")
            val row = lineRow(LineColors.place(f.title), f.direction, LineColors.forKey(f.colorKey), controls, LineColors.badge(f.lineKey, f.title),
                onClick = if (isBus) ({ startActivity(Intent(this, SearchActivity::class.java).putExtra(SearchActivity.EXTRA_EDIT_ID, f.id)) }) else null)
            list.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            })
            rows.add(row)
            attachDrag(handle, row, f.id)
        }
        val full = favs.size >= WidgetStore.MAX_FAVORITES
        addButton.isEnabled = !full
        addButton.alpha = if (full) 0.4f else 1f
        addButton.text = if (full) "즐겨찾기가 가득 찼습니다 (${favs.size}/${WidgetStore.MAX_FAVORITES})"
        else "즐겨찾기 추가 (${favs.size}/${WidgetStore.MAX_FAVORITES})"
        status.text = WidgetStore.debugLine(this)
    }

    /**
     * ≡ 손잡이를 누른 채 끌면 줄이 손가락을 따라 움직이고, 다른 줄은 빈자리로 미끄러진다.
     * 손을 떼면 제자리로 안착한 뒤 순서를 저장하고 위젯에 반영한다.
     */
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun attachDrag(handle: android.view.View, row: android.view.View, id: String) {
        var startY = 0f
        var from = 0
        var target = 0
        var slotTops = IntArray(0)

        fun slotFor(centerY: Float): Int {
            var best = from
            var bestDist = Float.MAX_VALUE
            rows.forEachIndexed { i, r ->
                val c = slotTops[i] + r.height / 2f
                val d = kotlin.math.abs(c - centerY)
                if (d < bestDist) { bestDist = d; best = i }
            }
            return best
        }

        fun shiftOthers() {
            rows.forEachIndexed { i, r ->
                if (r === row) return@forEachIndexed
                val to = when {
                    from < target && i in (from + 1)..target -> slotTops[i - 1] - slotTops[i] + (row.height - r.height)
                    from > target && i in target until from -> slotTops[i + 1] - slotTops[i] - (row.height - r.height)
                    else -> 0
                }
                r.animate().translationY(to.toFloat()).setDuration(160).start()
            }
        }

        handle.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    from = rows.indexOf(row)
                    target = from
                    slotTops = IntArray(rows.size) { rows[it].top }
                    startY = ev.rawY
                    // 스크롤이 드래그를 가로채지 않게 한다.
                    list.parent?.requestDisallowInterceptTouchEvent(true)
                    row.animate().scaleX(1.03f).scaleY(1.03f).translationZ(dp(10).toFloat()).setDuration(120).start()
                    handle.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val dy = ev.rawY - startY
                    // 목록 범위 밖으로 너무 멀리 나가지 않게 제한
                    val minDy = (slotTops.first() - slotTops[from]).toFloat() - dp(16)
                    val maxDy = (slotTops.last() - slotTops[from]).toFloat() + dp(16)
                    row.translationY = dy.coerceIn(minDy, maxDy)
                    val t = slotFor(slotTops[from] + row.translationY + row.height / 2f)
                    if (t != target) {
                        target = t
                        shiftOthers()
                        handle.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    }
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    list.parent?.requestDisallowInterceptTouchEvent(false)
                    val settle = when {
                        target > from -> (slotTops[target] + rows[target].height - row.height) - slotTops[from]
                        else -> slotTops[target] - slotTops[from]
                    }
                    row.animate().translationY(settle.toFloat()).scaleX(1f).scaleY(1f).translationZ(0f)
                        .setDuration(160)
                        .withEndAction {
                            if (target != from) {
                                WidgetStore.moveFavorite(this, id, target - from)
                                TransitWidgetProvider.renderAll(this)
                            }
                            render()
                        }
                        .start()
                    true
                }
                else -> false
            }
        }
    }

    private fun small(label: String, description: String, onClick: () -> Unit) =
        text(label, 14f, Ui.INK_DIM).apply {
            contentDescription = description
            setPadding(dp(10), dp(8), dp(10), dp(8))
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun remove(id: String) {
        WidgetStore.removeFavorite(this, id)
        TransitWidgetProvider.renderAll(this)
        render()
    }

    private fun pinWidget() {
        val mgr = getSystemService(AppWidgetManager::class.java)
        val ok = mgr.isRequestPinAppWidgetSupported &&
            mgr.requestPinAppWidget(ComponentName(this, TransitWidgetProvider::class.java), null, null)
        if (!ok) status.text = "이 런처는 바로 놓기를 지원하지 않습니다. 홈 화면을 길게 누른 뒤 위젯 목록에서 추가하세요."
    }
}
