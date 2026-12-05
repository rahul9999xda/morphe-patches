# Telegram 13.4.3 — 2026-12-05 log-driven follow-up

## Inputs inspected

- `05_12-06-39-15_056.log` — 2.17 MB Android system log, captured while testing the native Settings entry in package `org.telegram.messenger`.
- `crash-org-telegram-messenger-web-05_12-06-37-28_753.log` — Telegram Web 13.4.3, package `org.telegram.messenger.web`, version code 74039.

## Morphe Settings

The Android log contains two successful helper messages:

```
MorpheSettingsEntry: Appended Morphe Settings to Android adapter display list; rows 0 -> 1
```

No MorpheSettingsEntry exception appears in the extracted matches. The log proves the helper appended a row to the reflected list, but it does not prove RecyclerView was notified or that the target adapter was the visible root Settings adapter.

The hook is injected at the end of `Lkn8.J()V`. That is after Telegram's own rebuild method has executed its notification call. The helper previously appended to `Lkn8.w` but did not notify the adapter again. The source now invokes `notifyDataSetChanged()` after appending and logs the adapter class, source-array length, and resulting adapter item count. This addresses the late-notification gap and gives a more useful next diagnostic if the row is still absent.

## Telegram Web startup crash

The Web crash is:

```
java.lang.NullPointerException
Attempt to read from field
TLRPC$TL_help_appUpdate.can_not_skip on a null object reference
at h25.run(...)
```

The 13.4.3 Disable auto-update patch was replacing writes to the Web update-object cache field with null. That conflicts with the update runnable, which dereferences `can_not_skip`. The Web-specific source repair now preserves the update object and suppresses the identified `h25.run()V` update UI runnable instead. A fingerprint requires the runnable to contain the exact `TL_help_appUpdate.can_not_skip` field read before applying the early return. The 13.4.3 Web update-cache null-store hook has been removed from the generic update-store mutation list.

## Source commits pushed to test

- `643d5cda62b1478632888f4dddae2ee32b9a9b14` — notify Android Settings adapter after insertion.
- `5978b60607bbb3bc78487fc25c9ddaeb9d2721e7` — preserve Web update response object and suppress the crashing update runnable.
- `53bdc8b449dae58ec7fd4b438e8fa3ec679f16ca` — add adapter class/source count/item count diagnostics.

## Verification limits

These are source-level repairs based on the supplied logs and current patch implementation. No Gradle build, MPP build, patcher execution, rebuilt APK, installation, or device runtime test was performed here. The Settings entry is not declared fixed until the rebuilt APK visibly shows it. The new adapter log should now include `adapter=`, `sourceRows=`, and `adapterItemCount=`; if still missing, those values will distinguish a stale notification from hooking the wrong adapter/list.
