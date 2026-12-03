# Telegram Patch and Fingerprint Audit Toolkit

The normal audit does NOT require a patched APK. Use the clean/original Telegram APK for exact DEX discovery and the repository source for implementation/fingerprint checks. Python 3 standard library only.

## Source audit
~~~bash
python3 tools/telegram-apk-audit/telegram_dex_audit.py --source-root .
~~~
Detects duplicate fingerprint declarations and reports unresolved-looking fingerprint references for manual review. Cross-package references can be valid, so review output is not automatically treated as a failure.

## Clean APK method discovery
~~~bash
python3 tools/telegram-apk-audit/telegram_dex_audit.py --apk Telegram-clean.apk --class 'Lorg/telegram/messenger/MessagesController;'
python3 tools/telegram-apk-audit/telegram_dex_audit.py --apk Telegram-clean.apk --search sendTyping
python3 tools/telegram-apk-audit/telegram_dex_audit.py --apk Telegram-clean.apk --method 'Ld87;->X3(Ljava/util/ArrayList;Ljava/util/ArrayList;Ljava/util/ArrayList;ZI)Z' --fingerprint
~~~

All classes*.dex entries are inspected. Use Android and Web clean APKs separately. The tool reports the APK SHA-256, exact descriptor, access flags, register counts, try count, code-unit count and invoke references/registers. Fingerprint output is a candidate only: add semantic filters and prove uniqueness in the target variant.

The toolkit does not claim to infer method semantics or guarantee runtime correctness. For instruction edits, independently review register types, wide pairs, invoke argument order, branch offsets, payload alignment and try/catch boundaries. Run the MPP build after source changes. A patched APK is optional only for a separate binary-regression investigation, never a prerequisite for ordinary discovery or source audit.
