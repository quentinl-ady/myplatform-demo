# Invoices apps for payment terminals

Two Android apps for Adyen Android payment terminals. Staff see the invoices of the store the terminal belongs to, collect them on the terminal and refund the paid ones.

- **`app`** (*Invoices*): native Compose screens.
- **`web`** (*Invoices Web*): the `/terminal` page of the web app in a WebView, so its screens change without a new APK.

Both call the backend under `/api/terminals/{terminalId}`.

## How it works

- **No login**: the terminal ID (POIID, e.g. `S1F2-000158213200001`) is the device name of the terminal. The backend finds its store with the Management API, then the business that owns the store.
- **Collect**: the backend sends a Terminal API `PaymentRequest` (cloud, sync) and waits up to 180 s for the result.
- **Refund**: a referenced refund (`ReversalRequest`) of what is left, confirmed by the `REFUND` webhook.
- When the result is lost, the app shows *Status unknown*; the `AUTHORISATION` webhook settles the invoice.

## Build

Requirements: JDK 17 and the Android SDK, platform 34 (`sdk.dir` in `local.properties`, or `ANDROID_HOME`).

```bash
cd android-terminal
./gradlew testDebugUnitTest   # JVM tests of both apps
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk, web/build/outputs/apk/release/web-release.apk
```

| Gradle property | App | Default |
|---|---|---|
| `backendUrl` | `app`, `web` | `https://myplatform-demo.onrender.com` (`app`), the backend of the web app (`web`) |
| `webAppUrl` | `web` | `https://myplatform-demo.vercel.app` |

For example `./gradlew assembleRelease -PbackendUrl=http://192.168.1.20:8080`. The URLs and the terminal ID can also be changed in the Settings of each app.

Raise `appVersionCode` / `webVersionCode` in `gradle.properties` before each upload: a terminal only updates to a higher `versionCode`.

## Signing

Without `keystore.properties`, release builds are signed with the debug key, which is fine for a TEST account. To use your own key (both files are git-ignored):

```bash
keytool -genkeypair -v -keystore release.jks -alias terminal -keyalg RSA -keysize 2048 -validity 10000
```

```properties
# android-terminal/keystore.properties
storeFile=release.jks
storePassword=…
keyAlias=terminal
keyPassword=…
```

## Deploy on the terminals

1. Customer Area > **Devices** > **Terminal apps** > **Upload app**. The APK goes from *Processing* to *Ready* (up to an hour).
2. Install it from the Customer Area, or with the Management API (`POST /v3/terminals/scheduleActions`, action `InstallAndroidApp`).
3. The terminal installs the app at its next maintenance call.

The terminal must be assigned to a store created by the platform. See the [Android app requirements](https://docs.adyen.com/point-of-sale/android-terminals/app-requirements).

## Run on an emulator or a phone

Terminals have no debug mode: test the screens on an emulator or a phone (Android 9+), and the payments on a real terminal.

```bash
./gradlew installDebug        # or :web:installDebug
```

In Settings, set the backend URL (`http://10.0.2.2:8080` for a backend on the emulator's computer), the web app URL for `web` (`http://10.0.2.2:4200`), and the ID of a terminal in one of your stores.

## WebView app notes

- It opens `{web app URL}/terminal?terminalId=…&api={backend URL}&app=android`.
- It needs WebView 101 or later (the web app targets Chrome 101). With an older one, the app says so and offers *Open anyway*.
- On Verifone terminals it needs the `com.verifone.permission.EXTERNAL_WEBVIEW` permission, which it declares.
- Deploy the web app first: without the `/terminal` page, the app stays on its error screen.

## Limits

- No authentication: knowing a terminal ID is enough to list its invoices and start a payment. Fine for a TEST demo only.
- Refunds give back the whole remaining amount: no partial refunds.
- No receipts.
