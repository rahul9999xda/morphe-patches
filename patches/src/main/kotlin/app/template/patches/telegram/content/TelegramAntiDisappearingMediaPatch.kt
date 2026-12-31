package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramAndroidTimedMediaReadFingerprint
import app.template.patches.telegram.TelegramWebTimedMediaReadFingerprint
import app.template.patches.telegram.TelegramAndroidMessageObjectTimedMediaClassifierFingerprint
import app.template.patches.telegram.TelegramWebMessageObjectTimedMediaClassifierFingerprint
import app.template.patches.telegram.TelegramAndroidMessageObjectDialogIdFingerprint
import app.template.patches.telegram.TelegramWebMessageObjectDialogIdFingerprint
import app.template.patches.telegram.TelegramAndroidTimedMediaStorageFingerprint
import app.template.patches.telegram.TelegramWebTimedMediaStorageFingerprint

@Suppress("unused")
val telegramAntiDisappearingMediaPatch = patch(
    name = "Anti-disappearing media",
    description = "Retains received timed and view-once media by blocking Telegram's read-content expiry request and protecting the corresponding local media cleanup; pair with Anti-delete for remote deletion updates.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)

    execute {
        val androidStorage = TelegramAndroidTimedMediaStorageFingerprint.methodOrNull
        val webStorage = TelegramWebTimedMediaStorageFingerprint.methodOrNull
        require((androidStorage != null).xor(webStorage != null)) {
            "Expected exactly one Telegram 13.5.0 timed-media storage cleanup runnable; Android=${androidStorage != null}, Web=${webStorage != null}"
        }
        val androidProfile = androidStorage != null

        val readMethod = if (androidProfile)
            TelegramAndroidTimedMediaReadFingerprint.methodOrNull
        else TelegramWebTimedMediaReadFingerprint.methodOrNull
        val messageClassifier = if (androidProfile)
            TelegramAndroidMessageObjectTimedMediaClassifierFingerprint.methodOrNull
        else TelegramWebMessageObjectTimedMediaClassifierFingerprint.methodOrNull
        val messageDialogId = if (androidProfile)
            TelegramAndroidMessageObjectDialogIdFingerprint.methodOrNull
        else TelegramWebMessageObjectDialogIdFingerprint.methodOrNull

        requireNotNull(messageClassifier) {
            "Missing Telegram 13.5.0 MessageObject.g6(Message) timed-media classifier"
        }.also { method ->
            require(method.accessFlags and 0x8 != 0 &&
                method.parameterTypes == listOf("Lorg/telegram/tgnet/TLRPC\$Message;") &&
                method.returnType == "Z") {
                "Telegram 13.5.0 MessageObject.g6(Message) descriptor/access changed"
            }
        }
        requireNotNull(messageDialogId) {
            "Missing Telegram 13.5.0 MessageObject.E0(Message) dialog-id resolver"
        }.also { method ->
            require(method.accessFlags and 0x8 != 0 &&
                method.parameterTypes == listOf("Lorg/telegram/tgnet/TLRPC\$Message;") &&
                method.returnType == "J") {
                "Telegram 13.5.0 MessageObject.E0(Message) descriptor/access changed"
            }
        }

        val expectedMessageObject = if (androidProfile) "Lg27;" else "Lh27;"
        val read = requireNotNull(readMethod) {
            "Missing Telegram 13.5.0 MessagesController.E3($expectedMessageObject) read-content path"
        }
        require(read.accessFlags and 0x8 == 0 && read.parameterTypes == listOf(expectedMessageObject) &&
            read.returnType == "V") {
            "Telegram 13.5.0 MessagesController.E3 signature changed; refusing to intercept the wrong method"
        }
        require(read.implementation != null) {
            "Telegram 13.5.0 MessagesController.E3 has no implementation"
        }

        // E3 marks media contents as read and sends messages.readMessageContents /
        // channels.readMessageContents. Skip this only for received timed/view-once media.
        // The SecretMediaViewer q0 Runnable is intentionally left untouched: it is UI teardown.
        read.addInstructions(
            0,
            """
                move-object/from16 v0, p1
                invoke-static {v0}, Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;->shouldSuppressTimedMediaRead1350(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :morphe_timed_media_stock_read
                return-void
                :morphe_timed_media_stock_read
            """.trimIndent(),
        )

        installTelegramTimedMediaRetentionHooks(androidProfile)
    }
}
