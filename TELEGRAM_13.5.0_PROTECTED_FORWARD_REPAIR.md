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
