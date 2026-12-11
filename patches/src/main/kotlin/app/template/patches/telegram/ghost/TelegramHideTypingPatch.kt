package app.template.patches.telegram.ghost

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.signature.telegramSpoofDependency
import app.template.patches.telegram.Telegram1346SendTypingAndroidFingerprint
import app.template.patches.telegram.Telegram1346SendTypingWebFingerprint

/**
 * Telegram and Telegram Web use independently mapped controller-level
 * sendTyping dispatchers. Older named builds retain their legacy overloads.
 */
@Suppress("unused")
val telegramHideTypingPatch = patch(
    name = "Hide typing indicator",
    description = "Blocks Telegram's controller-level sendTyping dispatch.",
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY,
        TELEGRAM_WEB_COMPATIBILITY,
    )
    dependsOn(telegramSpoofDependency())

    execute {
        val currentR8Method = requireNotNull(
            Telegram1346SendTypingAndroidFingerprint.methodOrNull
                ?: Telegram1346SendTypingWebFingerprint.methodOrNull
        ) {
            "Missing Telegram 13.4.6 MessagesController.sendTyping dispatcher"
        }
        currentR8Method.addInstructions(0, """
            const/4 v0, 0x0
            return v0
        """)
    }
}
