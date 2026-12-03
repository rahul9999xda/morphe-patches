# Telegram APK / DEX audit toolkit

Python 3 standard-library only. No JADX, apktool, Android SDK or network required.

Run:
  python3 telegram_dex_audit.py --stock clean.apk --patched patched.apk

Inspect an exact method and emit a Kotlin fingerprint:
  python3 telegram_dex_audit.py --stock clean.apk --patched patched.apk --method 'Ld87;->X3(Ljava/util/ArrayList;Ljava/util/ArrayList;Ljava/util/ArrayList;ZI)Z' --emit-fingerprint

Method mode prints exact descriptors, register/ins/outs/try counts, code-unit offsets and invoke references. Generated fingerprints are candidates only: add semantic filters and require exactly one match per variant.

The 13.4.3 Android audit checks the Application.onCreate install(I) profile argument, Anti-Delete dispatcher code width and map-get/remove register pairs, push-delete NOP suppression with reaction callback retained, and the Morphe profile attachment hook.

The supplied test.1.1.13 APK fails the startup check: install(I) is called with v0 immediately after a NotificationCenter method that uses v0 as an object receiver; no integer profile constant is loaded. Positive profile IDs 8/9 cannot be encoded by signed const/4; use const/16 and verify the emitted DEX. The audited Anti-Delete paths preserve widths, try counts and map getter/remover register pairs.

This is a structural audit, not a complete ART verifier or device test. If it passes but the app still crashes, capture the full FATAL EXCEPTION stack trace from adb logcat before changing additional fingerprints.