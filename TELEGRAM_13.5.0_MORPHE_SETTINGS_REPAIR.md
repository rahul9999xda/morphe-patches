# Telegram 13.5.0 Morphe Settings and forwarding runtime migration

## Native Settings entry
The old 13.4.6 Settings fingerprints and assertions have been replaced with 13.5.0 DEX mappings:
- Android native Settings owner `Lj8a;`: builder `j0(ArrayList)`, click dispatcher `q0(Lpqe;)`.
- Web native Settings owner `Lg9a;`: builder `i0(ArrayList)`, click dispatcher `q0(Ltre;)`.
- Android row factory/binder `Lf8a;`; Web row factory/binder `Lc9a;`.
- Both builders retain 24 native row-factory calls, the Account row ID remains 1, and the new row is inserted before it. The 13.5.0 builder uses 26 registers and the Account factory call begins at v13.
- Both row binders retain the image-resource then update-colors sequence, allowing the Morphe icon overlay after Telegram's own colors are applied.
- ProfileActivity.createView(Context) resolves the per-APK UserConfig and client-id field: Android `Llte;->n:J`, Web `Lsue;->n:J`.

## Runtime mapping
- NotificationCenter: Android `vm7/rm7`; Web `xm7/tm7`.
- MessageObject: Android `g27`; Web `h27`; fields `k` (raw Message), `v` (text), and `w()Z` can-forward gate.
- AccountInstance: Android `g5`; Web `h5`; static factory `a(I)`.
- SendMessagesHelper: Android `i5a`; Web `h6a`; instance `B(I)`, forward `p0(...)`, copy `b0(...)`, enqueue `q0(Params)`, text composer `Z(...)`.
- ForwardOptions uses the shared `r47` type and `a()` factory.
- The 13.5.0 rich-text/webpage SendMessageParams factory is `c(...)`; the runtime now validates the actual WebPage subtype instead of requiring the old nested class name. The patch validates 16 runtime fingerprints, including the factory and MessageObject owner/text fields, and separately checks static versus instance method access flags.
- Startup remains Application.onCreate; the two-process early return layout was confirmed in both APKs.


## Chat picker and background connection
The remaining extension-side 13.4.6 reflection lookups were also migrated:
- Selected account: Android `lte.w0`; Web `sue.w0`. Both are public static integer fields; the old `a6c/e7c.t0` lookup was removed.
- MessagesController: shared runtime class `ra7`; account factory `w1(int)`, user cache lookup `b2(Long)`, and chat cache lookup `O0(Long)`.
- Dialog base: Android `slb`; Web `pmb`. Both expose `id` and `peer`; `MessagesController.w` remains a SparseArray whose folder values are ArrayLists.
- The foreground keep-alive bridge now resolves the same 13.5.0 `UserConfig.w0` selected-account field before calling `ConnectionsManager.getInstance(int).setPushConnectionEnabled(true)`.
- Morphe Settings entry/runtime comments no longer describe the 13.4.6 implementation.

Additional checks:
`python tools/verify_telegram1350_morphe_activity_runtime.py /path/to/decompiled-apks`
`python tools/verify_telegram1350_background_keepalive.py /path/to/decompiled-apks`

## Cleanup and verification
All 13.4.6 fingerprint declarations were removed from TelegramFingerprints.kt after the Settings patch was migrated. No Telegram1346 fingerprint names remain in the migrated Settings patch or the shared fingerprint file.

Run:
`python tools/verify_telegram1350_morphe_settings.py /path/to/decompiled-apks`

The verifier checks exact Android/Web descriptors and instruction structure. No Gradle build, patcher execution, rebuilt APK or device test is claimed.
