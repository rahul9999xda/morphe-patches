# Morphe Settings audit — Telegram 13.4.3

## Scope

This audit covers the Morphe Settings entry point, source/destination picker, rule persistence and backup restore, automation dispatch, and the 13.4.3 Android/Web native row models. Anti-Delete and Anti-disappearing patches are outside scope and were not modified.

## Settings-list entry point

The previous 13.4.3 path used ProfileActivity.createView(Context) as a discriminator/startup hook. That is not the row list and must not be used as a view-overlay insertion point.

The clean APK DEX files expose separate native list models:

- Android: Lkn8.H(Lorg/telegram/ui/ActionBar/e;)[Ljn8; returns the Settings row array (one RETURN_OBJECT site). The adapter consumes jn8 rows; its fields include title a, click callback b, icon resource e, and row kind f. The 5-argument constructor is (int, String, String, int, Runnable) and is fingerprint-guarded. The adapter assigns row IDs/positions in Lkn8.J().
- Web: Lj6a.a0(ArrayList):void populates the Settings fragment's Lg2c row list (two RETURN_VOID sites). Lf6a.i(int,int,int,int,CharSequence,CharSequence,CharSequence):Lg2c creates a native row and is fingerprint-guarded; Lj6a.i0(Lg2c):void handles row clicks; Lf6a.b(View,Lg2c,boolean,Lp3c,Lu3c):void binds its icon.

The patch appends a native row at the model layer on each return path. Android uses the native Runnable callback. Web creates a native Lf6a row model, preserves its renderer mapping and copies the d/k/C styling tuple from an existing row using the same renderer. The Web row uses a reserved d value as its action marker while retaining the Lf6a renderer mapping; its C/k styling values are copied from an existing row using the same renderer. The click hook routes only that marker to MorpheSettingsActivity, and the Web binder applies the bundled Morphe mark. Existing Telegram rows continue through their original click handling. The old profile-overlay helper remains removed.

## Picker and account mapping

The picker resolves the selected account and dialog map using the 13.4.3 DEX-backed mappings:

- Android: UserConfig b4c, MessagesController d87.
- Web: UserConfig e5c, MessagesController k87.
- Both use UserConfig.t0 for the selected account, MessagesController.s1(int) for the controller, X1(Long) for users, M0(Long) for chats, and dialog map R with m()/n(int) accessors.

The picker distinguishes broadcast channels from groups and retains the Telegram dialog ID for source/destination rules.

## Automation behavior preserved

- Copy and Forward remain separate native send paths.
- Protected-content handling remains Copy-only; no bypass was added to Forward.
- Sender attribution remains hidden by default for Forward and is controlled by the existing rule option.
- The sticker-only/emoji-only classifier and matcher references are absent; ordinary media-only and keyword matching remain unchanged.
- Existing queued counters remain explicitly labelled as queued. A Telegram server-delivery acknowledgement is not yet correlated to both native Copy and Forward local message IDs, so these counters must not be described as confirmed delivered counts.

## Backup compatibility

caseSensitive and showSenderName are optional when importing older rule backups. Missing values default to false; present values of the wrong JSON type are still rejected. Current exports continue to write the fields.

## Verification limits

The method owners, signatures, row model fields, constructor signatures, return-site counts, and relevant Web binder/click-handler methods were checked against the clean Telegram 13.4.3 Android and Web APK DEX files. This is static APK verification only. The MPP build and on-device navigation/send tests have not been run in this environment.
