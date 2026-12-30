# Telegram 13.5.0 Voice to Music repair

Android uses `Lg27;->W3(TLRPC$Document)Z`; Web uses `Lh27;->W3(TLRPC$Document)Z`. Both methods test `TL_documentAttributeAudio.voice` and then retain the stock MIME/attribute classifier (including the FLAC path). The patch now targets those 13.5.0 methods and only returns true for voice-note audio attributes; all other documents fall through unchanged.

Static DEX verifier: `tools/verify_telegram1350_voice_to_music.py`. No Gradle/patcher/APK/device test is claimed.
