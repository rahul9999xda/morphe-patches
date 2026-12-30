# Telegram 13.5.0 Download Boost — verified migration increment

## Inputs
- Telegram Android 13.5.0 build 74941 APK SHA-256: `b506705ac123d3bf6d3f17aeecf76337a0ee77e196ff9985bba894299b5c372c`
- Telegram Web 13.5.0 build 74949 APK SHA-256: `6c14dc1eaea56bb7bd042ec89b97cec667a442caffb85225686c2e8be6e59be9`
- Disassembler: baksmali 3.0.10
- All four DEX files per APK were disassembled.

## Confirmed targets
| APK | FileLoadOperation | Method |
|---|---|---|
| Android | `La94;` | `r()V` |
| Web | `Lb94;` | `r()V` |

Both methods invoke their own `u()V` policy initializer and then select active values into `i0:I` (chunk size) and `j0:I` (parallel part count). Both owners declare the same policy inputs: `o:I`, `p:B`, `q:B`. Constructors initialize these to 128 KiB / 4 / 4; `u()` adjusts them to 512 KiB / 8 / 8 or 128 KiB / 4 / 4 based on Telegram's device policy.

## Repair
- Added independent Android/Web 13.5.0 fingerprints and compatibility targets.
- Replaced stale 13.4.6 owner/field assumptions in Download Boost.
- Injects 1 MiB / 12 / 12 policy inputs immediately after `u()`, before the existing selector reads them.
- Preserves Telegram's small-file chunk path, special transfer path and explicit small-chunk retry branches.
- Kept the 13.4.6 compatibility constants intact; only this migrated patch opts into the new target pair.

## Static verification
- Android and Web each contain exactly one matching `r()V` target.
- Both have one `u()V` call in `r()`.
- Both read the expected policy inputs and write the active chunk/part fields.
- No protected-forward, automation, backup/restore, or Morphe Settings files changed.

## Limits
This is static DEX verification, not a Gradle build, patcher run, rebuilt APK, or device throughput test. Other 13.5.0 patches remain unadvertised until independently migrated.
