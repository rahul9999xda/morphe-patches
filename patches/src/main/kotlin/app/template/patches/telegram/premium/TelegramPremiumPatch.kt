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
import app.template.patches.telegram.TelegramTranslationsAutoFingerprint
import app.template.patches.telegram.TelegramAndroidDevicePerformanceClassFingerprint
import app.template.patches.telegram.TelegramWebDevicePerformanceClassFingerprint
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

        // The 13.5.0 automatic-translation gate reads the shared translations_auto_enabled
        // preference (Lis/Lks.b3) and returns false only when its value is "disabled".
        val translationsAuto = requireNotNull(TelegramTranslationsAutoFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 automatic-translation entitlement gate"
        }
        require(translationsAuto.definingClass == "Lra7;" &&
            translationsAuto.name == "Q2" &&
            translationsAuto.parameterTypes.isEmpty() &&
            translationsAuto.returnType == "Z") {
            "Telegram 13.5.0 automatic-translation fingerprint resolved to an unexpected method"
        }
        translationsAuto.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        // Device performance class: return the highest supported local class, preserving
        // the existing Premium convenience behavior for both Android and Web.
        val androidPerformanceClass = TelegramAndroidDevicePerformanceClassFingerprint.methodOrNull
        val webPerformanceClass = TelegramWebDevicePerformanceClassFingerprint.methodOrNull
        val performanceMethods = listOfNotNull(androidPerformanceClass, webPerformanceClass).distinct()
        require(performanceMethods.size == 1) {
            "Expected exactly one Telegram 13.5.0 device-performance-class accessor, found ${performanceMethods.size}"
        }
        val performanceMethod = performanceMethods.single()
        require(performanceMethod.name == "o" &&
            performanceMethod.parameterTypes.isEmpty() &&
            performanceMethod.returnType == "I") {
            "Telegram 13.5.0 device-performance-class fingerprint resolved to an unexpected method"
        }
        performanceMethod.addInstructions(0, """
            const/4 v0, 0x2
            return v0
        """)
    }
}
