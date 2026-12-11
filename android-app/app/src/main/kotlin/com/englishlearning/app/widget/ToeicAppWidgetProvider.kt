package com.englishlearning.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.englishlearning.app.MainActivity
import com.englishlearning.app.R

class ToeicAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ToeicAppWidgetProvider::class.java))
            for (id in ids) {
                updateAppWidget(context, mgr, id)
            }
        }

        private fun updateAppWidget(context: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val goalPrefs = context.getSharedPreferences("toeic990_study_goals", Context.MODE_PRIVATE)
            val dailyTarget = goalPrefs.getInt("daily_target_xp", 50)
            val vocabPrefs = context.getSharedPreferences("toeic990_vocab_roadmap", Context.MODE_PRIVATE)
            val unitNum = vocabPrefs.getInt("unit_index", 0) + 1
            val lemma = vocabPrefs.getString("word_lemma", null)

            val resumeText = if (!lemma.isNullOrBlank()) {
                "Đang dừng ở Unit $unitNum · từ \"$lemma\""
            } else {
                "Sẵn sàng luyện TOEIC 900 mỗi ngày"
            }

            val views = RemoteViews(context.packageName, R.layout.widget_toeic_summary).apply {
                setTextViewText(R.id.widget_xp, "Mục tiêu: $dailyTarget XP")
                setTextViewText(R.id.widget_resume, resumeText)

                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pi = PendingIntent.getActivity(
                    context,
                    7701,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pi)
            }
            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
