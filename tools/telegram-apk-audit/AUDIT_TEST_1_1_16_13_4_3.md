# Telegram 13.4.3 test.1.1.16 APK audit

Date: 2026-12-05

## Artifact

- File: `Telegram-v13.4.3-rahul9999xda_Morphe_Patches-vtest.1.1_16.apk`
- SHA-256: `87ed442d51515bdbbb0a3ee76213eb62cad6ffe22e8366851ce2e4a206074668`
- APK contains six DEX files. The original app code is distributed across the DEX set; extension code is present in the later DEX files.

## Morphe Settings failure — confirmed

The Android Settings row-array builder is `Lkn8;->H(Lorg/telegram/ui/ActionBar/e;)[Ljn8;`.

| Check | Clean 13.4.3 | Uploaded test.1.1.16 |
|---|---:|---:|
| Registers | 164 | 164 |
| Instruction code units | 5,827 | 5,827 |
| RETURN_OBJECT exits | 1 | 1 |

The uploaded binary's `Lkn8.H` body is unchanged from clean Telegram. It has no call to `MorpheSettingsEntry.appendAndroidSettingsItem`. `ProfileActivity.createView(Context)` is also unchanged (3,772 code units in both binaries), with no profile-entry injection. The extension helper class exists in the APK, but the failed Settings patch did not wire it into the native Settings row builder.

This exactly matches the reported patcher exception: the patch expected four return sites but the selected Android method has one. The source correction is already present on the `test` branch at commit `46a6280c457bd33142ae5c46121507109363a356`: it validates that at least one `RETURN_OBJECT` exists and instruments every actual return site. The uploaded APK predates that source correction; rebuild from the current `test` branch to test it. The source correction has not yet been verified by a new patcher run.

## Anti-Delete — bytecode-width regression is absent in this APK

### Remote delete update dispatcher

The Android dispatcher `Ld87;->X3(ArrayList, ArrayList, ArrayList, boolean, int)Z` has the same 7,913 instruction code units in clean and patched DEX. The patched method contains two `Lbd6;->l(J)V` delete-map removals; its `ArrayList.addAll(Collection)` calls fall from eight to six. Register count and input/output register layout are unchanged (105 registers, 6 input words, 24 output words).

### Push delete-notification callback

The push handler `PushListenerController.lambda$processRemoteMessage$6(String, String, long)` has 10,314 instruction code units in both clean and patched DEX. Its register layout and try-item count are unchanged (90 registers, 4 input words, 10 output words, 73 try items).

In clean DEX there are two calls to `Lxk7;->M(Lbd6;, boolean)V`. In test.1.1.16, the first (delete-notification) call is replaced by exactly three one-code-unit NOPs, and the second call remains. This confirms the old one-NOP/two-code-unit-shrink defect seen in test.1.1.14 is fixed in test.1.1.16.

The inspected Android Anti-Delete changes preserve the affected method lengths and try-item count. This rules out the previously identified push-callback width shrink in this artifact, but does not prove the patch is free of every runtime failure or explain the reported startup force-close. No device execution or crash log was included in the artifact, so the remaining startup crash cannot be attributed safely from static DEX evidence alone.

## Next verification

1. Rebuild/patch from the current `test` branch after commit `46a6280`, then confirm the native Settings row appears and opens Morphe Settings.
2. If Anti-Delete still force-closes on that rebuilt APK, capture the first `FATAL EXCEPTION` block from logcat (including the full stack trace). The current test.1.1.16 binary does not reproduce the known width-shrink defect, so another speculative hook change is not justified.
3. No Gradle build, patcher run from the repaired source, or device runtime test is claimed by this audit.
