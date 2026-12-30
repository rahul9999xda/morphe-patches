# Telegram 13.5.0 timed-media retention repair

The 13.5.0 Anti-disappearing media patch now verifies the runtime classifier and dialog resolver before installing the hooks:
- Android MessageObject `Lg27;->g6(TLRPC.Message)Z` and `E0(TLRPC.Message)J`.
- Web MessageObject `Lh27;->g6(TLRPC.Message)Z` and `E0(TLRPC.Message)J`.
- Both use SecretMediaViewer's active MessageObject field `j0`, raw MessageObject owner field `k`, and the shared raw-message fields `out`, `id`, `media` and `MessageMedia.ttl_seconds`.
- The close hook selects only the `q0` Runnable invocation whose next instruction clears `SecretMediaViewer.q0`. The separate `r1` callback is not intercepted.
- The messages_v2 cleanup worker is Android `Lnc7;->run()V` and Web `Loc7;->run()V`, with dialog ID `d:J`, message-ID list `c:ArrayList`, and the scoped SQL query. Retained IDs are removed from the cleanup batch; stock cleanup continues for unrelated IDs.

The existing in-memory retention set is intentionally preserved; this repair does not claim persistence across process death. The patch only suppresses the exact expiry/cleanup paths verified above.

Run:
`python tools/verify_telegram1350_timed_media.py /path/to/decompiled-apks`

No Gradle build, patcher execution, rebuilt APK or device test is claimed.
