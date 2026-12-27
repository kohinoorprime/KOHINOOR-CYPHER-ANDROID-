# KOHINOOR CYPHER Android

This repository builds the native Android shell for the K-CYPHER website.

- **Application ID:** `com.kohinoor.cypher`
- **Start URL:** `https://kohinoorprime.github.io/K-CYPHER-/`
- **Architecture:** Kotlin Android shell + remotely hosted K-CYPHER website
- **Network:** Internet required for the live dashboard, cloud account and market data.

## Native features

- Hardened WebView configuration: JavaScript/DOM storage for the dashboard, blocked local-file/content access and mixed content, HTTPS-only app navigation, external HTTPS links opened outside the WebView, Safe Browsing where supported, and SSL certificate errors rejected.
- Native document picker for supported WebView file uploads.
- Firebase Cloud Messaging token handling and Android notification channel.
- UMP consent refresh on launch and native Privacy Options bridge.
- Consent-gated AdMob App Open, adaptive banner, navigation interstitial and rewarded-ad presentation.
- App Open ads have a three-hour minimum display interval; navigation interstitials are frequency-capped. Ads are requested only when the consent SDK says they are allowed.
- Reward unlocks rely on verified server-side AdMob SSV and Supabase entitlements; the client-side earned callback does not grant access.
- Native app updater checks public GitHub Releases and verifies the APK SHA-256 before opening Android's installer. Android still requires the user to approve installation.

## Build a debug APK

1. Open the repository's **Actions** tab.
2. Select **Build KOHINOOR CYPHER APK** and choose **Run workflow**, or push a change to `main`.
3. Open the completed workflow run.
4. Download the `KOHINOOR-CYPHER-APK` artifact and extract the ZIP.
5. This is a **debug APK for testing**. Debug builds use Google's official test ad-unit IDs.

## Signed production release

The workflow builds a signed release APK only when a version tag matching `v*` is pushed. Before publishing:

1. Increase both `versionCode` and `versionName` in `app/build.gradle`.
2. In repository **Settings → Secrets and variables → Actions → Variables**, configure the four active production ad-unit variables:
   - `ADMOB_APP_OPEN_AD_UNIT_ID`
   - `ADMOB_BANNER_AD_UNIT_ID`
   - `ADMOB_INTERSTITIAL_AD_UNIT_ID`
   - `ADMOB_REWARDED_AD_UNIT_ID`

   `ADMOB_REWARDED_INTERSTITIAL_AD_UNIT_ID` is optional because no Rewarded Interstitial manager is currently implemented. Configure it only when that ad format is added.
3. In repository **Settings → Secrets and variables → Actions → Secrets**, configure:
   - `ANDROID_KEYSTORE_BASE64`
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS`
   - `ANDROID_KEY_PASSWORD`
4. Push the reviewed version tag (for example, `v1.3.0`) to trigger the signed release workflow.

The same release keystore must be used for every future release. Keep it securely backed up outside GitHub source control. Never commit the keystore or share its passwords in chat. If the installed test APK uses a different signing key, the first signed release may require removing the test APK and installing the signed release; removing the app can clear local session data.

## Branding and compatibility

The existing launcher and splash assets are preserved in `app/src/main/res`. Do not replace the approved logo without approval. Current Android compatibility values are defined in `app/build.gradle`; keep the application ID stable so installed users can receive compatible updates.

## Testing still required

A passing Actions build confirms compilation and artifact creation, not device behaviour or production ad serving. Verify UMP form and Privacy Options, three-hour App Open timing, banner/interstitial behaviour, rewarded SSV callback and entitlement state, WebView navigation, file picker, FCM delivery, and updater installation on a real Android device.

Never enter exchange passwords, API keys, recovery phrases or payment details in this app. K-CYPHER analysis and practice modes are educational; they do not execute live exchange orders.
