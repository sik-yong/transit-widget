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

        status = text("", 12f, Ui.INK_DIM).apply { setPadding(0, dp(20), 0, 0) }
        root.addView(status)

        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        list.removeAllViews()
        val favs = WidgetStore.favorites(this)
        if (favs.isEmpty()) {
            list.addView(text("아직 저장한 즐겨찾기가 없습니다. 아래 버튼으로 정류장이나 역을 검색해 추가하세요.", 15f, Ui.INK_DIM).apply {
                setPadding(0, dp(8), 0, dp(8))
            })
        }
        favs.forEachIndexed { i, f ->
            val controls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                if (i > 0) addView(small("▲", "위로") { move(f.id, -1) })
                if (i < favs.size - 1) addView(small("▼", "아래로") { move(f.id, 1) })
                addView(small("삭제", "삭제") { remove(f.id) })
            }
            list.addView(lineRow(LineColors.place(f.title), f.direction, LineColors.forKey(f.lineKey), controls, LineColors.badge(f.lineKey, f.title)))
            list.addView(gap(8))
        }
        val full = favs.size >= WidgetStore.MAX_FAVORITES
        addButton.isEnabled = !full
        addButton.alpha = if (full) 0.4f else 1f
        addButton.text = if (full) "즐겨찾기가 가득 찼습니다 (${favs.size}/${WidgetStore.MAX_FAVORITES})"
        else "즐겨찾기 추가 (${favs.size}/${WidgetStore.MAX_FAVORITES})"
        status.text = WidgetStore.debugLine(this)
    }

    private fun small(label: String, description: String, onClick: () -> Unit) =
        text(label, 14f, Ui.INK_DIM).apply {
            contentDescription = description
            setPadding(dp(10), dp(8), dp(10), dp(8))
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun move(id: String, delta: Int) {
        WidgetStore.moveFavorite(this, id, delta)
        TransitWidgetProvider.renderAll(this)
        render()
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
