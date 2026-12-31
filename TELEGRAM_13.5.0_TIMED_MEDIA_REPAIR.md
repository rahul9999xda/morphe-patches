# Telegram 13.5.0 timed-media retention repair

## Actual expiry trigger

The Android and Web Telegram 13.5.0 APKs were inspected with baksmali 3.0.10.

- Android \`Lra7;->E3(Lg27;)V\` and Web \`Lra7;->E3(Lh27;)V\` are the MessagesController read-content methods.
- These methods mark media content as read locally and send \`messages.readMessageContents\` or \`channels.readMessageContents\`.
- This is the operation that starts Telegram's view-once/timed-media lifecycle. The new patch intercepts E3 only for received timed/view-once media, before local read-state changes or the network request.
- The classifier is variant-specific: Android \`Lg27;->g6(TLRPC.Message)Z\` and Web \`Lh27;->g6(TLRPC.Message)Z\`. Paid media is explicitly excluded because g6 also returns true for paid media. The runtime separately requires finite \`MessageMedia.ttl_seconds\` or a secret-message TTL in the supported view-once range.
- Dialog IDs are resolved through Android/Web \`MessageObject.E0(TLRPC.Message)J\`.

## Viewer lifecycle is preserved

The previous implementation intercepted \`SecretMediaViewer.c(ZZ)Z\`'s \`q0\` runnable. DEX inspection shows that \`q0\` is a close/animation completion callback. Its runnable removes the viewer overlay and releases UI resources; it is not the read-content RPC or the server-side expiry operation.

The new patch leaves this callback untouched so the viewer closes normally. The old runtime bridge method remains only for compatibility and now always invokes the callback.

## Local media-file cleanup

The local file cleanup worker remains protected separately:
- Android: \`Lnc7;->run()V\`
- Web: \`Loc7;->run()V\`
- Both use dialog ID \`d:J\`, message IDs \`c:ArrayList\`, and the scoped \`messages_v2\` query.
- Retained IDs are removed from the cleanup batch. If unrelated IDs remain, Telegram continues its stock cleanup for those IDs.
- Retention keys are persisted in private app preferences so repeated cleanup batches and process restarts do not restore stock file deletion.

## Verification

Run:
\`python tools/verify_telegram1350_timed_media.py /path/to/decompiled-apks\`

The verifier checks Android and Web read-content method descriptors, timed-media classification, the untouched viewer close callback, and the storage cleanup runnable's dialog/message fields and scratch-register mapping.

Static DEX verification and successful CI do not replace device testing. The final acceptance test must confirm that a received timed photo/video is opened, the viewer closes normally, the media remains available after its timer, and unrelated media cleanup still works.
