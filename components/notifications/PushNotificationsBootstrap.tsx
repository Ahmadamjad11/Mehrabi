import { useEffect } from "react";
import { Platform } from "react-native";
import Constants from "expo-constants";
import * as Notifications from "expo-notifications";
import { trpc } from "@/lib/trpc";

export default function PushNotificationsBootstrap() {
  const registerToken = trpc.notifications.register.useMutation();

  useEffect(() => {
    let cancelled = false;

    async function registerForPushNotifications() {
      const platform = Platform.OS;
      if (platform !== "android" && platform !== "ios") return;

      try {
        let permission = await Notifications.getPermissionsAsync();
        if (!permission.granted) {
          permission = await Notifications.requestPermissionsAsync();
        }
        if (!permission.granted) return;

        const projectId =
          Constants.expoConfig?.extra?.eas?.projectId ??
          Constants.easConfig?.projectId;
        if (!projectId) return;

        if (platform === "android") {
          await Notifications.setNotificationChannelAsync("app-updates", {
            name: "تحديثات محرابي",
            importance: Notifications.AndroidImportance.DEFAULT,
          });
        }

        const result = await Notifications.getExpoPushTokenAsync({ projectId });
        if (cancelled) return;

        await registerToken.mutateAsync({
          token: result.data,
          platform,
        });
      } catch {
        console.warn("[PushNotifications] Registration unavailable");
      }
    }

    void registerForPushNotifications();
    return () => {
      cancelled = true;
    };
  }, [registerToken.mutateAsync]);

  return null;
}
