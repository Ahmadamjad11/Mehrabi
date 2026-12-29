package expo.modules.prayerwidgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

class PrayerWidgetRefreshReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    PrayerWidgetRenderer.updateAll(context)
    scheduleNext(context)
  }

  companion object {
    const val ACTION_REFRESH = "expo.modules.prayerwidgets.ACTION_REFRESH"
    private const val REQUEST_CODE = 58310
    private const val FALLBACK_WINDOW_MS = 15 * 60 * 1000L
    private const val AMMAN_TIME_ZONE = "Asia/Amman"

    fun scheduleNext(context: Context) {
      val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
      val pendingIntent = refreshPendingIntent(context)
      if (!PrayerWidgetRenderer.hasWidgets(context)) {
        alarmManager.cancel(pendingIntent)
        return
      }

      val snapshotJson = context.getSharedPreferences(PrayerWidgetStore.PREFERENCES, Context.MODE_PRIVATE)
        .getString(PrayerWidgetStore.SNAPSHOT_KEY, null)
      val nextAt = nextRefreshTime(snapshotJson)
      if (nextAt <= 0L) {
        alarmManager.cancel(pendingIntent)
        return
      }

      // RTC (not RTC_WAKEUP) deliberately never wakes the device for a widget refresh.
      // If exact-alarm access already exists for the app's prayer reminders, use an exact
      // non-wakeup alarm; otherwise let Android choose an inexact window.
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
        try {
          alarmManager.setExact(AlarmManager.RTC, nextAt, pendingIntent)
        } catch (_: SecurityException) {
          alarmManager.setWindow(AlarmManager.RTC, nextAt, FALLBACK_WINDOW_MS, pendingIntent)
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
        alarmManager.setWindow(AlarmManager.RTC, nextAt, FALLBACK_WINDOW_MS, pendingIntent)
      } else {
        alarmManager.set(AlarmManager.RTC, nextAt, pendingIntent)
      }
    }

    private fun refreshPendingIntent(context: Context): PendingIntent {
      val intent = Intent(context, PrayerWidgetRefreshReceiver::class.java).setAction(ACTION_REFRESH)
      return PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    }

    private fun nextRefreshTime(snapshotJson: String?): Long {
      val now = System.currentTimeMillis()
      var nextPrayerAt = Long.MAX_VALUE
      val snapshot = runCatching { snapshotJson?.let(::JSONObject) }.getOrNull()
      val days = snapshot?.optJSONArray("days")
      if (days != null) {
        for (dayIndex in 0 until days.length()) {
          val prayers = days.optJSONObject(dayIndex)?.optJSONArray("prayers") ?: continue
          for (prayerIndex in 0 until prayers.length()) {
            val time = prayers.optJSONObject(prayerIndex)?.optLong("timeMs", -1L) ?: -1L
            if (time > now && time < nextPrayerAt) nextPrayerAt = time
          }
        }
      }

      val zone = TimeZone.getTimeZone(AMMAN_TIME_ZONE)
      val midnight = Calendar.getInstance(zone).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, 1)
      }.timeInMillis

      val next = minOf(nextPrayerAt, midnight)
      return next.takeIf { it > now + 1_000L } ?: -1L
    }
  }
}
