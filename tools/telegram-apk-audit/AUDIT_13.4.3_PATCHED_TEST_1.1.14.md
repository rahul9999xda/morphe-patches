# Telegram 13.4.3 patched APK deep audit — test.1.1.14

Date: 2026-12-04

## APK identity

- Patched APK: `Telegram-v13.4.3-rahul9999xda_Morphe_Patches-vtest.1.1.14.apk`
- Patched APK SHA-256: `d88304a78ecff9100afdb6181136ae7309bda9a80f80c871d37af330f9bb2480`
- Clean Android 13.4.3 build 74031 SHA-256: `a4af3153cfd5b3d36838e259a4ac5198008c6f8895f06185cfc99325dea4014c`
- Clean Web 13.4.3 build 74039 SHA-256: `47b9e566892ce70e25002c64012400d80d088a8e857fb4a59f7e71e101a012e9`

The patched APK contains six DEX files. Its original four application DEX files are relocated into the patcher's output layout; patched application classes are in `classes5.dex` and extension classes in `classes6.dex`. Audits must enumerate every `classes*.dex`, not assume the primary class remains in `classes.dex`.

## Confirmed menu-placement defect

The patched APK's `Lorg/telegram/ui/ProfileActivity;->createView(Landroid/content/Context;)Landroid/view/View;` has 8 more code units than the clean APK. The inserted block calls:

`MorpheSettingsEntry.attachToProfileView(Object, View)`

This conclusively explains why the entry appears in the profile UI. This is not a Settings-list row insertion. The current source's 13.4.3 branch does the same. Do not reuse the profile hook as a Settings-menu fingerprint.

The clean 13.4.3 DEX has no `org.telegram.ui.SettingsActivity` class. It contains sub-settings activities such as `DataSettingsActivity`, `NotificationsSettingsActivity`, and `PrivacySettingsActivity`; their call sites alone do not prove the root Settings-list builder. A new Settings-row fingerprint must be derived from the actual root list construction method in both Android and Web DEX before changing the hook.

## Confirmed forwarding defect

The 13.4.3 runtime profile resolves:
- Android: NotificationCenter `xi7`, delegate `ti7`, MessageObject `yz6`, SendMessagesHelper `j2a`, options `j27`, SendMessageParams `h2a`, AccountInstance `h5`.
- Web: NotificationCenter `fj7`, delegate `bj7`, MessageObject `d07`, SendMessagesHelper `j3a`, options `p27`, SendMessageParams `h3a`, AccountInstance `i5`.
- Native forward: `p0(ArrayList, long, boolean, boolean, boolean, int, int, MessageObject, int, long, long, Options)`.
- Native copy composer: `b0(MessageObject, long, long, long, Options)`.

The runtime had an early rejection in `NativeGateway.forward` when `ForwardingMessage.canForward()` was false. That bypassed Telegram's native forward method before the patched native noforwards policy could run. This is incompatible with forwarding protected-channel content through the same native path that manual forwarding uses. The source repair removes only this preflight rejection; native Telegram send logic remains responsible for eligibility and enqueue.

Copy remains a distinct native copy operation and is not redirected to the forward RPC. Do not merge the two modes.

## Anti-Delete DEX verification

In patched `classes5.dex`:
- `PushListenerController.lambda$processRemoteMessage$6(String,String,long)` retains the READ_REACTION notification callback but the message-deletion notification callback is replaced with a one-code-unit NOP. This preserves the reaction branch.
- `Ld87;->X3(ArrayList,ArrayList,ArrayList,boolean,int)boolean` replaces the two `ArrayList.addAll` operations whose source fields are `TL_updateDeleteMessages.messages` and `TL_updateDeleteChannelMessages.messages` with `Lbd6;->l(long)V` delete-map key removals.
- Other `addAll` operations for read-content updates, quick replies, scheduled messages, and ephemeral messages remain intact.

This proves that the intended Android 13.4.3 update-array and push-notification hooks are present in the tested APK. It does not prove all possible remote-delete routes are covered or explain a runtime/device failure. The Web local-storage guard and Web notification callback must be audited against the separately patched Web APK before claiming Web parity.

## Remaining verification

- The latest patched APK uploaded for this audit is Android. No patched Web 13.4.3 APK was included in this audit set.
- No Gradle/MPP build or device test was run during this static DEX audit.
- Settings menu placement still requires a new verified root Settings-list builder fingerprint.
- Copy delivery and any remaining Anti-Delete failure require runtime failure evidence or further DEX call-chain tracing; no unsupported success claim is made.
