# Skill: Telegram patch, fingerprint and implementation maintenance

Use this process for every Telegram Android/Web update and whenever a patch fails. Patched APKs are not required.

## Inputs
- Clean/original APK for each exact target variant (Android and Web separately).
- Current repository source and working main-branch implementation.
- Failing patch name and full patcher/build error; for app crashes, full logcat FATAL EXCEPTION or VerifyError stack.
- Version/build identifiers and SHA-256 for each clean APK.

## DEX discovery from clean APK
1. Inventory all classes*.dex. Never assume the target class remains in classes.dex.
2. Use the toolkit with --class to enumerate a class, or --search to find method-name/descriptor candidates.
3. Use --method with the complete owner, name, parameter and return descriptors. Confirm exactly one intended match in each target variant.
4. Review access flags, code-unit offsets, register/ins/outs/try counts and invoke references/register operands.
5. Use --fingerprint to generate only a candidate declaration. Add semantic filters based on distinctive references, field access and instruction patterns; a signature alone is insufficient.

## Source and patch implementation audit
1. Run --source-root . to detect duplicate fingerprint declarations and list suspicious fingerprint references for manual review.
2. Trace each failing patch from entry point through imports, fingerprints, constants, extension hooks, helpers and patch dependencies.
3. Compare against the working main implementation. Preserve legacy fingerprints and behavior independently; add version-specific branches rather than overwriting known-good paths.
4. Check Android and Web mappings independently, version gates, package support, registration order, nullability, Kotlin types, imports and extension API compatibility.
5. Verify every fingerprint's owner, method name, parameters, return type, access flags and semantic filters against the clean APK. Reject ambiguous or broad matchers.
6. For DEX edits, review opcode format, register types, invoke receiver/arguments, wide register pairs, result moves, branch offsets, payload alignment and exception ranges.
7. For startup hooks, prove the process path, injected value/type and exact register passed to the invoke. DEX const/4 is signed four-bit; positive 8/9 require const/16.
8. Run source checks and the MPP build. Static analysis passing is not proof of runtime safety.
9. If startup still crashes, use the complete logcat exception to identify the exact class/method and reproduce against the clean APK.
10. Commit minimal changes with reproducible commands and artifact hashes; update this skill when a new failure class is found.

## Guardrails
- No patched APK dependency for ordinary audit, method discovery, fingerprint generation or source review.
- Never reuse obfuscated Android descriptors in Web without separate verification.
- Never remove legacy support to make a new version match.
- Never suppress ambiguity or force first-match selection.
- Never claim a build, patch or device test unless it actually completed.
