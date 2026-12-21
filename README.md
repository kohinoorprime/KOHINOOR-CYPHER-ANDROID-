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
