# Telegram 13.5.0 Anti-Delete repair

Verified the current remote-delete routes in both APKs:
- `MessagesController.e4(ArrayList,ArrayList,ArrayList,Z,I)Z` contains exactly the two targeted message-ID append sites: Android `Ldic;` / `Laic;`, Web `Lbjc;` / `Lyic;`. The patch leaves the overall update/pts processing path intact.
- Delete-map APIs are Android `Lfg6;->f(J)Object` / `l(J)V`, Web `Ljg6;->f(J)Object` / `l(J)V`.
- The shared `PushListenerController.lambda$processRemoteMessage$6` parser handles `MESSAGE_DELETED`; Android notification dispatch is `Luo7;->M(Lfg6;Z)V`, Web is `Lwo7;->M(Ljg6;Z)V`. The associated MessagesController storage-delete route is `Lra7;->a0(JJ,ArrayList)V`.
- Secret-chat remote deletes use Android `Lov9;->m()V` and Web `Ljw9;->m()V`, with the pending random-ID queue in field `h`.

Local deletion callbacks remain untouched. A deletion of one of the user's outgoing messages initiated remotely on another device cannot be reliably distinguished from a peer-originated deletion in the server update payload, so the patch does not claim that edge case is filtered.

Run:
`python tools/verify_telegram1350_anti_delete.py /path/to/decompiled-apks`

No Gradle build, patcher execution, rebuilt APK or device test is claimed.
