package expo.modules.prayerwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal object PrayerWidgetStore {
  const val PREFERENCES = "mehrabi_prayer_widgets"
  const val SNAPSHOT_KEY = "schedule_snapshot_v1"
}

internal object PrayerWidgetRenderer {
  private const val AMMAN_TIME_ZONE = "Asia/Amman"

  private data class PrayerItem(
    val dayKey: String,
    val name: String,
    val timeMs: Long,
    val timeLabel: String,
  )

  fun updateAll(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    PrayerWidgetKind.values().forEach { kind ->
      val ids = manager.getAppWidgetIds(ComponentName(context, kind.providerClass))
      if (ids.isNotEmpty()) update(context, manager, ids, kind)
    }
  }

  fun hasWidgets(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    return PrayerWidgetKind.values().any { kind ->
      manager.getAppWidgetIds(ComponentName(context, kind.providerClass)).isNotEmpty()
    }
  }

  fun update(
    context: Context,
    manager: AppWidgetManager,
    appWidgetIds: IntArray,
    kind: PrayerWidgetKind,
  ) {
    if (appWidgetIds.isEmpty()) return
    val remoteViews = render(context, kind)
    manager.updateAppWidget(appWidgetIds, remoteViews)
  }

  private fun render(context: Context, kind: PrayerWidgetKind): RemoteViews {
    val views = RemoteViews(context.packageName, kind.layoutId)
    val snapshot = readSnapshot(context)
    val language = snapshot?.optString("language", "ar") ?: "ar"
    val isArabic = language == "ar"
    val nowMs = System.currentTimeMillis()
    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone(AMMAN_TIME_ZONE)
    }.format(Date(nowMs))
    val days = readDays(snapshot)
    val allPrayers = days.flatMap { it.second }.sortedBy { it.timeMs }
    val nextPrayer = allPrayers.firstOrNull { it.timeMs > nowMs }
    val previousPrayer = allPrayers.lastOrNull { it.timeMs <= nowMs }
    val followingPrayer = nextPrayer?.let { next ->
      allPrayers.firstOrNull { it.timeMs > next.timeMs }
    }
    val todayPrayers = days.firstOrNull { it.first == todayKey }?.second.orEmpty()
    val isUsable = nextPrayer != null && todayPrayers.size == 5

    views.setInt(
      R.id.prayer_widget_root,
      "setLayoutDirection",
      if (isArabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR,
    )
    setClickIntent(context, views, kind)
    views.setTextViewText(R.id.prayer_widget_title, if (isArabic) "محرابي" else "Mehrabi")

    if (!isUsable) {
      val message = if (snapshot == null) {
        if (isArabic) "افتح محرابي لعرض المواقيت" else "Open Mehrabi to load prayer times"
      } else {
        if (isArabic) "افتح محرابي لتحديث المواقيت" else "Open Mehrabi to refresh prayer times"
      }
      renderUnavailable(views, kind, message, isArabic)
      return views
    }

    val next = nextPrayer!!
    views.setTextViewText(R.id.prayer_widget_next_label, if (isArabic) "الصلاة القادمة" else "Next prayer")
    views.setTextViewText(R.id.prayer_widget_next_name, next.name)
    views.setTextViewText(R.id.prayer_widget_next_time, next.timeLabel)
    views.setTextViewText(
      R.id.prayer_widget_location,
      snapshot?.optString("locationLabel", "")?.takeIf { it.isNotBlank() }.orEmpty(),
    )
    views.setViewVisibility(R.id.prayer_widget_status, View.GONE)
    val remainingMs = next.timeMs - nowMs
    if (remainingMs > 0) {
      views.setChronometer(
        R.id.prayer_widget_countdown,
        SystemClock.elapsedRealtime() + remainingMs,
        "%s",
        true,
      )
      views.setChronometerCountDown(R.id.prayer_widget_countdown, true)
      views.setViewVisibility(R.id.prayer_widget_countdown, View.VISIBLE)
    } else {
      views.setViewVisibility(R.id.prayer_widget_countdown, View.GONE)
    }

    when (kind) {
      PrayerWidgetKind.SMALL -> Unit
      PrayerWidgetKind.MEDIUM -> renderMedium(views, previousPrayer, followingPrayer, isArabic)
      PrayerWidgetKind.LARGE -> renderLarge(context, views, todayPrayers, todayKey, next, isArabic)
    }

    return views
  }

  private fun renderMedium(
    views: RemoteViews,
    previous: PrayerItem?,
    following: PrayerItem?,
    isArabic: Boolean,
  ) {
    views.setTextViewText(R.id.prayer_widget_previous_label, if (isArabic) "السابقة" else "Previous")
    views.setTextViewText(R.id.prayer_widget_after_label, if (isArabic) "التالية" else "After next")
    views.setTextViewText(R.id.prayer_widget_previous_name, previous?.name ?: "—")
    views.setTextViewText(R.id.prayer_widget_previous_time, previous?.timeLabel ?: "—")
    views.setTextViewText(R.id.prayer_widget_after_name, following?.name ?: "—")
    views.setTextViewText(R.id.prayer_widget_after_time, following?.timeLabel ?: "—")
  }

