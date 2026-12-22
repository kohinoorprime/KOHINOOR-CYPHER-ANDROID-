# KOHINOOR CYPHER Android

This repository builds an Android WebView wrapper for the K-CYPHER website.

- **Application ID:** `com.kohinoor.cypher`
- **Start URL:** `https://kohinoorprime.github.io/K-CYPHER-/`
- **Architecture:** Android shell + remotely hosted website
- **Network:** Internet required; dashboard data is fetched by the website.

## Build an APK

1. Open the repository's **Actions** tab.
2. Select **Build KOHINOOR CYPHER APK** and choose **Run workflow**, or push a change to `main`.
3. Open the completed workflow run.
4. Download the `KOHINOOR-CYPHER-APK` artifact and extract the ZIP.
5. The output is a **debug APK for testing**, not a signed Play Store release.

## App branding

The Android launcher icon uses the new silver-and-electric-blue KOHINOOR CYPHER emblem in `app/src/main/res/drawable-nodpi/kohinoor_launcher.webp`.

## Important behaviour

Website updates appear in the app after the website is published; an APK rebuild is not normally needed for website-only changes. The app keeps JavaScript and DOM storage enabled because the dashboard uses them, but disables local-file access, mixed HTTP content, and untrusted navigation. External HTTPS pages open in the device browser.

## Security and limitations

- Do not enter exchange passwords, API keys, recovery phrases, or payment details in this app.
- The app is an educational market dashboard. Its signals are estimates and do not guarantee results.
- The current workflow creates a debug artifact. A separately managed signing key and a reviewed release workflow are required before distributing a production APK.
- Market data and news depend on third-party services and an internet connection.

## Direct APK updates

- Website-only changes appear in the app after GitHub Pages publishes; they do not require an APK update.
- Native Android updates are checked against the latest public GitHub Release when the app starts. The app downloads the release APK, verifies its SHA-256 checksum, and opens Android's package installer. Android still requires the user to approve installation.
- Before publishing a native update, increase both `versionCode` and `versionName` in `app/build.gradle`, then push a version tag such as `v1.2.0`. The tag workflow builds a signed release APK and publishes `app-release.apk` plus `update.json`.

### One-time signing setup

In GitHub repository **Settings → Secrets and variables → Actions**, add these repository secrets:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Create and securely back up the release keystore outside the repository. Never commit the keystore or share its passwords in chat. The same keystore must be used for every future release; losing it prevents Android from accepting updates over the installed app.

The current CI debug APK is not a stable release-signed build. The first signed release may therefore require removing the old test APK and installing the first signed release once. Removing the old app can clear app-local session data, so make sure account access is available before doing that.
