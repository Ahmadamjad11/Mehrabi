
 // Load environment variables with proper priority (system > .env)
import "./scripts/load-env.js";
import type { ExpoConfig } from "expo/config";

const rawBundleId = "space.manus.wenausalli.t146334081328518";

const bundleId =
  rawBundleId
    .replace(/[-_]/g, ".")
    .replace(/[^a-zA-Z0-9.]/g, "")
    .replace(/\.+/g, ".")
    .replace(/^\.+|\.+$/g, "")
    .toLowerCase()
    .split(".")
    .map((segment) =>
      /^[a-zA-Z]/.test(segment) ? segment : "x" + segment
    )
    .join(".") || "space.manus.app";

const timestamp = bundleId.split(".").pop()?.replace(/^t/, "") ?? "";
const schemeFromBundleId = `manus${timestamp}`;

const env = {
  appName: "محرابي",
  appSlug: "mihrabi",
  logoUrl: "",
  scheme: schemeFromBundleId,
  iosBundleId: bundleId,
  androidPackage: bundleId,
};

const publicRuntime = {
  oauthPortalUrl:
    process.env.MANUS_OAUTH_PORTAL_URL ??
    process.env.VITE_OAUTH_PORTAL_URL ??
    process.env.EXPO_PUBLIC_OAUTH_PORTAL_URL ??
    "",
  oauthServerUrl:
    process.env.MANUS_OAUTH_API_URL ??
    process.env.OAUTH_SERVER_URL ??
    process.env.EXPO_PUBLIC_OAUTH_SERVER_URL ??
    "",
  appId:
    process.env.MANUS_PROJECT_ID ??
    process.env.VITE_APP_ID ??
    process.env.EXPO_PUBLIC_APP_ID ??
    "",
  apiBaseUrl:
    process.env.EXPO_PUBLIC_API_BASE_URL ??
    "https://mehrabi-dvz6xk8x.manus.space",
};

const androidAdMobAppId = process.env.EXPO_PUBLIC_ADMOB_ANDROID_APP_ID?.trim() ?? "";
const configureAndroidAdMob =
  process.env.EXPO_PUBLIC_ADMOB_ENABLED === "true" &&
  process.env.EAS_BUILD_PLATFORM !== "ios" &&
  /^ca-app-pub-\d+~\d+$/.test(androidAdMobAppId);
const adMobPlugin: [string, { androidAppId: string; delayAppMeasurementInit: boolean }] | null =
  configureAndroidAdMob
    ? [
        "react-native-google-mobile-ads",
        { androidAppId: androidAdMobAppId, delayAppMeasurementInit: true },
      ]
    : null;

const config: ExpoConfig & { logoUrl: string } = {
  logoUrl: "https://files.manuscdn.com/user_upload_by_module/session_file/310519664032199208/lHznBaREXRXrJYDO.png",
  name: env.appName,
  slug: env.appSlug,
  version: "1.0.15",

  extra: {
    ...publicRuntime,
    eas: {
      projectId: "65020099-6113-42e0-bddc-042a95647ade",
    },
  },

  orientation: "portrait",
  icon: "./assets/images/icon.png",
  scheme: env.scheme,
  userInterfaceStyle: "automatic",

  ios: {
    supportsTablet: true,
    bundleIdentifier: env.iosBundleId,
    infoPlist: {
      ITSAppUsesNonExemptEncryption: false,
    },
  },

  android: {
    googleServicesFile: "./google-services.json",
    versionCode: 10015,
    adaptiveIcon: {
      backgroundColor: "#102D4A",
      foregroundImage: "./assets/images/android-icon-foreground.png",
      backgroundImage: "./assets/images/android-icon-background.png",
      monochromeImage: "./assets/images/android-icon-monochrome.png",
    },
    predictiveBackGestureEnabled: false,
    package: env.androidPackage,
    permissions: ["POST_NOTIFICATIONS", "SCHEDULE_EXACT_ALARM"],
    intentFilters: [
      {
        action: "VIEW",
        autoVerify: true,
        data: [
          {
            scheme: env.scheme,
            host: "*",
          },
        ],
        category: ["BROWSABLE", "DEFAULT"],
      },
    ],
  },

  web: {
    bundler: "metro",
    output: "static",
    favicon: "./assets/images/favicon.png",
  },

  plugins: [
    ["expo-secure-store", { configureAndroidBackup: true }],
    "@react-native-firebase/app",
    "expo-asset",
    "expo-router",
    [
      "expo-notifications",
      {
        icon: "./assets/images/notification-icon.png",
        color: "#D4AF37",
        sounds: ["./assets/mehrabi_reminder.wav"],
      },
    ],
    [
      "expo-location",
      {
        locationWhenInUsePermission:
          "نستخدم موقعك لعرض أماكن الصلاة القريبة منك.",
      },
    ],
    [
      "expo-audio",
      {
        microphonePermission:
          "Allow $(PRODUCT_NAME) to access your microphone.",
      },
    ],
    [
      "expo-video",
      {
        supportsBackgroundPlayback: true,
        supportsPictureInPicture: true,
      },
    ],
    [
      "expo-splash-screen",
      {
        image: "./assets/images/splash-icon.png",
        imageWidth: 200,
        resizeMode: "contain",
        backgroundColor: "#F7F9FA",
        dark: {
          backgroundColor: "#102D4A",
        },
      },
    ],
    [
      "expo-build-properties",
      {
        android: {
          buildArchs: ["armeabi-v7a", "arm64-v8a"],
          minSdkVersion: 24,
        },
      },
    ],
    ...(adMobPlugin ? [adMobPlugin] : []),
  ],

  experiments: {
    typedRoutes: true,
    reactCompiler: true,
  },
};

export default config;
