# Telegram 13.4.3 Morphe Settings + Anti-Delete repair audit

Date: 2026-12-04
Branch: `test`
Clean APKs inspected:

| Variant | Build | SHA-256 |
|---|---:|---|
| Telegram Android | 74031 | `a4af3153cfd5b3d36838e259a4ac5198008c6f8895f06185cfc99325dea4014c` |
| Telegram Web | 74039 | `47b9e566892ce70e25002c64012400d80d088a8e857fb4a59f7e71e101a012e9` |

This is a targeted DEX instruction audit of the relevant classes and methods in both clean APKs, not a whole-application JADX export. No patched Web APK was available in the current audit workspace.

## 1. Morphe Settings row: confirmed Android source defects

### Native builders

| Variant | Native row builder | Access / registers | Code units | Return exits |
|---|---|---:|---:|---:|
| Android | `Lkn8;->H(Lorg/telegram/ui/ActionBar/e;)[Ljn8;` | static, 164 regs, 1 input word | 5,827 | **4 return-object** |
| Web | `Lj6a;->a0(Ljava/util/ArrayList;)V` | instance, 24 regs, 2 input words | 1,718 | 2 return-void |

The Android patch previously asserted exactly one return-object. The clean Android 13.4.3 DEX has four independent return-object exits. That assertion prevented the helper from being injected across the complete native row-builder control flow. The patch now validates and instruments all four exits.

The Web builder has two return-void exits; both remain instrumented.

### Android Context defect

The Android builder's only parameter is `org.telegram.ui.ActionBar.e` (the ActionBar theme object), not a Fragment or Activity. The previous helper passed it to `resolveHostContext`, which only calls `getParentActivity()`. When that failed, it returned the original array without adding the row.

Both clean APKs confirm `org.telegram.messenger.a.b` is a static `android.content.Context` field. The helper now resolves that application Context as a fallback for Android and Web. The Android native row's click callback can launch the Activity using `FLAG_ACTIVITY_NEW_TASK` when the fallback is an application Context.

The Android row model was also checked:
- `jn8` contains title `a:String`, callback `b:Runnable`, icon `e:int`, row kind `f:short`, and position/id `g:int`.
- The five-argument constructor `jn8.<init>(int,String,String,int,Runnable)` exists.
- The extension continues to let Telegram assign the final native position/id after returning the expanded array.

Web's row builder, click handler `Lj6a.i0(Lg2c;)V`, row factory `Lf6a.i(IIII,CharSequence,CharSequence,CharSequence):Lg2c;`, and binder `Lf6a.b(View,Lg2c,Z,Lp3c,Lu3c;)V` remain separate Web-specific hooks.

## 2. Anti-Delete: confirmed missing Android storage guard

Both clean APKs contain a storage deletion helper with the same signature and instruction layout:

| Variant | Exact method | Access / registers | Code units |
|---|---|---:|---:|
| Android | `Lta7;->P0(J,ArrayList,Z,Z,I,I)ArrayList` | public instance, 11 regs, 8 input words | 36 |
| Web | `Lab7;->P0(J,ArrayList,Z,Z,I,I)ArrayList` | public instance, 11 regs, 8 input words | 36 |

The current source already guarded the Web helper, but had no corresponding Android fingerprint or hook. This left the Android storage deletion route untreated even though the Android helper is the matching counterpart. A separate Android fingerprint was added and the same narrowly scoped guard is now applied to both 13.4.3 variants. The existing Web guard remains in place.

The update-array and push paths were checked separately:
- Android update dispatcher: `Ld87;->X3(ArrayList,ArrayList,ArrayList,Z,I)Z`.
- Web update dispatcher: `Lk87;->X3(ArrayList,ArrayList,ArrayList,Z,I)Z`.
- Each dispatcher contains the normal and channel remote-delete list paths; unrelated read-content, quick-reply, scheduled, and ephemeral update paths are not intentionally selected.
- Both dispatchers call their matching storage helper from the remote-delete path: Android `Ld87.X3 -> Lta7.P0` at code-unit offset 7827; Web `Lk87.X3 -> Lab7.P0` at offset 7684. At both call sites the first boolean argument is `true` and the second boolean argument (`p4` in the storage helper) is `false`. The storage guard therefore suppresses the remote-delete storage operation while leaving the other boolean-controlled paths unchanged.
- Both clean APKs contain two `PushListenerController.lambda$processRemoteMessage$6(String,String,long)` calls to the delete-notification helper. The first call has a false flag (delete notification); the second has a true flag (reaction notification). The patch suppresses only the false/delete call and preserves the original three-code-unit invoke width.

This is static method-level evidence. It does not prove successful runtime retention for every deletion route or every message type.

## 3. Source changes pushed to `test`

- `extensions/extension/src/main/java/app/template/extension/telegram/MorpheSettingsEntry.java`
  - Resolve Telegram's application Context when the row builder does not receive a Fragment/Activity.
- `patches/src/main/kotlin/app/template/patches/telegram/settings/TelegramMorpheSettingsPatch.kt`
  - Validate and patch all four Android 13.4.3 row-builder exits instead of one.
- `patches/src/main/kotlin/app/template/patches/telegram/TelegramFingerprints.kt`
  - Add the Android 13.4.3 storage-helper fingerprint.
- `patches/src/main/kotlin/app/template/patches/telegram/content/TelegramAntiDeletePatch.kt`
  - Apply the storage guard to Android 13.4.3 as well as Web 13.4.3.

## 4. Not yet verified

- No Gradle/MPP build or patcher run was performed. No push-triggered workflow run exists for the latest commit; the repository's Build Test MPP workflow requires manual dispatch.
- No patched Android or patched Web APK was rebuilt from these commits, installed, or tested on-device.
- Morphe Settings Forward/Copy cannot be runtime-verified until the row is visible and launchable. Their native paths were not rewritten in this increment.
- Anti-Delete's online deletion behavior still requires device testing against a fresh patched APK. The current Library/workspace audit set did not include a fresh patched Web APK or a crash/logcat trace.

Plus Messenger remains intentionally excluded from Morphe Settings changes.
