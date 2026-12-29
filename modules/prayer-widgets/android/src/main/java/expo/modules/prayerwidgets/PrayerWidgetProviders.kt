package expo.modules.prayerwidgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

internal enum class PrayerWidgetKind(
  val providerClass: Class<out AppWidgetProvider>,
  val layoutId: Int,
) {
  SMALL(SmallPrayerWidgetProvider::class.java, R.layout.prayer_widget_small),
  MEDIUM(MediumPrayerWidgetProvider::class.java, R.layout.prayer_widget_medium),
  LARGE(LargePrayerWidgetProvider::class.java, R.layout.prayer_widget_large),
}

abstract class BasePrayerWidgetProvider(
  private val kind: PrayerWidgetKind,
) : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    PrayerWidgetRenderer.update(context, appWidgetManager, appWidgetIds, kind)
    PrayerWidgetRefreshReceiver.scheduleNext(context)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    PrayerWidgetRefreshReceiver.scheduleNext(context)
  }
}

class SmallPrayerWidgetProvider : BasePrayerWidgetProvider(PrayerWidgetKind.SMALL)
class MediumPrayerWidgetProvider : BasePrayerWidgetProvider(PrayerWidgetKind.MEDIUM)
class LargePrayerWidgetProvider : BasePrayerWidgetProvider(PrayerWidgetKind.LARGE)
