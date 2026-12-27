# K-CYPHER Android — AdMob and rewarded-access setup

## Current implementation status (checked 2026-12-27)

The Android `main` branch contains:
- UMP consent refresh on every app launch and a native Privacy Options bridge.
- Consent-gated App Open ads with a three-hour minimum interval.
- Consent-gated adaptive banner ads and navigation interstitial ads (10-minute minimum interval; only considered on the Community navigation transition, and navigation continues when no ad is ready).
- A native rewarded-ad manager that sets AdMob SSV `user_id` and `custom_data` values.
- A client callback that is informational only; it does not grant access.

The Web repository contains the reward attempt/entitlement UI and SSV backend. Supabase currently has the `reward_claims_ledger` migration applied and the `reward-attempt`, `reward-entitlement`, and `admob-ssv` Edge Functions active.

**Production activation is not yet verified.** Supabase custom AdMob secrets, the AdMob Console SSV callback and reward values, a successful verified test callback, a signed production APK, and real-device end-to-end testing remain outstanding.

## Known AdMob identifiers

- AdMob App ID: `ca-app-pub-9927158861754898~4399890210`
- App Open ad unit: `ca-app-pub-9927158861754898/5124447394`
- Rewarded ad unit: `ca-app-pub-9927158861754898/3450128448`

The Banner and Interstitial ad-unit IDs must be confirmed in AdMob Console before the signed release gate can pass. Rewarded Interstitial is not currently implemented or required.

## Android build configuration

Debug builds always compile with Google's official test ad units. Never use a production ad unit to test or click a production ad.

The signed-release workflow requires these four repository **Actions Variables** (not secrets):

- `ADMOB_APP_OPEN_AD_UNIT_ID`
- `ADMOB_BANNER_AD_UNIT_ID`
- `ADMOB_INTERSTITIAL_AD_UNIT_ID`
- `ADMOB_REWARDED_AD_UNIT_ID`

`ADMOB_REWARDED_INTERSTITIAL_AD_UNIT_ID` is an optional reserved variable; no current Android ad manager uses that format.

It also requires these repository **Actions Secrets**:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

The release workflow requires the four active AdMob IDs and all four signing secrets before building. The Rewarded Interstitial ID remains optional until that format is implemented. A successful debug APK run does not validate production variables or signing secrets.

## Supabase Functions secrets

In the Supabase project `ojiuppelwaaqtrdhryly`, open **Project → Edge Functions → Secrets** and configure:

- `ADMOB_REWARDED_AD_UNIT_ID` — Android SDK rewarded ad-unit ID.
- `ADMOB_SSV_AD_UNIT_ID` — the exact value of the `ad_unit` parameter in AdMob's signed SSV callback. Confirm it using AdMob's test callback tooling; do not use the App ID or guess.
- `ADMOB_SSV_REWARD_ITEM` — exact Reward item text configured on the AdMob rewarded ad unit.
- `ADMOB_SSV_REWARD_AMOUNT` — exact positive reward amount configured on that ad unit.
- `K_CYPHER_ALLOWED_ORIGINS` — `https://kohinoorprime.github.io` for the production website origin.

Keep all Supabase server keys and signing credentials in their respective secret stores. Never paste secret values into chat, HTML, Android source, or Git.

## AdMob Server-Side Verification callback

Set this callback URL on the AdMob Rewarded ad unit:

`https://ojiuppelwaaqtrdhryly.supabase.co/functions/v1/admob-ssv`

The SSV handler verifies Google's ECDSA signature and then calls the atomic reward-ledger RPC. The database compares the callback user, nonce, ad-unit value, reward item, reward amount and timestamp with the server-created attempt. A client-side SDK callback cannot mint a reward.

## Verification sequence

1. Confirm the Reward item and Reward amount in the AdMob rewarded ad-unit settings.
2. Configure the five Supabase custom secrets above.
3. Save the SSV callback URL in AdMob.
4. Trigger an AdMob test callback and confirm that exactly one verified ledger claim is created.
5. Confirm duplicate transaction IDs/nonces do not create duplicate access.
6. Build and install a signed release using a test device; verify UMP, Privacy Options, App Open timing, rewarded presentation, and entitlement refresh.
7. Verify live ad serving/policy status in AdMob Console before calling production ads active.

Do not click production ads during testing. A configured unit ID or a successful debug build is not proof that AdMob is serving ads or generating revenue.
