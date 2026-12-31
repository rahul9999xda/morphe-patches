# Telegram 13.5.0 protected-forward compatibility repair

The patch now validates the reflection bridge's Android/Web runtime APIs before installing it. The validated surface includes:
- MessagesController shared `w1(I)`, plus variant-specific `y1(J)` and `f4(Updates,Z)`, and the no-forwards `q2(Chat)` gate.
- AccountInstance factory and SendMessagesHelper instance, forward, text composer, Params enqueue, photo, document and story send methods.
- SendMessageParams `c(...)` factory for rich text/webpage content and the shared ForwardOptions `r47.a()` factory.
- FileLoader instance, message/attachment paths, attachment naming, loading state, document/photo loading and photo-size selection APIs.
- ImageLocation photo factory, plus MessageObject owner/text fields and Chat.noforwards.
- Shared Application.onCreate installation point.

The native forward helper is mapped separately in Android and Web because its obfuscated owner and MessageObject descriptor differ. Identical methods are shared where the DEX descriptors match. The runtime bridge continues to preserve the existing text/entity/webpage/media paths; this static audit does not claim device-level regression coverage.

Run:
`python tools/verify_telegram1350_protected_forward.py /path/to/decompiled-apks`

No Gradle build, patcher execution, rebuilt APK or device test is claimed.


## Delivery regression found and repaired — 2026-12-31

The 13.5.0 Android and Web APKs were inspected directly with baksmali 3.0.10.

- Both variants expose the native rich-text composer as `SendMessagesHelper.Z(AccountInstance, CharSequence, long, long, boolean, int, int)`.
- In Android build 74941, `i5a.Z` passes its first long to the topic-id slot and its second long to the destination-dialog slot. Its runnable uses the second long as the destination when building `SendMessageParams`; the first long is only used for forum-topic lookup.
- Web build 74949 has the same `h6a.Z` descriptor and the same two-long parameter forwarding order.
- The runtime previously invoked this composer as `Z(account, text, dialog, 0, ...)`. That put the destination chat id in the topic-id slot and left the actual destination dialog id at zero. The composer could therefore queue text to no valid destination.
- Corrected the call to `Z(account, text, 0, dialog, ...)`. The rich-entity/webpage path through `SendMessageParams.c(...)` and `q0(...)` is unchanged. Photo/video/document paths, protected-content detection, album grouping and the native forward interception are unchanged.

The repair is committed as `70cb3802845c28555f630f69ee5570e48715103e`. Telegram 13.5.0 Migration CI completed successfully and produced both MPP and ZIP artifacts. This verifies source compilation and artifact generation; it does not replace an on-device delivery test.
