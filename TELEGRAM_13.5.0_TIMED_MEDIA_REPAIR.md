# Telegram 13.5.0 timed-media retention repair

## Reference implementation and 13.5.0 equivalents

The working 13.4.6 implementation on \`test\` / \`main\` tracks received media, suppresses only the destructive read/expiry callbacks for retained IDs, and filters those IDs from local media cleanup. The 13.5.0 repair restores that coordinated behavior instead of replacing it with a single read-content hook.

The Android and Web Telegram 13.5.0 APKs were inspected with baksmali 3.0.10.

- Viewer-open tracking: Android \`SecretMediaViewer.h(Lg27;Llp1;Lhj1;Lfc2;)V\`; Web \`SecretMediaViewer.h(Lh27;Lmp1;Ljj1;Lgc2;)V\`. The hook only records an incoming timed/view-once message and leaves the stock viewer open/render path intact.
- Read-content suppression: Android \`Lra7;->E3(Lg27;)V\`; Web \`Lra7;->E3(Lh27;)V\`. This is the 13.5.0 equivalent of the working 13.4.6 mark-played/read callback. It is suppressed only for received timed/view-once media.
- Active-viewer expiry: both APKs use \`Lm97;->run()V\`. Its active-viewer branch removes the current message ID from the cleanup list, writes \`MessageObject.I0\`, calls \`MessagesController.T(IJ)J\`, and schedules the viewer callback. The repair skips this destructive branch only when the active message ID is in the retained set. It leaves the ID in the batch for the storage hook.
- The classifier is variant-specific: Android \`Lg27;->g6(TLRPC.Message)Z\` and Web \`Lh27;->g6(TLRPC.Message)Z\`. Paid media is excluded; the runtime also requires finite \`MessageMedia.ttl_seconds\` or a supported secret-message TTL.
- Dialog IDs are resolved through Android/Web \`MessageObject.E0(TLRPC.Message)J\`.

## Viewer lifecycle is preserved

The previous implementation intercepted \`SecretMediaViewer.c(ZZ)Z\`'s \`q0\` runnable. DEX inspection shows that \`q0\` is a close/animation completion callback. Its runnable removes the viewer overlay and releases viewer resources; it is not the read-content RPC or the active expiry branch.

The new patch leaves \`q0\` untouched so the viewer closes normally. It also leaves Telegram's viewer open/render code stock apart from recording the message ID at entry.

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

The verifier checks Android and Web read-content method descriptors, viewer-open tracking, active-viewer expiry handling, the untouched viewer close callback, and the storage cleanup runnable's dialog/message fields and scratch-register mapping.

Static DEX verification and successful CI do not replace device testing. The final acceptance test must confirm that a received timed photo/video is opened, the viewer closes normally, the media remains available after its timer, and unrelated media cleanup still works.
