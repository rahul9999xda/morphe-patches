# Log-driven repair audit: Telegram 13.4.3 Android

Date: 2026-12-05
Target: Telegram 13.4.3 (74031), Android 17/API 37, Samsung SM-S928B

## Source evidence

### 1. Anti-Delete startup crash

Uploaded file: `crash-org-telegram-messenger-05_12-05-58-09_446.log`

The fatal exception is:

```
java.lang.VerifyError: Verifier rejected class d87:
boolean d87.X3(ArrayList, ArrayList, ArrayList, boolean, int)
register v3 has type Reference: java.util.ArrayList but expected Long (Low Half)
```

The patched APK's `Ld87;->X3(...)` remote-delete dispatcher had its `ArrayList.addAll` call replaced by `Lbd6;->l(J)V`. The replacement reused the register pair from an earlier `Lbd6;->f(J)Object` lookup at the later addAll location. In that intervening code, Telegram had already reused the low-key register for an ArrayList. This exactly matches the ART verifier failure.

Repair pushed:
- Keep the original `ArrayList.addAll` call intact.
- Insert `Lbd6;->l(J)V` immediately after the corresponding map lookup's `move-result-object`, while the original map receiver and wide key registers are still live.
- Retain the existing checks that the lookup result is the addAll receiver, the key pair is contiguous, the invoke registers are encodable, and the map remover is an instance method of the same map class.

This prevents the observed stale-register verifier failure. It still requires a fresh MPP build and device test; no runtime success is claimed.

### 2. Morphe Settings row not visible

Uploaded file: `05_12-06-00-00_853.log`

The log contains two successful helper messages:

```
Appended Morphe Settings row to Android Settings model; rows 139 -> 140
```

There is no `Could not append Android Settings row`, no context-resolution error, and no `MorpheSettingsActivity` launch in this log. Thus the previous theory that row construction/context resolution failed is not supported.

APK inspection of clean Telegram 13.4.3 established:
- `Lkn8;->H(ActionBarTheme)[Ljn8;` creates the settings source-row array.
- `Lkn8;->J()V` rebuilds the adapter's display lists.
- The adapter's visible row count and item lookup use the `w` ArrayList, while `H` returns a separate source array stored in `c`.
- The prior patch appended only to H's returned source array. That log proved the source array grew from 139 to 140, but did not prove the actual displayed `w` list grew.

Repair pushed:
- Add fingerprint `Telegram1343SettingsAdapterRebuildAndroidFingerprint` for `Lkn8;->J()V`.
- Remove the Android 13.4.3 H-array hook from the active patch path.
- Inject `MorpheSettingsEntry.appendAndroidSettingsAdapterItem(Object)` at each return of J.
- The helper appends a native `jn8` row to the actual `Lkn8.w` display list, uses the adapter's `h` Context, reuses a valid native row template, avoids duplicates, and logs the visible-list count before/after.

This is a source-level repair based on the adapter fields and methods found in the clean 13.4.3 DEX. It still requires a fresh MPP build and device verification. If it does not appear, the new log line should be `Appended Morphe Settings to Android adapter display list`; a failure logs the exact reflection/construction exception.

## Commits pushed to test

- `43e4dd214035e98371c19e2158fef12efe409175` — Anti-Delete wide-key register liveness repair
- `041fd16d928eef1c0cdba0f0254cd5efcfed535d` — Android adapter display-list append helper
- `74e64cba7701a99dd170c365d83bbd2730ba7e7c` — Android adapter rebuild fingerprint
- `4611d56a65756720606098b386d40e85535f5a14` — move Android Settings injection to adapter rebuild
- `0153c07c3e59c8eb8aab5af4e6841f58f5ac1828` — supported register-layout validation
- `d0449e1eed0daa34a3be414011143203e7bd3536` — clean up adapter helper and avoid source-array early return
- `5210623d4e0cd1f15cd70a96e1afe4d4cd2754d9` — preserve the 13.4.0 legacy map-remover fallback
- `aab76b724f7bdb45ffe5cddfd131038ae3d70dd8` — restore the still-used instruction replacement import

## Verification limits

No Gradle build, MPP build, patcher execution, or device runtime test was run here. The repository workflow `.github/workflows/build-test-mpp.yml` is manual-dispatch only, and no workflow-dispatch action is available in this session. These are concrete source repairs derived from the two supplied logs and DEX inspection, not yet a verified release artifact.
