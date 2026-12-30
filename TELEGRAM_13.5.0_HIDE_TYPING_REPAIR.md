# Telegram 13.5.0 Hide Typing — verified migration increment

## Confirmed mapping
Both Android and Web use `Lra7;->X4(IIJJLjava/lang/String;)Z` as the controller-level typing dispatcher. The method constructs a dedicated `messages.setTyping` TLMethod request:
- Android request class: `Lird;`
- Web request class: `Lisd;`

Both request classes expose the RPC name `messages.setTyping`; the dispatcher populates the peer and action, then sends it through ConnectionsManager.

## Repair
Added 13.5.0 fingerprints for the Android/Web controller dispatcher and extended Hide Typing compatibility to both 13.5.0 APKs. The patch returns false before request construction, blocking the typing dispatch while leaving other controller and message operations untouched.

## Verification
`tools/verify_telegram1350_hide_typing.py` verifies the exact method signature, dedicated request class/action field and unique TLMethod sendRequest path in each DEX dump.

## Limits
Static DEX/source verification only. No Gradle build, patcher execution, APK rebuild, or runtime/device test is claimed.
