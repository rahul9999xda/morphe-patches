# Telegram 13.5.0 content/privacy repair

Verified Android and Web mappings:
- Screenshot notification senders: Android `Li5a;->j0(J,MessageObject,Z)Z`, Web `Lh6a;->j0(J,MessageObject,Z)Z`. Each has one matching send-dispatch call, which the patch suppresses without altering unrelated message handling.
- Pull-to-switch completion: Android `Lor1;->M4(String,Z)V`, Web `Lpr1;->M4(String,Z)V`. The Android owner descriptor was corrected from the obsolete/mistyped `Lori1;` to the actual `Lor1;`. Both methods contain the expected channel/folder Bundle keys.
- Voice-to-music classification: Android `Lg27;->W3(TLRPC.Document)Z`, Web `Lh27;->W3(TLRPC.Document)Z`; both expose the audio-attribute voice flag.
- Content restriction gates: `MessagesController.q2(Chat)Z` uses Android `Lnib;` and Web `Lkjb;`; the corresponding Chat and raw Message `noforwards` fields exist in both APKs.

Run:
`python tools/verify_telegram1350_content_privacy.py /path/to/decompiled-apks`

No Gradle build, patcher execution, rebuilt APK or device test is claimed.
