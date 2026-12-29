package expo.modules.prayerwidgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PrayerWidgetSystemReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    PrayerWidgetRenderer.updateAll(context)
    PrayerWidgetRefreshReceiver.scheduleNext(context)
  }
}
