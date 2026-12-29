import { describe, expect, it } from "vitest";
import { createPrayerWidgetSnapshot } from "../lib/prayerWidgetSnapshot";
import { getJordanCalendarDate, getPrayerSchedule, JORDAN_TIME_ZONE } from "../lib/prayerTimes";

describe("prayer widget schedule snapshot", () => {
  const now = new Date("2026-03-20T08:00:00.000Z");

  it("uses the shared prayer calculation and includes a rolling schedule around today", () => {
    const snapshot = createPrayerWidgetSnapshot(now, { lat: 31.95, lng: 35.91 }, "ar");
    const today = getJordanCalendarDate(now);
    const expectedToday = getPrayerSchedule(today, { lat: 31.95, lng: 35.91 });
    const todayKey = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
    const widgetToday = snapshot.days.find((day) => day.dayKey === todayKey);

    expect(snapshot.timeZone).toBe(JORDAN_TIME_ZONE);
    expect(snapshot.schemaVersion).toBe(1);
    expect(snapshot.days).toHaveLength(16);
    expect(widgetToday?.prayers).toHaveLength(5);
    expect(widgetToday?.prayers.map((prayer) => prayer.timeMs)).toEqual(
      expectedToday.map(([, prayerTime]) => prayerTime.getTime()),
    );
    expect(widgetToday?.prayers.map((prayer) => prayer.name)).toEqual(
      expectedToday.map(([name]) => name),
    );
  });

  it("keeps Friday Jumu'ah naming and localizes prayer labels", () => {
    const arabic = createPrayerWidgetSnapshot(now, null, "ar");
    const english = createPrayerWidgetSnapshot(now, null, "en");
    const fridayArabic = arabic.days.find((day) => new Date(`${day.dayKey}T12:00:00Z`).getUTCDay() === 5);
    const fridayEnglish = english.days.find((day) => day.dayKey === fridayArabic?.dayKey);

    expect(fridayArabic?.prayers[1].name).toBe("الجمعة");
    expect(fridayEnglish?.prayers[1].name).toBe("Jumu'ah");
    expect(english.days[0].prayers[0].name).toBe("Fajr");
  });

  it("uses the Amman fallback for missing or invalid coordinates and never persists coordinates", () => {
    const withoutLocation = createPrayerWidgetSnapshot(now, null, "en");
    const invalidLocation = createPrayerWidgetSnapshot(now, { lat: 200, lng: 200 }, "en");
    const serialized = JSON.stringify(withoutLocation);

    expect(withoutLocation.locationLabel).toBe("Amman default");
    expect(invalidLocation.days).toEqual(withoutLocation.days);
    expect(serialized).not.toContain("31.9539");
    expect(serialized).not.toContain("35.9106");
  });
});
