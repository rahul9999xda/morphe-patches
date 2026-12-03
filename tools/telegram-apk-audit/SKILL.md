# Skill: Telegram APK update and patch-regression forensics

## Required inputs
1. Clean APK for the exact package, version and build.
2. Patched APK from the target branch.
3. Current main and test-branch source for each failing patch.
4. Full patcher error or complete FATAL EXCEPTION / VerifyError logcat stack trace for an installed-app crash.

Never mix Android and Web DEX mappings. Record package, version, build and SHA-256 for every artifact.

## Procedure
1. Inventory all classes*.dex files. Do not assume app classes remain in classes.dex; patchers can relocate classes between DEX files.
2. Resolve the exact method descriptor from DEX. Use telegram_dex_audit.py --method with owner, method name, parameter descriptors and return descriptor. Inspect register operands and invoke/field references.
3. Generate a candidate Kotlin Fingerprint with --emit-fingerprint. Add semantic filters based on distinctive field/method references and access flags. A name/signature match alone does not establish method semantics.
4. Compare code-unit counts, register counts, incoming/outgoing registers and try counts. For any replacement, preserve the original instruction width unless branch offsets and exception ranges are deliberately recalculated and verified.
5. Audit register types, invoke receiver/arguments, contiguous wide-register pairs, result consumption, static/instance flags and 35c register limits.
6. Compare the patch against the working main branch. Keep legacy fingerprints and implementations independently identifiable; add a version-specific branch rather than broadening or overwriting known-good matchers.
7. Audit startup hooks in assembled DEX. Verify the exact value and type in every invoke argument register. DEX const/4 is signed 4-bit (-8 through 7); positive profile IDs 8 and 9 require const/16. Validate emitted instructions after insertion, not just the Kotlin source string.
8. Rebuild, then run the toolkit against clean and patched APKs. Do not install/distribute an APK if a static check fails. If checks pass but startup fails, use logcat to identify the failing class and method.
9. Commit only necessary source/tooling files, include artifact hashes and audit output, and never claim a build/device test unless it completed.

## Current 13.4.3 finding
The supplied test.1.1.13 APK calls MorpheForwardingRuntime.install(I) immediately after NotificationCenter.addObserver with v0 still holding the NotificationCenter object. The required profile constant is absent. The repair uses const/16 for profile 8/9 and asserts that the emitted constant writes the same register consumed by install(I).

The Anti-Delete dispatcher and push paths preserve code width and try counts; both delete-map removal invokes reuse the getter's map/key registers, and the delete push callback is NOPed while the reaction callback remains. These are structural checks, not device-runtime proof.