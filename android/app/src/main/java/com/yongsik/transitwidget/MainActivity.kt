package com.yongsik.transitwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** 샘플 시험용 최소 화면: 행 수(1~4) 선택, 홈 화면에 위젯 추가 요청. */
class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 220, 48, 48)
        }
        root.addView(TextView(this).apply {
            text = "샘플 위젯 시험\n가짜 데이터로 표시·새로고침·크기 변경을 확인합니다."
            textSize = 16f
        })
        status = TextView(this).apply { textSize = 14f; setPadding(0, 32, 0, 32) }
        root.addView(status)

        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_HORIZONTAL }
        for (n in 1..4) {
            row.addView(Button(this).apply {
                text = "${n}행"
                setOnClickListener {
                    SampleStore.setRowCount(this@MainActivity, n)
                    TransitWidgetProvider.renderAll(this@MainActivity)
                    updateStatus()
                }
            })
        }
        root.addView(row)

        root.addView(Button(this).apply {
            text = "홈 화면에 위젯 추가"
            setOnClickListener {
                val mgr = getSystemService(AppWidgetManager::class.java)
                val ok = mgr.isRequestPinAppWidgetSupported &&
                    mgr.requestPinAppWidget(ComponentName(this@MainActivity, TransitWidgetProvider::class.java), null, null)
                if (!ok) status.text = "이 런처는 추가 요청을 지원하지 않습니다. 홈 화면 길게 누르기 → 위젯에서 추가하세요."
            }
        })

        setContentView(root)
        updateStatus()
    }

    private fun updateStatus() {
        status.text = "현재 행 수: ${SampleStore.rowCount(this)}\n${SampleStore.footer(this)}"
    }
}
