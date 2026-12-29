import { requireNativeModule } from "expo-modules-core";
import { Platform } from "react-native";

type NativePrayerWidgetsModule = {
  updateSnapshot(snapshotJson: string): void;
};

let nativeModule: NativePrayerWidgetsModule | null = null;

/** Sends a precomputed snapshot to Android's native home-screen widgets. */
export const updatePrayerWidgets = (snapshotJson: string) => {
  if (Platform.OS !== "android") return;

  try {
    nativeModule ??= requireNativeModule<NativePrayerWidgetsModule>("PrayerWidgets");
    nativeModule.updateSnapshot(snapshotJson);
  } catch (error) {
    // Expo Go and web do not include this custom native module. Keep the app usable;
    // native widget behavior is available in a rebuilt Android binary.
    console.warn("Prayer widgets are unavailable in this runtime.", error);
  }
};
