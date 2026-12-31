# K-CYPHER Native Android Integration Plan

## Decision

Reuse the existing website Supabase authentication flow as the single source of truth. Do not create a second native password store or copy access/refresh tokens through a JavaScript bridge.

The current Android launcher is a hardened WebView that loads the K-CYPHER website. The website already provides:
- Supabase sign-up, email/password sign-in and sign-out.
- Persistent Supabase JS session restoration.
- Cloud user-data sync and Realtime updates.
- Watchlist, alerts, profile, practice and journal sync.

The Supabase project `kohinoor-cypher` is active in `ap-south-1`. Existing public tables include `user_data`, `chat_profiles`, `chat_messages`, `community_rooms`, `community_posts`, and `community_comments`; RLS is enabled on the inspected public tables. No database schema or policies are changed by this plan.

## Target Android flow

1. Keep `MainActivity` as the launcher and preserve the existing animated intro, sign-in UI, WebView hardening, Firebase push, file picker, UMP, AdMob, updater and back handling.
2. Let the existing website finish sign-in and restore its Supabase session inside the trusted WebView origin.
3. Only after the website confirms an authenticated session, signal the native shell using a narrowly scoped bridge. Do not pass passwords, access tokens, refresh tokens, publishable keys or arbitrary URLs through the bridge.
4. Open a dedicated native Compose dashboard Activity. It can display public market data without needing a second auth client.
5. Route account, community and any authenticated write operations back to the existing trusted WebView experience until native data operations have been implemented and tested against the same user session.
6. On sign-out, return to the WebView account flow. Do not leave an authenticated-looking native screen active.
7. If native launch or the bridge fails, the existing WebView remains the working fallback.

## Bridge security requirements

- Accept bridge calls only from the exact HTTPS K-CYPHER Pages origin already allowlisted by `MainActivity`.
- Expose only fixed actions such as opening the native dashboard and returning to the web account/community pages.
- Never accept a destination URL, credential, JWT, or arbitrary JavaScript from page input.
- Keep Android's existing external-link allowlist and SSL error cancellation.
- Do not enable file access, mixed content, or universal file URL access.
- Ensure the Compose Activity is not an exported launcher entry point.

## Native feature boundaries for this phase

- Home and public market list: native Compose.
- Trade indicators: informational scaffold until chart data and calculations are validated.
- Community, profile and account: route to existing authenticated web modules; do not create a second community or account.
- Watchlist writes, posts, comments, messaging and profile edits: remain on existing web flow until native Supabase session and RLS tests are complete.

## Verification gates

1. Debug build succeeds after each integration change.
2. Test signed-out launch, sign-in, session restoration, native dashboard open, back-to-web, sign-out and app relaunch.
3. Confirm FCM token delivery, notification tap routing, file picker, UMP privacy options, app-open/banner/rewarded ad lifecycle and updater still work.
4. Verify Android navigation separately from the website.
5. Test authenticated operations against existing RLS policies using a non-production test account.
6. Do not merge, release, or deploy until the user approves after test results are reported.

## Current verified state

- Android branch: `feature/native-compose-foundation-2027-01-01`.
- Draft PR: #15.
- Compose foundation and public Top 100 market feed compile in the Debug APK workflow.
- MainActivity is still the existing WebView shell; the Compose screen is not yet connected to launcher navigation.
- No production APK, merge, deployment, database mutation, or secret/key change is part of this plan.
