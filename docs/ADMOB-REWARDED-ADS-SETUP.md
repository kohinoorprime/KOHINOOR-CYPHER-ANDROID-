# K-CYPHER Android — AdMob rewarded ads foundation

## Current stage
The foundation registers the AdMob app ID and Google Mobile Ads SDK. The UMP SDK now refreshes consent information on every app launch and presents any required consent form before the hosted dashboard loads. It deliberately does **not** initialize Google Mobile Ads, request ads, display ads, or grant rewards yet.

## Ad unit configuration
- Debug APKs always compile with Google's official test rewarded and App Open ad unit IDs.
- Signed release APKs require two GitHub repository variables: `ADMOB_REWARDED_AD_UNIT_ID` and `ADMOB_APP_OPEN_AD_UNIT_ID`.
- Add the two production ad unit IDs under GitHub repository **Settings → Secrets and variables → Actions → Variables**. These are public ad-unit identifiers, not credentials; do not put service-role keys or other secrets here.
- The release workflow validates both values and refuses to publish a release while either is missing or still points to Google's test unit.

## Development safety
- Use Google's official rewarded test ad unit ID during development: `ca-app-pub-3940256099942544/5224354917`.
- Never click production ads while testing.
- The production rewarded ad unit ID stays out of source until the consent and reward-validation flow is ready.
- Do not grant credits or unlocks from a client-only callback. Reward fulfilment must be verified server-side using AdMob Server-Side Verification (SSV) and an authenticated user/session.

## Required before enabling ad requests
1. Integrate Google User Messaging Platform (UMP) consent flow and request ads only when permitted.
2. Confirm privacy disclosures, age/audience settings, and applicable Google Play / AdMob policy requirements.
3. Add a narrowly scoped rewarded-ad entry point that is optional and clearly explains the reward and skip choice.
4. Implement and test SSV verification on a trusted backend before granting any in-app reward.
5. Add analytics events without collecting unnecessary personal data.
6. Test the Android build and the existing WebView, Firebase Cloud Messaging, file picker, and app updater separately.

## Existing app compatibility
- Application ID remains `com.kohinoor.cypher`.
- Minimum SDK remains 23; target SDK remains 35.
- Existing Firebase Messaging and WebView code is unchanged.
