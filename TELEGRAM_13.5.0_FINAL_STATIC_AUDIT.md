# Telegram 13.5.0 migration — final static audit

## APK inputs
The audit used the two supplied APKs:
- Android: package `org.telegram.messenger`, version `13.5.0`, versionCode `74941`.
  SHA-256: `b506705ac123d3bf6d3f17aeecf76337a0ee77e196ff9985bba894299b5c372c`.
- Telegram Web: package `org.telegram.messenger.web`, version `13.5.0`, versionCode `74949`.
  SHA-256: `6c14dc1eaea56bb7bd042ec89b97cec667a442caffb85225686c2e8be6e59be9`.

All four DEX files were disassembled for each APK: 22,180 Android class definitions and 22,178 Web class definitions were inspected.

## Compatibility and fingerprints
- `Constants.kt` contains only the two 13.5.0 target compatibility entries: Telegram Android 74941 and Telegram Web 74949.
- No 13.4.6 or version-number-specific fingerprint names remain in `TelegramFingerprints.kt`.
- Fingerprint names are platform-scoped as `TelegramAndroid…Fingerprint` and `TelegramWeb…Fingerprint`; definitions with identical complete owner/signature/filter are shared. Platform-specific definitions remain only where the obfuscated class owner, parameter type, or method name differs between the APKs.
- The fingerprint file has 124 uniquely named definitions.

## Static DEX checks completed
- Premium: Android `Lra7;->J2(Lknc;)Z`, `Llte;->p()Z`, `Llte;->n()Z`; Web `Lra7;->J2(Lioc;)Z`, `Lsue;->p()Z`, `Lsue;->n()Z`. All three client-side Premium gates are mapped in both APKs.
- Registered API credentials: all six APP_ID byte reads per APK are accounted for; the obsolete three-read assertion was corrected.
- Authentication/integrity: CodeSettings, BuildVars, SafetyNet and ConnectionsManager certificate-hash routes checked for Android and Web.
- Anti-delete: update-array deletion maps, push remote-delete route, map getter/remover and secret-chat delete queue checked.
- Anti-disappearing/timed media: MessageObject TTL classifier/dialog resolver, SecretMediaViewer `j0/q0` expiry callback, and scoped `messages_v2` cleanup mapping checked. The cleanup guard now preserves the receiver and uses a v22 register proven dead until its stock initialization.
- Morphe Settings: native Settings builder/click/factory/binder, NotificationCenter, MessageObject, AccountInstance, SendMessagesHelper and startup paths checked.
- Morphe chat picker: Android `UserConfig lte.w0`, Web `sue.w0`; shared MessagesController `ra7.w1/b2/O0`; Android dialog base `slb`, Web `pmb`; user/chat fields and folder-list hierarchy checked.
- Background keep-alive: both APKs confirm `UserConfig.w0`, AccountInstance factory, ConnectionsManager `getInstance(int)` and `setPushConnectionEnabled(boolean)`, and Telegram's `startPushService`/NotificationsService routes. Stale 13.4.6 UserConfig class/field mappings were removed from the extension.
- Protected forward, screenshot notification, content restriction bypass, channel switching, voice-to-music, download boost, stories-read suppression, typing suppression, auto-update suppression and sponsored-message removal mappings checked.
- Neither APK contains Firebase Analytics, Crashlytics or App Center DEX classes; the optional analytics patch remains manifest-only and disabled by default.

## Scope and validation boundary
All changes are pushed to `telegram-13.5.0-migration`. The `test` and `dev` branches were not modified.

This is a static DEX/fingerprint/runtime-mapping audit. No Gradle build, Morphe patcher execution, rebuilt APK, or on-device regression test is claimed. Those remain required before merging this migration into `test` or `dev`.
