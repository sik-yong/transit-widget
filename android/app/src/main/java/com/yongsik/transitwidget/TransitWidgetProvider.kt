package com.yongsik.transitwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

/**
 * 도착 정보 위젯. 자동 조회는 하지 않는다(updatePeriodMillis=0, 배치 직후에도 조회 없음).
 * 새로고침 버튼을 눌렀을 때만 서버에서 조회한다.
 */
class TransitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(ctx, mgr, it) }
    }

    override fun onDeleted(ctx: Context, ids: IntArray) {
        ids.forEach { WidgetStore.forgetWidget(ctx, it) }
    }

    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, options: Bundle) {
        render(ctx, mgr, id)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            // 이미 조회 중이면 중복 탭은 무시한다.
            if (WidgetStore.isBusy(ctx)) return
            WidgetStore.setBusy(ctx, true)
            renderAll(ctx) // "갱신 중…" 즉시 표시
            val pending = goAsync()
            Thread {
                try {
                    WidgetStore.refresh(ctx)
                } finally {
                    WidgetStore.setBusy(ctx, false)
                    renderAll(ctx)
                    pending.finish()
                }
            }.start()
            return
        }
        super.onReceive(ctx, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.yongsik.transitwidget.REFRESH"

        // 위아래 여백 16dp + 머리줄(둥근 버튼) 30dp
        private const val HEADER_DP = 46f
        // 한 행: 제목+방면 두 줄(약 36dp)과 큰 숫자(글꼴 여백 제거). 4행 = 206dp
        private const val ROW_DP = 40f

        private val ROW_IDS = listOf(
            intArrayOf(R.id.row1, R.id.row1_title, R.id.row1_sub, R.id.row1_value, R.id.row1_badge),
            intArrayOf(R.id.row2, R.id.row2_title, R.id.row2_sub, R.id.row2_value, R.id.row2_badge),
            intArrayOf(R.id.row3, R.id.row3_title, R.id.row3_sub, R.id.row3_value, R.id.row3_badge),
            intArrayOf(R.id.row4, R.id.row4_title, R.id.row4_sub, R.id.row4_value, R.id.row4_badge),
        )

        fun renderAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, TransitWidgetProvider::class.java))
                .forEach { render(ctx, mgr, it) }
        }

        fun render(ctx: Context, mgr: AppWidgetManager, id: Int) {
            // 크기별 레이아웃: 좁으면 1행 축약형. 넓으면 높이에 들어가는 만큼만 행을 보여 준다
            // (즐겨찾기 수가 상한). 한 행은 제목+방면 두 줄이라 약 40dp가 필요하다.
            // 저장값은 한 번만 읽어 크기별 화면 5개에 함께 쓴다.
            val rows = WidgetStore.rows(ctx)
            val header = WidgetStore.header(ctx)
            val alpha = WidgetStore.bgOpacity(ctx, id) * 255 / 100
            val sizes = linkedMapOf<SizeF, RemoteViews>(
                SizeF(110f, 40f) to build(ctx, R.layout.widget_small, rows.take(1), header, alpha),
            )
            for (k in 1..4) {
                sizes[SizeF(180f, HEADER_DP + ROW_DP * k)] = build(ctx, R.layout.widget_full, rows.take(k), header, alpha)
            }
            mgr.updateAppWidget(id, RemoteViews(sizes))
        }

        private fun build(ctx: Context, layout: Int, rows: List<Row>, header: String, bgAlpha: Int): RemoteViews {
            val v = RemoteViews(ctx.packageName, layout)
            val slots = if (layout == R.layout.widget_small) 1 else 4
            for (i in 0 until slots) {
                val ids = ROW_IDS[i]
                if (i < rows.size) {
                    val r = rows[i]
                    v.setViewVisibility(ids[0], View.VISIBLE)
                    v.setTextViewText(ids[1], r.title)
                    v.setTextViewText(ids[2], r.sub)
                    v.setTextViewText(ids[3], styledValue(r.value))
                    v.setTextViewText(ids[4], r.badge)
                    v.setColorStateList(ids[4], "setBackgroundTintList", ColorStateList.valueOf(r.color))
                    v.setTextColor(ids[4], LineColors.onColor(r.color))
                    v.setTextColor(ids[2], ctx.getColor(if (r.failed) R.color.warn else R.color.ink_dim))
                } else {
                    v.setViewVisibility(ids[0], View.GONE)
                }
            }
            v.setInt(R.id.bg, "setImageAlpha", bgAlpha)
            v.setTextViewText(R.id.footer, header)
            v.setOnClickPendingIntent(R.id.refresh, refreshIntent(ctx))
            // 머리줄 문구를 누르면 앱(즐겨찾기 관리)을 연다.
            v.setOnClickPendingIntent(R.id.footer, openAppIntent(ctx))
            return v
        }

        /**
         * 도착 값 꾸미기: 앞의 숫자는 크게, 뒤의 단위는 작게.
         * `4분` → 4(크게)+분, `2정거장 전` → 2(크게)+정거장 전. 숫자로 시작하지 않으면(`곧 도착`) 그대로.
         */
        fun styledValue(value: String): CharSequence {
            val m = Regex("^(\\d+)(.*)$").find(value) ?: return value
            val digits = m.groupValues[1]
            return SpannableStringBuilder(value).apply {
                setSpan(RelativeSizeSpan(1.5f), 0, digits.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.BOLD), 0, digits.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(RelativeSizeSpan(0.85f), digits.length, value.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        private fun openAppIntent(ctx: Context): PendingIntent = PendingIntent.getActivity(
            ctx, 1, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun refreshIntent(ctx: Context): PendingIntent {
            val i = Intent(ctx, TransitWidgetProvider::class.java).setAction(ACTION_REFRESH)
            return PendingIntent.getBroadcast(
                ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
