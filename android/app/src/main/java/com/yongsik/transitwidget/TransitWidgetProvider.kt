package com.yongsik.transitwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

/**
 * 샘플 위젯. 자동 조회는 하지 않는다(updatePeriodMillis=0, 배치 직후에도 조회 없음).
 * 새로고침 버튼을 눌렀을 때만 가짜 데이터를 갱신한다.
 */
class TransitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(ctx, mgr, it) }
    }

    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, options: Bundle) {
        render(ctx, mgr, id)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            val started = SystemClock.elapsedRealtime()
            SampleStore.refresh(ctx, started)
            renderAll(ctx)
            return
        }
        super.onReceive(ctx, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.yongsik.transitwidget.REFRESH"

        // 위아래 여백 24dp + 새로고침 줄 28dp
        private const val HEADER_DP = 52f
        private const val ROW_DP = 40f

        private val ROW_IDS = listOf(
            intArrayOf(R.id.row1, R.id.row1_title, R.id.row1_sub, R.id.row1_value, R.id.row1_time),
            intArrayOf(R.id.row2, R.id.row2_title, R.id.row2_sub, R.id.row2_value, R.id.row2_time),
            intArrayOf(R.id.row3, R.id.row3_title, R.id.row3_sub, R.id.row3_value, R.id.row3_time),
            intArrayOf(R.id.row4, R.id.row4_title, R.id.row4_sub, R.id.row4_value, R.id.row4_time),
        )

        fun renderAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, TransitWidgetProvider::class.java))
                .forEach { render(ctx, mgr, it) }
        }

        fun render(ctx: Context, mgr: AppWidgetManager, id: Int) {
            // 크기별 레이아웃: 좁으면 1행 축약형. 넓으면 높이에 들어가는 만큼만 행을 보여 준다
            // (설정한 행 수가 상한). 한 행은 제목+방면 두 줄이라 약 40dp가 필요하다.
            val count = SampleStore.rowCount(ctx)
            val sizes = linkedMapOf<SizeF, RemoteViews>(
                SizeF(110f, 40f) to build(ctx, R.layout.widget_small, 1),
            )
            for (k in 1..4) {
                sizes[SizeF(180f, HEADER_DP + ROW_DP * k)] = build(ctx, R.layout.widget_full, minOf(k, count))
            }
            mgr.updateAppWidget(id, RemoteViews(sizes))
        }

        private fun build(ctx: Context, layout: Int, count: Int): RemoteViews {
            val v = RemoteViews(ctx.packageName, layout)
            val rows = SampleStore.rows(ctx)
            val slots = if (layout == R.layout.widget_small) 1 else 4
            for (i in 0 until slots) {
                val ids = ROW_IDS[i]
                if (i < count) {
                    val r = rows[i]
                    v.setViewVisibility(ids[0], View.VISIBLE)
                    v.setTextViewText(ids[1], r.title)
                    v.setTextViewText(ids[2], r.sub)
                    v.setTextViewText(ids[3], r.value)
                    v.setTextViewText(ids[4], r.time)
                } else {
                    v.setViewVisibility(ids[0], View.GONE)
                }
            }
            v.setTextViewText(R.id.footer, SampleStore.footer(ctx))
            v.setOnClickPendingIntent(R.id.refresh, refreshIntent(ctx))
            return v
        }

        private fun refreshIntent(ctx: Context): PendingIntent {
            val i = Intent(ctx, TransitWidgetProvider::class.java).setAction(ACTION_REFRESH)
            return PendingIntent.getBroadcast(
                ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
