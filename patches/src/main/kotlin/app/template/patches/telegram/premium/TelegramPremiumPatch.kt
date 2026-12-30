package app.template.patches.telegram.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1350PremiumUserAndroidFingerprint
import app.template.patches.telegram.Telegram1350PremiumUserWebFingerprint
import app.template.patches.telegram.Telegram1350UserConfigPremiumAndroidFingerprint
import app.template.patches.telegram.Telegram1350UserConfigPremiumWebFingerprint
import app.template.patches.telegram.Telegram1350UserConfigHasPremiumOnAccountsAndroidFingerprint
import app.template.patches.telegram.Telegram1350UserConfigHasPremiumOnAccountsWebFingerprint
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
            Telegram1350PremiumUserAndroidFingerprint.methodOrNull,
            Telegram1350PremiumUserWebFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(premiumUserMethods.size == 1) {
            "Expected exactly one Telegram 13.5.0 MessagesController.isPremiumUser(User)Z gate, found ${premiumUserMethods.size}"
        }
        premiumUserMethods.single().addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        val androidPremium = Telegram1350UserConfigPremiumAndroidFingerprint.methodOrNull
        val webPremium = Telegram1350UserConfigPremiumWebFingerprint.methodOrNull
        val premiumMethods = listOfNotNull(androidPremium, webPremium).distinct()
        require(premiumMethods.size == 1) {
            "Expected exactly one Telegram 13.5.0 UserConfig.isPremium()Z gate, found ${premiumMethods.size}"
        }
        premiumMethods.single().addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        val androidAccounts = Telegram1350UserConfigHasPremiumOnAccountsAndroidFingerprint.methodOrNull
        val webAccounts = Telegram1350UserConfigHasPremiumOnAccountsWebFingerprint.methodOrNull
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
