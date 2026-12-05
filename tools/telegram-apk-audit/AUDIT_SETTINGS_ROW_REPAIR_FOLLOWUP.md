# Morphe Settings row insertion follow-up

Date: 2026-12-05

## User-visible result

The user's screenshot from Telegram Android 13.4.3 still shows no Morphe Settings entry in the native Settings tab. The previously uploaded test.1.1.16 APK had the Morphe Settings patch fail, so it was built without the injected row; its missing entry is expected and does not validate the later source fix.

## Source changes pushed

1. `TelegramMorpheSettingsPatch.kt`
   - Keeps the 13.4.3 Android target at `Lkn8;->H(Lorg/telegram/ui/ActionBar/e;)[Ljn8;`.
   - Accepts the actual `RETURN_OBJECT` exit count instead of requiring four.
   - After injecting `appendAndroidSettingsItem` at every return, scans the mutable method and requires exactly one helper call per original exit. This prevents the patch from reporting success if the hook was not emitted.

2. `MorpheSettingsEntry.java`
   - Prefers a native row with a Runnable callback as the template.
   - Falls back to the first usable titled native row if this build's rows do not expose a Runnable in the expected field, rather than silently rejecting the whole array.
   - Logs an explicit success message with the before/after row count; logs any reflection/construction failure with its stack trace.

## Commits

- `8d130de32c895839ba270c189a40d5c4a5dc8386` — resilient Android row-template selection and success logging
- `12d362b5e666b6719f8b0b5ae17d1ebd590f1dc3` — verify emitted Android row hook in mutable DEX

## Verification limits

- These source changes have been pushed to `test`.
- No Gradle build or patcher execution has been performed in this environment.
- `.github/workflows/build-test-mpp.yml` supports only `workflow_dispatch`; no dispatch action is available here.
- The next APK must be patched with the newly built MPP. Verify that the row appears in Telegram's native Settings screen and that tapping it opens `MorpheSettingsActivity`.
- If it remains absent, collect logcat filtered for `MorpheSettingsEntry`; the new log distinguishes successful array append from context, field, or constructor failures.
- This is not yet a confirmed runtime fix. The exact Settings screen consumer/call path still requires verification in the rebuilt APK/device.
