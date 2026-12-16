# KOHINOOR CYPHER Android wrapper

This Android project opens the existing live website inside an Android WebView.

- App label: KOHINOOR CYPHER
- Package: `com.kohinoor.cypher`
- Start URL: `https://kohinoorprime.github.io/K-CYPHER-/`
- Launcher icon: based on the logo embedded in the supplied HTML.

## Build an APK using GitHub Actions (phone-friendly)
1. Create a new GitHub repository and upload the contents of this folder (not the outer folder itself) to its `main` branch.
2. Open the repository's **Actions** tab and enable workflows if prompted.
3. Open the workflow **Build KOHINOOR CYPHER APK** and tap **Run workflow** (or wait for the first push build).
4. When the run completes successfully, open that run and download the `KOHINOOR-CYPHER-APK` artifact.
5. Extract the downloaded artifact ZIP and install `app-debug.apk` on your Android phone. Android may ask you to allow installs from that browser/file manager.

The app requires internet access and loads the live website URL above. Changes published to that website will appear in the app without rebuilding it.
