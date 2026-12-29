import {
  formatClock,
  getJordanCalendarDate,
  getPrayerSchedule,
  JORDAN_TIME_ZONE,
  localizePrayerName,
} from "./prayerTimes";

type PrayerLocation = { lat: number; lng: number } | null;
type PrayerLanguage = "ar" | "en";

export type PrayerWidgetPrayer = {
  name: string;
  timeMs: number;
  timeLabel: string;
};

export type PrayerWidgetDay = {
  dayKey: string;
  prayers: PrayerWidgetPrayer[];
};

export type PrayerWidgetSnapshot = {
  schemaVersion: 1;
  generatedAtMs: number;
  timeZone: typeof JORDAN_TIME_ZONE;
  language: PrayerLanguage;
  locationLabel: string;
  days: PrayerWidgetDay[];
};

const formatDayKey = (date: Date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;

const isValidLocation = (location: PrayerLocation): location is { lat: number; lng: number } =>
  location !== null &&
  Number.isFinite(location.lat) &&
  Number.isFinite(location.lng) &&
  location.lat >= -90 &&
  location.lat <= 90 &&
  location.lng >= -180 &&
  location.lng <= 180;

/**
 * Creates a local-only schedule snapshot for the Android widget module.
 * Prayer times are calculated exclusively by the app's shared getPrayerSchedule().
 * Coordinates are deliberately not included in the persisted widget payload.
 */
export const createPrayerWidgetSnapshot = (
  now: Date,
  location: PrayerLocation,
  language: PrayerLanguage,
): PrayerWidgetSnapshot => {
  const safeLocation = isValidLocation(location) ? location : null;
  const firstDay = getJordanCalendarDate(now);
  firstDay.setDate(firstDay.getDate() - 1);

  // Keep a rolling two-week schedule so midnight and brief offline periods do
  // not require a JS background task. The widget asks the user to open the app
  // if the cached range is eventually exhausted.
  const days = Array.from({ length: 16 }, (_, index): PrayerWidgetDay => {
    const prayerDate = new Date(firstDay);
    prayerDate.setDate(firstDay.getDate() + index);
    const prayers = getPrayerSchedule(prayerDate, safeLocation).map(([name, time]) => ({
      name: localizePrayerName(name, language),
      timeMs: time.getTime(),
      timeLabel: formatClock(time, language),
    }));

    return { dayKey: formatDayKey(prayerDate), prayers };
  });

  return {
    schemaVersion: 1,
    generatedAtMs: now.getTime(),
    timeZone: JORDAN_TIME_ZONE,
    language,
    locationLabel: safeLocation
      ? language === "ar" ? "موقعك الحالي" : "Current location"
      : language === "ar" ? "عمّان الافتراضية" : "Amman default",
    days,
  };
};

export const serializePrayerWidgetSnapshot = (
  now: Date,
  location: PrayerLocation,
  language: PrayerLanguage,
) => JSON.stringify(createPrayerWidgetSnapshot(now, location, language));
