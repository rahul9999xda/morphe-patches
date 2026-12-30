package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1350ChannelSwitchCompletionAndroidFingerprint
import app.template.patches.telegram.Telegram1350ChannelSwitchCompletionWebFingerprint

/**
 * Disables the pull-down-to-switch-to-another-unread-channel action.
 * The 13.5.0 handler is mapped by its navigation Bundle keys, not by UI class name alone.
 */
@Suppress("unused")
val telegramDisableChannelSwitchingPatch = patch(
    name = "Disable channel switching",
    description = "Disables the pull-down gesture that switches to another unread channel.",
    default = false,
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    execute {
        val methods = listOf(
            Telegram1350ChannelSwitchCompletionAndroidFingerprint.methodOrNull,
            Telegram1350ChannelSwitchCompletionWebFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(methods.size == 1) {
            "Expected exactly one Telegram 13.5.0 pull-to-switch completion handler, found ${methods.size}"
        }
        methods.single().addInstructions(0, "return-void")
    }
}
