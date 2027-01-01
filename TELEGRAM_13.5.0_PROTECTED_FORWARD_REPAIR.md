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


## Native composer caption argument correction — 2026-12-31

The Android 74941 and Web 74949 DEX show that the native photo composer \`Y(...)\` takes, in order, a caption-source object (\`fr1\` / \`gr1\`), a first \`ArrayList\` for caption entities, and a second \`ArrayList\` for sticker data. The previous runtime placed the \`MessageEntity\` list in the second list slot. Telegram later treats those entities as sticker records, so the photo send worker can fail before sending.

The corrected mapping is:
- \`args[7]\`: caption source from \`fr1.b(0, caption.length(), MessageObject)\` / \`gr1.b(...)\`.
- \`args[8]\`: copied \`MessageEntity\` list.
- \`args[9]\`: left unset for sticker data.

The video composer \`a0(...)\` uses the corresponding caption-source slot \`args[7]\` and caption-entity list \`args[17]\`. The document composer \`S(...)\` receives the caption-source object at \`args[10]\`. All three paths now receive the source MessageObject so native caption formatting is retained.

The existing rich-text/webpage path, protected-content detection, reference-send path, download fallback, album grouping and native send/update processing remain in place. The DEX signatures and list roles were verified in both Android and Web APKs. Device-level delivery still requires testing with the generated MPP.


## Automatic photo-download tracking correction — 2027-01-01

The fresh device log (Web package, Android API 37) records three protected-photo attempts. Each reaches the worker and reports `started=true`, but none records `Protected media download completed` or a media-send composer handoff. The attempts are separated by roughly 45 seconds, so the log does not prove a single waiter is repeatedly restarting the same request. This shifts the focus from the loading-state poller alone to whether the download is written to the cache path that `FileLoader.O(message)` subsequently resolves.

Confirmed native behavior in both variants:

- `ImageLocation.i(PhotoSize, Photo)` builds an ImageLocation whose legacy Telegram file-location is stored in field `f` (`TL_fileLocationToBeDeprecated`). The newer location representation is stored in `v`.
- `FileLoader.Y(ImageLocation, Object, String, int, int)` passes both fields to `FileLoader.Z(...)`.
- `FileLoader.Z(...)` constructs the active-download key from `ImageLocation.f` first when it is non-null; it only falls back to `ImageLocation.v` when the legacy field is absent.
- The previous protected-forward `loadingFileName()` implementation inspected only `ImageLocation.v`. For the legacy photo path this is null, so `loading()` incorrectly reported false while the download was active. The waiter then restarted a request that was already in progress and could time out without recognizing completion.

**Repair committed:** `loadingFileName()` now reads `ImageLocation.f` first and falls back to `v`, matching the exact native `Y() → Z()` key-selection order. The existing document key path is unchanged.

The selected photo-size path was also checked against `FileLoader.O(message)`: both now use Telegram's `gm.b1(false)` target and `FileLoader.y(sizes, target, false, null, false)` selection flags. The native photo loader uses `"jpg", 0, 0`. The previous runtime used `"jpg", 3, 0`, selecting a different FileLoader cache mode from the native message-photo path. That mismatch explains why Telegram accepts the request (`started=true`) while the protected-forward worker cannot retrieve the completed photo through `FileLoader.O(message)` / `N(...)`.

The verifier now asserts the Android/Web ImageLocation field and FileLoader key-selection contracts, in addition to the existing method descriptors and composer argument checks. A static APK-level verification does not replace a fresh device download/forward test.


**Second repair committed:** the protected photo request now invokes `FileLoader.Y(location, message, "jpg", 0, 0)`, matching Telegram's native `loadFile(ImageLocation, Object, String, int, int)` call. The prior non-zero cache-type argument was not justified by the native call evidence and could direct the file to a cache path different from the path used by the message lookup. The document/photo loading paths and native media composer are otherwise unchanged.

The static verifier now asserts that the runtime uses cache type 0 and priority 0, and rejects the previous cache-type 3 invocation. The first cache-key repair is retained as an independent correction.


## Patcher 2.9.2 compatibility

The migration branch is based on `patcher-2.9.2-migration` (the branch comparison reports 215 commits ahead and zero behind). Its version catalog pins Morphe Patcher 2.9.2. The protected-forward patch continues to use the patch DSL and instruction-extension APIs provided by that migration; the runtime Java extension itself does not call Patcher internals. The migration workflow builds the Android MPP, so its successful CI result is the required compile/artifact check for the 2.9.2 patch integration.



## 13.4.6 working baseline carried forward

The protected-forward worker and request/fallback flow are retained from the working 13.4.6 test/main implementation. The 13.5.0 changes are restricted to verified DEX API mappings:

- Send helper: Android i5a; Web h6a.
- Text composer Z: the first long is topic ID and the second long is destination dialog ID. The runtime therefore supplies 0L, dialog for a non-topic destination. The helper's Runnable confirms the two fields are consumed in that order.
- Photo composer Y: Java argument 7 is the caption-source object, argument 8 is caption entities, and argument 9 is sticker data.
- Video composer a0: argument 2 is destination dialog ID; argument 7 is caption source; argument 17 is caption entities.
- Document composer S: argument 6 is destination dialog ID and argument 10 is caption source.
- File loading and path resolution use Android p94 / cm5 and Web q94 / fm5.
- The 13.5.0 MessagesController mappings are w1 (instance), y1 (chat lookup), j1 (InputPeer), and f4 (process Updates).

The runtime now logs installation, hook entry, protected-message interception, and send/fallback outcomes. It also resolves Telegram's ApplicationLoader context lazily if startup-hook ordering changes, rather than silently returning the original restricted messages when the cached context is unset.

The diagnostics are intentional: the next device log will distinguish a missing hook, a failed restricted-message classification, a reference-send rejection, a download failure, and a native composer failure.

## Exact Telegram download-overload resolution repair — 2027-01-01

The latest device log still shows started=true followed by no completion record. In the runtime, the photo loader previously treated a successful reflective invocation of the void FileLoader.Y(...) method as proof that a download had started. The generic resolver selected methods only by obfuscated name, parameter count and static/instance status; it did not verify the full JVM parameter descriptor. That is not a stable contract when Telegram exposes overloads with the same name and arity.

Concrete source repair:
- Added findExactMethod(...), which resolves one method only when the complete parameter-type array and static/instance status match. It throws on missing or ambiguous matches instead of silently choosing the first reflected declaration.
- The protected photo loader now resolves FileLoader.Y(ImageLocation, Object, String, int, int) by its full signature.
- The document loader now resolves FileLoader.a0(TLRPC.Document, Object, int, int) by its full signature.
- Photo-size selection now resolves FileLoader.y(ArrayList, int, boolean, TLRPC.PhotoSize, boolean) and gm.b1(boolean) exactly.
- Download-key generation and in-flight checks now resolve FileLoader.u(TLObject) and FileLoader.V(String) exactly.
- A photo load is no longer reported as started merely because the void reflective call returned. The runtime checks whether the exact native download key is active or the complete message file is already available. This avoids treating a no-op/wrong-overload invocation as a successful download request.

The Android/Web DEX verifier now asserts these exact runtime resolution paths. This is a source-level repair plus static verifier update. The new migration CI must still compile it, and a fresh device log must confirm active=true or complete=true, followed by Protected media download completed and native media composer handoff. No device-level success is claimed yet.
## Native Android/Web 13.5.0 DEX correction — 2027-01-01

The new 01_01-20-14-15_905.log shows repeated protected photo requests with active=true and complete=false, followed by retries and failure to reach the media composer. The repeated "download accepted" entries are emitted by the request-start method; they do not prove that Telegram's FileLoader worker completed the transfer.

The exact Android and Web 13.5.0 APKs supplied in the Library were disassembled and checked independently:
- Android build 74941: SendMessagesHelper's native photo-loading path calls FileLoader.Y(ImageLocation, Object, "jpg", 3, 0).
- Web build 74949: the matching native path calls FileLoader.Y(ImageLocation, Object, "jpg", 3, 0).
- Both variants' native document-loading path calls FileLoader.a0(TLRPC.Document, Object, 3, 0).

The migration runtime had passed 0,0 to both methods. This contradicted the exact native method-call contract in both supplied APKs. The earlier assertion that the native photo path used 0,0 was incorrect and has been superseded by the direct DEX evidence.

Concrete correction:
- Photo load now invokes the exact Y overload with "jpg", 3, 0.
- Document load now invokes the exact a0 overload with 3, 0.
- The DEX verifier now checks the runtime arguments against the native Android and Web SendMessagesHelper call sites, rather than merely checking that the FileLoader methods exist.

## Persistent Morphe diagnostics

Added a bounded persistent diagnostics subsystem:
- Writes structured events to the app-private morphe-diagnostics directory.
- Rotates logs at 2 MiB and retains two rotated files.
- Uses a bounded asynchronous writer so logging does not block Telegram's UI or media workers.
- Captures uncaught process exceptions and their stack frames, then delegates to Android's original exception handler.
- Records startup metadata, forwarding listener registration, protected-forward download stages, coordinator failures, anti-disappearing failures and Telegram keep-alive failures.
- Avoids storing message bodies, chat titles, file contents, credentials or raw message IDs in the persistent diagnostic event details.
- Adds an Export diagnostics log action in Morphe Settings using Android's document picker. The user explicitly chooses where to save the text log.

The diagnostics subsystem is additive; it does not change Telegram's native forwarding, media, timed-media or rule-storage behavior. It does not claim to capture every Android/system logcat line or every patch fingerprint resolution automatically. Fingerprint/DEX compatibility remains covered by the migration verifier and CI; runtime patches must emit structured events through MorpheDiagnostics to be represented in the persistent log.

## Verification status

Source changes and DEX assertions are committed on telegram-13.5.0-migration. CI compilation and static verification must complete before an APK is suitable for device testing. Device-level confirmation still requires a successful download followed by Protected media download completed and native media composer handoff.

Main-branch comparison: the current main-branch protected-forward source is the Telegram 13.4.6 baseline and uses its older FileLoader.X photo-loading path with 0,0. That source is useful for preserving established forwarding behavior, but its obfuscated loader method and arguments are not the Telegram 13.5.0 contract. The 13.5.0 Android/Web APKs both use Y/a0 and pass 3,0. The migration preserves the main-branch workflow semantics while adapting version-specific loader calls to the actual 13.5.0 DEX.


## Device diagnosis and isolated FileLoader parent repair — 2027-01-01

The latest exported morphe-diagnostics.txt (Telegram Web 13.5.0, API 37) records this sequence:

- The protected-forward hook and rule match succeed.
- The photo request starts and FileLoader reports the exact request as active.
- Within roughly 0.5–1.0 seconds, the in-flight key disappears while no complete file is visible.
- The worker restarts the request repeatedly; other protected messages can start their own workers at the same time.
- No photo download-complete or media-composer-handoff event is recorded.
- Text-only protected messages do reach the native rich-text composer, isolating this failure to the photo download lifecycle.

This is not evidence that the native 3,0 cache/priority arguments are wrong. The exact Android and Web 13.5.0 DEX call sites remain the source of truth for those arguments.

### New source-level repair

FileLoader.Y(...) and FileLoader.a0(...) accept a generic Object parentObject. The runtime previously passed Telegram's original MessageObject as that parent. Telegram UI cells and previews can independently cancel FileLoader work associated with the same message parent when their view lifecycle changes. That is consistent with a request that briefly becomes active and then disappears before a complete cache file is visible.

The download path now assigns each source message a stable, private parent token:
- The token is separate from Telegram's UI MessageObject.
- It is reused across retries and look-ahead requests for the same message.
- Both native photo and document FileLoader calls use that token as their parent object.
- A completed, rejected or expired request releases its token from the identity map.
- Telegram's normal UI cancellation for its own MessageObject no longer targets the protected-forward request's private token.

This preserves the exact 13.5.0 native overloads and 3,0 arguments. It does not alter the message's media object, selected PhotoSize, file naming, cache path, composer parameters, album grouping, rich-text entities or server-side by-reference path.

### Validation boundary

The source and static diagnostics verifier were updated on the migration branch. A successful build is still required before device testing, and the parent-token change is a concrete source repair based on the observed cancellation lifecycle—not yet a device-confirmed fix. The next device log should show a sustained download or completed file, then download-complete, then media-composer-handoff. If FileLoader still removes the request, the next diagnostic pass must inspect the native FileLoader cancellation/error callback and cache file state rather than increase the retry count.


### Retry-limit reporting correction

The same diagnostic log reports `timeoutMs=7200000` but exits after about 63 seconds. Inspection of the worker shows that the exit is caused by the 20-restart safety limit, not the two-hour elapsed-time deadline. The worker now emits a distinct `download-restart-limit` event with `reason=max-restarts`; `download-timeout` is reserved for the actual elapsed-time deadline. This does not itself repair the transfer, but prevents a misleading timeout diagnosis and makes the next device log more actionable.


## Follow-up diagnosis — duplicate download workers and active-request restart — 2027-01-01

The newest `morphe-diagnostics.txt` was captured on Telegram Web 13.5.0 / API 37. It shows that the isolated-parent change did not stop the early FileLoader in-flight removal. That hypothesis is therefore not confirmed and must not be treated as the final root cause.

The new trace also exposes a second concrete defect in the forwarding orchestration:
- The same protected message is intercepted more than once while a rule has multiple destinations.
- Multiple `Morphe Protected Forward` workers operate on the same photo/cache key at the same time; one worker was still polling for about 90 seconds while another had its own retry cycle.
- The `startEarly()` look-ahead path starts a download, but `fetch()` previously called `telegram.load(message)` unconditionally when the message reached its turn—even if that same FileLoader key was already active.
- The result was redundant native load requests, overlapping retry loops and ambiguous ownership of a single cache transfer.

### Unified orchestration repair

The migration branch now:
1. Uses a per-account, per-FileLoader-cache-key `FutureTask<File>` single-flight registry. Concurrent forwards to multiple destinations share one physical download and the resulting file, while each destination still runs its own send operation.
2. Checks `telegram.loading(message)` before starting a request. A look-ahead request already in progress is awaited rather than started again.
3. Resolves the `ImageLocation.getForPhoto(PhotoSize, Photo)` method by its exact parameter signature rather than first-match assignability.
4. Emits `download-join` and `ALREADY_ACTIVE` diagnostics, so the next trace can prove that duplicate starts have been removed.

The existing native Telegram 13.5.0 FileLoader overloads and `3,0` arguments, file-completeness validation, retry limits, and media composer path remain in place. This change does not alter protected-text composition or the native by-reference send path.

### Remaining verification boundary

The latest log does not expose FileLoader's underlying network failure reason; it only shows that its in-flight key disappears before a complete file is visible. The new single-flight and no-duplicate-start changes repair the concurrency/restart defects evidenced by this trace, but a device-confirmed successful photo transfer is still required. If a single isolated request still fails after these changes, the next necessary evidence is Telegram's `fileDidFailToLoad`/FileLoader failure reason and final cache-file state. Do not increase retry counts or claim the media path fixed solely from a source commit.


## Generated TLRPC subclass resolution correction — 2027-01-01

The latest device export reaches the protected-forward hook but records a concrete exception at `findImageLocation()`:

`java.lang.NoSuchMethodException` from `findExactMethod()`, before the photo FileLoader request is issued. The worker therefore returns `false`, sets `progress.nothingToLoad`, and displays Telegram's “Open it first to download it” feedback. This explains why opening the message does not lead to a protected-forward media handoff: the native photo-location factory was never invoked.

The defect was introduced when the previous repair changed the ImageLocation resolver from broad assignability matching to exact parameter matching, but passed `size.getClass()` and `photo.getClass()`. Telegram's generated TLRPC instances are concrete subclasses (such as `TL_photoSize` and `TL_photo`); the native `ImageLocation.i` method is declared with the base `TLRPC.PhotoSize` and `TLRPC.Photo` parameter types. Exact reflection against the generated subclass types cannot find that base-signature method.

**Concrete correction:** resolve the declared `TLRPC$PhotoSize` and `TLRPC$Photo` classes from the photo object's class loader, validate both runtime objects with `isInstance()`, then resolve `ImageLocation.i(PhotoSize, Photo)` using those declared base types. This retains exact method matching and does not fall back to an ambiguous overload. The runtime verifier now asserts this base-type resolution and rejects the old runtime-subclass lookup.

The current log establishes this reflection-resolution failure. It does not establish whether the subsequent native FileLoader transfer will complete after this correction; that still requires CI compilation and a fresh device test showing `download-complete` and `media-composer-handoff`.

## Native FileLoader failure classification and stale-reference retry — 2027-01-01

The latest 23:27–23:29 device trace shows the photo request is accepted and becomes active, then its FileLoader in-flight key disappears without a complete file. The persistent diagnostics did not include the underlying Telegram network error, so the previous log alone could not distinguish an expired file reference from a transport failure.

The supplied Telegram 13.5.0 Android and Web APKs were disassembled independently. Their FileLoadOperation error callbacks are:

- Android: `a94.n(z84, TLRPC.TL_error): boolean`.
- Web: `b94.n(a94, TLRPC.TL_error): boolean`.

Both callbacks expose the operation's cache key and account, and the `TL_error.text` field contains Telegram's native failure reason. The migration patch now hooks only these exact variant-specific signatures. The runtime records the symbolic error only when its account/cache key matches an active protected-forward single-flight download; it does not persist raw paths, message IDs, media content or request payloads.

When the native error is a `FILE_REFERENCE_*` / `FILEREF_*` failure, the worker now performs one Telegram-native source-message refresh using the existing `Reference.refresh` implementation, applies the refreshed photo/document reference to the original message, and retries the same native FileLoader request once. Other native failures keep the existing bounded retry behavior; they do not trigger unnecessary reference refreshes. This leaves the native Android/Web `Y` / `a0` overloads, cache mode 3, priority 0, selected PhotoSize, private parent token, single-flight coordination, cache path and media composers unchanged.

The static verifier now checks both APK error callback descriptors and the runtime hook/refresh path. CI compilation and a fresh device log are still required. A device-level success is only established when the log records `download-reference-refresh=REFRESHED` for a stale-reference case or a completed native transfer, followed by `download-complete` and `media-composer-handoff`. If the captured native reason is a non-reference error, that exact reason will guide the next narrow repair rather than guessing at the FileLoader lifecycle.


## Follow-up: why the native failure signal was never correlated — 2027-01-02

The 2027-01-02 device export contains two different outcomes in the same run. At 23:42:20, four protected-forward hook entries arrive for a one-message batch; two independent workers report `download-start=STARTED` only 3 ms apart. One worker reports `download-inactive` and then another worker reports `download-complete` with 184,864 bytes and hands the photo to the native composer. A second worker continues restarting the same protected-photo flow. At 00:36:52, another request is accepted, becomes active, then repeatedly becomes inactive and reaches the 21-restart limit without a complete file. The native failure and reference-refresh events are absent. These observations are in the uploaded `morphe-diagnostics.txt`.

The repeated native failure instrumentation was itself incorrectly correlated. The callback descriptor `FileLoadOperation.n(request, TL_error): boolean` is valid in both APKs, but the callback recorder read operation field `Q` as an account id. Independent baksmali inspection of the supplied Android and Web 13.5.0 APKs shows `Q` is an integer FileLoadOperation field, not the account id. More importantly, both FileLoadOperation variants store the exact parent object supplied to FileLoader in field `o0`:
- Android `a94`: photo constructor `(cm5, Object, String, long)` stores parameter p2 into `o0`; document constructor stores its parent parameter p1 into `o0`.
- Web `b94`: photo constructor `(fm5, Object, String, long)` stores parameter p2 into `o0`; document constructor stores its parent parameter p1 into `o0`.

The previous callback built `Q:fileName` and compared it to `account:fileName`, so it could never reliably match the protected-forward request. The callback now reads `o0` and resolves it by object identity through a reverse map populated at the same time the isolated parent token is created. It then finds the exact active single-flight cache key and records the symbolic `TL_error.text`. This is the concrete reason the previous build never emitted `download-native-failure` or attempted the stale-reference refresh.

A second independent issue is now guarded: `held()` dispatched a new asynchronous `sendAll` worker on every matching native hook entry. It did not make the overall protected batch idempotent. A short-lived in-flight batch key based on account, destination and ordered source-message identities now ensures repeated hook entries for the same active protected batch join the existing dispatch rather than start another worker. Different destination dialogs remain separate forwards. The existing per-media FutureTask map remains in place for cross-destination sharing.

Finally, the `download-inactive` warning is now emitted only after the full idle threshold, not on the first inactive poll. This avoids labelling a brief FileLoader key removal as a definitive failure while the file is still being finalized.

The runtime verifier now checks parent-token correlation, the absence of the invalid `Q` account lookup, duplicate-batch suppression, and delayed inactive reporting. The APK verifier additionally checks the `o0` field and its constructor assignment in both supplied variants. A successful CI build verifies compilation and static mappings; device success still requires the native error reason to be captured (when a native error occurs), or a completed file and composer handoff without duplicate dispatch/restart loops.


## File-reference-expired callback integration — 2027-01-02

The latest device trace continues to show accepted photo requests becoming inactive after a short interval, followed by repeated retries. The protected download still does not reach a complete file. The supplied APKs and backsmali were inspected directly rather than assuming that the ordinary `TL_error` callback represented every failure path.

Both Telegram 13.5.0 variants have a separate FileLoadOperation callback:
- Android: `a94.p(z84): void`.
- Web: `b94.p(a94): void`.

This is not a speculative method-name match. The disassembly shows the callback is reached from Telegram's CDN file-reference-expiry handling. It terminates the current operation and dispatches the FileRefController notification using the operation's `o0` parent token. Since protected forwarding intentionally supplies a private parent token to isolate its transfer from UI cancellation, Telegram's normal message-object observer is not attached to that token. The native refresh notification therefore cannot refresh the original protected message by itself.

The migration patch now hooks the exact Android and Web `p(request)V` descriptors. The runtime resolves the operation's `o0` token by identity, retrieves the original source message and account retained when the token was created, and schedules Telegram's existing `Reference.refresh` request on a separate executor. The active download worker waits for that refresh result; it does not restart against the stale file reference while refresh is pending. After a successful refresh, the worker releases the old native in-flight lease and starts the same native FileLoader photo/document request again. A failed refresh terminates that media attempt with an explicit diagnostic instead of consuming the generic restart budget against an unchanged reference.

New diagnostics:
- `download-file-reference-expired=REFRESH_QUEUED/JOINED`
- `download-reference-refresh=REFRESHED/FAILED`
- `download-retry` with `reason=refreshed-file-reference`

The APK verifier now checks the exact `p(request)V` callback in both supplied variants, and the runtime verifier checks parent/message/account correlation and the refresh-before-retry ordering.

This repair specifically closes the missing native file-reference-expiry path. CI compilation and a new device log are still needed to prove that Telegram's server returns a fresh reference for the affected media and that the subsequent native download completes. No device-level success is claimed until the log shows `download-reference-refresh=REFRESHED` followed by `download-complete` and `media-composer-handoff`.
