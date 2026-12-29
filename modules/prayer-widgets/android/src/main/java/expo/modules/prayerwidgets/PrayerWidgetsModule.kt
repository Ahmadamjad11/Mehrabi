package expo.modules.prayerwidgets

import android.content.Context
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import org.json.JSONObject

class PrayerWidgetsModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("PrayerWidgets")

    Function("updateSnapshot") { snapshotJson: String ->
      val context = appContext.reactContext ?: return@Function
      val isValidSnapshot = runCatching {
        JSONObject(snapshotJson).getInt("schemaVersion") == 1
      }.getOrDefault(false)
      if (!isValidSnapshot) return@Function

      context.getSharedPreferences(PrayerWidgetStore.PREFERENCES, Context.MODE_PRIVATE)
        .edit()
        .putString(PrayerWidgetStore.SNAPSHOT_KEY, snapshotJson)
        .apply()

      PrayerWidgetRenderer.updateAll(context)
      PrayerWidgetRefreshReceiver.scheduleNext(context)
    }
  }
}
