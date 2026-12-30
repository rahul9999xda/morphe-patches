# Telegram 13.5.0 telemetry manifest compatibility

## Evidence
Telegram Android 13.5.0 build 74941 and Telegram Web 13.5.0 build 74949 were freshly disassembled from all four DEX files each. Neither DEX set contains Firebase Analytics or Crashlytics class descriptors.

## Change
The existing opt-in, manifest-only telemetry patch now includes both 13.5.0 compatibility targets while retaining 13.4.6 support. It writes the standard Firebase Analytics / Crashlytics collection-disable metadata only. It does not alter Telegram traffic, push registration, StatsController, Firebase Installations, sign-in, or any runtime methods.

## Verification
`tools/verify_telegram1350_analytics_manifest.py` checks the four metadata keys and scans the Android/Web smali trees for bundled Firebase Analytics / Crashlytics classes.

## Limits
Static DEX presence/absence and source verification only. No Gradle build, patcher execution, APK rebuild, or device regression test is claimed. The patch remains disabled by default.