  private fun renderLarge(
    context: Context,
    views: RemoteViews,
    todayPrayers: List<PrayerItem>,
    todayKey: String,
    next: PrayerItem,
    isArabic: Boolean,
  ) {
    views.setTextViewText(R.id.prayer_widget_today_label, if (isArabic) "مواقيت اليوم" else "Today's prayers")
    views.setTextViewText(R.id.prayer_widget_clock_label, if (isArabic) "الوقت الآن" else "Local time")
    val rowIds = listOf(
      Triple(R.id.prayer_row_fajr, R.id.prayer_name_fajr, R.id.prayer_time_fajr),
      Triple(R.id.prayer_row_dhuhr, R.id.prayer_name_dhuhr, R.id.prayer_time_dhuhr),
      Triple(R.id.prayer_row_asr, R.id.prayer_name_asr, R.id.prayer_time_asr),
      Triple(R.id.prayer_row_maghrib, R.id.prayer_name_maghrib, R.id.prayer_time_maghrib),
      Triple(R.id.prayer_row_isha, R.id.prayer_name_isha, R.id.prayer_time_isha),
    )
    val normalText = context.getColor(R.color.prayer_widget_primary_text)
    val accentText = context.getColor(R.color.prayer_widget_accent)
    rowIds.forEachIndexed { index, (rowId, nameId, timeId) ->
      val prayer = todayPrayers.getOrNull(index)
      val highlighted = prayer != null && next.dayKey == todayKey && prayer.timeMs == next.timeMs
      views.setViewVisibility(rowId, View.VISIBLE)
      views.setTextViewText(nameId, prayer?.name ?: "—")
      views.setTextViewText(timeId, prayer?.timeLabel ?: "—")
      views.setTextColor(nameId, if (highlighted) accentText else normalText)
      views.setTextColor(timeId, if (highlighted) accentText else normalText)
      views.setInt(
        rowId,
        "setBackgroundResource",
        if (highlighted) R.drawable.prayer_widget_highlight else R.drawable.prayer_widget_row_background,
      )
    }
  }

  private fun renderUnavailable(views: RemoteViews, kind: PrayerWidgetKind, message: String, isArabic: Boolean) {
    views.setTextViewText(R.id.prayer_widget_next_label, "")
    views.setTextViewText(R.id.prayer_widget_next_name, "")
    views.setTextViewText(R.id.prayer_widget_next_time, "")
    views.setTextViewText(R.id.prayer_widget_location, "")
    views.setTextViewText(R.id.prayer_widget_status, message)
    views.setViewVisibility(R.id.prayer_widget_countdown, View.GONE)
    views.setViewVisibility(R.id.prayer_widget_status, View.VISIBLE)

    if (kind == PrayerWidgetKind.MEDIUM) {
      views.setTextViewText(R.id.prayer_widget_previous_label, if (isArabic) "السابقة" else "Previous")
      views.setTextViewText(R.id.prayer_widget_after_label, if (isArabic) "التالية" else "After next")
      views.setTextViewText(R.id.prayer_widget_previous_name, "—")
      views.setTextViewText(R.id.prayer_widget_previous_time, "—")
      views.setTextViewText(R.id.prayer_widget_after_name, "—")
      views.setTextViewText(R.id.prayer_widget_after_time, "—")
    }
    if (kind == PrayerWidgetKind.LARGE) {
      views.setTextViewText(R.id.prayer_widget_today_label, if (isArabic) "مواقيت اليوم" else "Today's prayers")
      views.setTextViewText(R.id.prayer_widget_clock_label, if (isArabic) "الوقت الآن" else "Local time")
      val rows = listOf(
        R.id.prayer_name_fajr to R.id.prayer_time_fajr,
        R.id.prayer_name_dhuhr to R.id.prayer_time_dhuhr,
        R.id.prayer_name_asr to R.id.prayer_time_asr,
        R.id.prayer_name_maghrib to R.id.prayer_time_maghrib,
        R.id.prayer_name_isha to R.id.prayer_time_isha,
      )
      rows.forEach { (nameId, timeId) ->
        views.setTextViewText(nameId, "—")
        views.setTextViewText(timeId, "—")
      }
    }
  }

  private fun setClickIntent(context: Context, views: RemoteViews, kind: PrayerWidgetKind) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    val pendingIntent = PendingIntent.getActivity(
      context,
      kind.ordinal + 4100,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    views.setOnClickPendingIntent(R.id.prayer_widget_root, pendingIntent)
  }

  private fun readSnapshot(context: Context): JSONObject? {
    return runCatching {
      val json = context.getSharedPreferences(PrayerWidgetStore.PREFERENCES, Context.MODE_PRIVATE)
        .getString(PrayerWidgetStore.SNAPSHOT_KEY, null) ?: return@runCatching null
      JSONObject(json).takeIf { it.optInt("schemaVersion") == 1 }
    }.getOrNull()
  }

  private fun readDays(snapshot: JSONObject?): List<Pair<String, List<PrayerItem>>> {
    val days = snapshot?.optJSONArray("days") ?: JSONArray()
    return (0 until days.length()).mapNotNull { dayIndex ->
      val day = days.optJSONObject(dayIndex) ?: return@mapNotNull null
      val dayKey = day.optString("dayKey").takeIf { it.isNotBlank() } ?: return@mapNotNull null
      val prayerArray = day.optJSONArray("prayers") ?: return@mapNotNull null
      val prayers = (0 until prayerArray.length()).mapNotNull { prayerIndex ->
        val prayer = prayerArray.optJSONObject(prayerIndex) ?: return@mapNotNull null
        val timeMs = prayer.optLong("timeMs", -1L)
        if (timeMs <= 0L) return@mapNotNull null
        PrayerItem(
          dayKey = dayKey,
          name = prayer.optString("name", ""),
          timeMs = timeMs,
          timeLabel = prayer.optString("timeLabel", ""),
        )
      }
      dayKey to prayers
    }
  }
}
