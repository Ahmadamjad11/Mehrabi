import { useCallback, useEffect, useState } from "react";
import { Linking, Modal, Pressable, StyleSheet, Text, View } from "react-native";
import Constants from "expo-constants";

const UPDATE_URL = "https://mehrabi-website.onrender.com/update.json";
const WEBSITE_URL = "https://mehrabi-website.onrender.com/";

type ReleaseInfo = {
  latestVersion: string;
  minimumSupportedVersion?: string;
  mandatory?: boolean;
  releaseNotes?: string;
  websiteUrl?: string;
};

function compareVersions(left: string, right: string) {
  const a = left.split(".").map((part) => Number(part) || 0);
  const b = right.split(".").map((part) => Number(part) || 0);
  for (let index = 0; index < 3; index += 1) {
    const difference = (a[index] ?? 0) - (b[index] ?? 0);
    if (difference !== 0) return difference > 0 ? 1 : -1;
  }
  return 0;
}

export default function AppUpdateChecker() {
  const [release, setRelease] = useState<ReleaseInfo | null>(null);
  const [required, setRequired] = useState(false);

  const checkForUpdate = useCallback(async () => {
    try {
      const response = await fetch(UPDATE_URL, {
        headers: { Accept: "application/json" },
        cache: "no-store",
      });
      if (!response.ok) return;

      const data = await response.json() as ReleaseInfo;
      if (!/^\d+\.\d+\.\d+$/.test(data.latestVersion ?? "")) return;

      const installedVersion = Constants.expoConfig?.version ?? "0.0.0";
      if (compareVersions(data.latestVersion, installedVersion) <= 0) {
        setRelease(null);
        return;
      }

      const minimumVersion = data.minimumSupportedVersion ?? data.latestVersion;
      const isRequired = data.mandatory === true &&
        compareVersions(installedVersion, minimumVersion) < 0;

      setRequired(isRequired);
      setRelease(data);
    } catch {
      // Update checks are best-effort and must never block normal app startup.
    }
  }, []);

  useEffect(() => {
    void checkForUpdate();
  }, [checkForUpdate]);

  const openWebsite = async () => {
    const url = release?.websiteUrl?.startsWith("https://")
      ? release.websiteUrl
      : WEBSITE_URL;
    try {
      await Linking.openURL(url);
    } catch {
      // Keep the update prompt visible if the website cannot be opened.
    }
  };

  return (
    <Modal
      visible={Boolean(release)}
      transparent
      animationType="fade"
      onRequestClose={() => {
        if (!required) setRelease(null);
      }}
    >
      <View style={styles.overlay}>
        <View style={styles.card}>
          <Text style={styles.title}>يتوفر تحديث جديد لمحرابي</Text>
          <Text style={styles.version}>الإصدار {release?.latestVersion}</Text>
          <Text style={styles.description}>
            {release?.releaseNotes || "حدّث محرابي للاستفادة من أحدث التحسينات."}
          </Text>
          {required && (
            <Text style={styles.required}>هذا التحديث مطلوب لمتابعة استخدام التطبيق.</Text>
          )}
          <Pressable style={styles.updateButton} onPress={() => void openWebsite()}>
            <Text style={styles.updateButtonText}>تحديث محرابي</Text>
          </Pressable>
          {!required && (
            <Pressable style={styles.laterButton} onPress={() => setRelease(null)}>
              <Text style={styles.laterText}>لاحقاً</Text>
            </Pressable>
          )}
        </View>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  overlay: {
    flex: 1,
    backgroundColor: "rgba(4, 18, 30, 0.72)",
    justifyContent: "center",
    alignItems: "center",
    padding: 24,
  },
  card: {
    width: "100%",
    maxWidth: 420,
    backgroundColor: "#FFFFFF",
    borderRadius: 22,
    padding: 24,
    alignItems: "center",
    gap: 13,
  },
  title: {
    color: "#102D4A",
    fontSize: 21,
    fontWeight: "900",
    textAlign: "center",
  },
  version: {
    color: "#B87914",
    fontSize: 15,
    fontWeight: "800",
  },
  description: {
    color: "#667786",
    fontSize: 14,
    lineHeight: 23,
    textAlign: "center",
  },
  required: {
    color: "#C14D45",
    fontSize: 13,
    fontWeight: "800",
    textAlign: "center",
  },
  updateButton: {
    width: "100%",
    minHeight: 50,
    borderRadius: 13,
    backgroundColor: "#168B75",
    alignItems: "center",
    justifyContent: "center",
    marginTop: 5,
  },
  updateButtonText: {
    color: "#FFFFFF",
    fontSize: 15,
    fontWeight: "900",
  },
  laterButton: {
    padding: 10,
  },
  laterText: {
    color: "#667786",
    fontSize: 14,
    fontWeight: "700",
  },
});
