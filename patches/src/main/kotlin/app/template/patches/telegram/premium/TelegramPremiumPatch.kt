package app.template.patches.telegram.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramAndroidPremiumUserFingerprint
import app.template.patches.telegram.TelegramWebPremiumUserFingerprint
import app.template.patches.telegram.TelegramAndroidUserConfigPremiumFingerprint
import app.template.patches.telegram.TelegramWebUserConfigPremiumFingerprint
import app.template.patches.telegram.TelegramAndroidUserConfigHasPremiumOnAccountsFingerprint
import app.template.patches.telegram.TelegramWebUserConfigHasPremiumOnAccountsFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency

@Suppress("unused")
val telegramPremiumPatch = patch(
    name = "Unlock Premium",
    description = "Unlocks Telegram 13.5.0 local Premium entitlement gates in MessagesController and UserConfig.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val premiumUserMethods = listOf(
            TelegramAndroidPremiumUserFingerprint.methodOrNull,
            TelegramWebPremiumUserFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(premiumUserMethods.size == 1) {
            "Expected exactly one Telegram 13.5.0 MessagesController.isPremiumUser(User)Z gate, found ${premiumUserMethods.size}"
        }
        premiumUserMethods.single().addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        val androidPremium = TelegramAndroidUserConfigPremiumFingerprint.methodOrNull
        val webPremium = TelegramWebUserConfigPremiumFingerprint.methodOrNull
        val premiumMethods = listOfNotNull(androidPremium, webPremium).distinct()
        require(premiumMethods.size == 1) {
            "Expected exactly one Telegram 13.5.0 UserConfig.isPremium()Z gate, found ${premiumMethods.size}"
        }
        premiumMethods.single().addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        val androidAccounts = TelegramAndroidUserConfigHasPremiumOnAccountsFingerprint.methodOrNull
        val webAccounts = TelegramWebUserConfigHasPremiumOnAccountsFingerprint.methodOrNull
        val accountMethods = listOfNotNull(androidAccounts, webAccounts).distinct()
        require(accountMethods.size == 1) {
            "Expected exactly one Telegram 13.5.0 UserConfig.hasPremiumOnAccounts()Z gate, found ${accountMethods.size}"
        }
        accountMethods.single().addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)
    }
}
