package com.yongsik.transitwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.SeekBar
import com.yongsik.transitwidget.Ui.button
import com.yongsik.transitwidget.Ui.dp
import com.yongsik.transitwidget.Ui.gap
import com.yongsik.transitwidget.Ui.rounded
import com.yongsik.transitwidget.Ui.text

/**
 * 위젯 설정 창. 위젯을 길게 눌러 "설정"으로 연다(reconfigurable).
 * 이 위젯 하나의 바탕 투명도를 정한다. 슬라이더를 움직이면 위젯에 바로 반영된다.
 */
class WidgetSettingsActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // 취소해도 위젯이 놓이도록 기본 결과는 OK (설정은 선택 사항)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Ui.BG, dp(24).toFloat())
            setPadding(dp(24), dp(24), dp(24), dp(20))
            minimumWidth = dp(300)
        }
        root.addView(text("위젯 설정", 22f, Ui.INK, bold = true))
        root.addView(gap(16))
        root.addView(text("바탕 투명도", 16f, Ui.INK, bold = true))

        val label = text("", 14f, Ui.INK_DIM).apply { setPadding(0, dp(4), 0, dp(4)) }
        fun describe(p: Int) = "불투명도 $p% · 낮을수록 배경화면이 더 비쳐 보입니다"
        val current = WidgetStore.bgOpacity(this, widgetId)
        label.text = describe(current)
        root.addView(label)

        root.addView(SeekBar(this).apply {
            max = 10 // 10% 단위
            progress = current / 10
            contentDescription = "위젯 바탕 불투명도"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    WidgetStore.setBgOpacity(this@WidgetSettingsActivity, widgetId, value * 10)
                    label.text = describe(value * 10)
                    // 바로 미리 보기
                    TransitWidgetProvider.render(
                        this@WidgetSettingsActivity,
                        AppWidgetManager.getInstance(this@WidgetSettingsActivity),
                        widgetId,
                    )
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        })

        root.addView(gap(16))
        root.addView(text("이 위젯에만 적용됩니다. 즐겨찾기는 앱에서 관리합니다.", 13f, Ui.INK_DIM))
        root.addView(gap(16))
        root.addView(button("즐겨찾기 관리") {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
        })
        root.addView(gap(8))
        root.addView(button("완료", filled = true) {
            TransitWidgetProvider.render(this, AppWidgetManager.getInstance(this), widgetId)
            finish()
        })

        setContentView(root)
        window.setBackgroundDrawableResource(android.R.color.transparent)
    }
}
