package app.template.patches.telegram.ghost

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_1350_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_1350_COMPATIBILITY
import app.template.patches.telegram.signature.telegramSpoofDependency
import app.template.patches.telegram.Telegram1346SendTypingAndroidFingerprint
import app.template.patches.telegram.Telegram1346SendTypingWebFingerprint
import app.template.patches.telegram.Telegram1350SendTypingAndroidFingerprint
import app.template.patches.telegram.Telegram1350SendTypingWebFingerprint

/**
 * Telegram Android and Web 13.4.6 / 13.5.0 use independently mapped controller-level
 * sendTyping dispatchers.
 */
@Suppress("unused")
val telegramHideTypingPatch = patch(
    name = "Hide typing indicator",
    description = "Blocks Telegram's controller-level sendTyping dispatch.",
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY,
        TELEGRAM_WEB_COMPATIBILITY,
        TELEGRAM_1350_COMPATIBILITY,
        TELEGRAM_WEB_1350_COMPATIBILITY,
    )
    dependsOn(telegramSpoofDependency())

    execute {
        val currentMethod = requireNotNull(
            Telegram1346SendTypingAndroidFingerprint.methodOrNull
                ?: Telegram1346SendTypingWebFingerprint.methodOrNull
                ?: Telegram1350SendTypingAndroidFingerprint.methodOrNull
                ?: Telegram1350SendTypingWebFingerprint.methodOrNull
        ) {
            "Missing Telegram MessagesController.sendTyping dispatcher"
        }
        currentMethod.addInstructions(0, """
            const/4 v0, 0x0
            return v0
        """)
    }
}
