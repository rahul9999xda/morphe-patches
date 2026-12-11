package app.template.patches.telegram.premium

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.MessagesControllerIsTranslationsAutoEnabledFingerprint
import app.template.patches.telegram.MessagesControllerIsTranslationsManualEnabledFingerprint
import app.template.patches.telegram.SharedConfigGetDevicePerformanceClassFingerprint

import app.template.patches.telegram.UserConfigGetMaxAccountCountFingerprint
import app.template.patches.telegram.UserConfigHasPremiumOnAccountsFingerprint
import app.template.patches.telegram.TelegramR8MessagesControllerIsPremiumUserNormalFingerprint
import app.template.patches.telegram.TelegramR8UserConfigIsPremiumFingerprint
import app.template.patches.telegram.TelegramR8MessagesControllerIsPremiumUserWebFingerprint
import app.template.patches.telegram.TelegramR8TranslationsManualNormalFingerprint
import app.template.patches.telegram.TelegramR8TranslationsManualWebFingerprint
import app.template.patches.telegram.TelegramR8TranslationsAutoNormalFingerprint
import app.template.patches.telegram.TelegramR8TranslationsAutoWebFingerprint
import app.template.patches.telegram.TelegramR8DevicePerformanceClassNormalFingerprint
import app.template.patches.telegram.TelegramR8DevicePerformanceClassWebFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency

private val telegram1346PremiumUserAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "F2", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$User;"),
)
private val telegram1346PremiumUserWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "F2", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$User;"),
)
private val telegram1346UserConfigPremiumAndroidFingerprint = Fingerprint(
    definingClass = "La6c;", name = "p", returnType = "Z", parameters = emptyList(),
)
private val telegram1346UserConfigPremiumWebFingerprint = Fingerprint(
    definingClass = "Le7c;", name = "p", returnType = "Z", parameters = emptyList(),
)

@Suppress("unused")
val telegramPremiumPatch = patch(
    name = "Unlock Premium",
    description = "Unlocks Telegram 13.4.6 local Premium entitlement gates and available Premium conveniences.",
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY,
        TELEGRAM_WEB_COMPATIBILITY,
    )

    dependsOn(telegramSpoofDependency())

    execute {
        // Select only fingerprints belonging to Telegram Android/Web targets.
        val premiumUserMethod = requireNotNull(
            telegram1346PremiumUserAndroidFingerprint.methodOrNull
                ?: telegram1346PremiumUserWebFingerprint.methodOrNull,
        ) { "Missing Telegram 13.4.6 MessagesController.isPremiumUser(User)Z gate" }

        premiumUserMethod.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        // The old named UserConfig fingerprint remains a legacy-only fallback.
        val userConfigPremium = requireNotNull(
            telegram1346UserConfigPremiumAndroidFingerprint.methodOrNull
                ?: telegram1346UserConfigPremiumWebFingerprint.methodOrNull,
        ) { "Missing Telegram 13.4.6 UserConfig premium gate" }
        userConfigPremium.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        // Translation toggles are present in the Telegram and Telegram Web targets.
        val translationsManual =
            TelegramR8TranslationsManualNormalFingerprint.methodOrNull
                ?: TelegramR8TranslationsManualWebFingerprint.methodOrNull
                ?: MessagesControllerIsTranslationsManualEnabledFingerprint.methodOrNull
        translationsManual?.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        val translationsAuto =
            TelegramR8TranslationsAutoNormalFingerprint.methodOrNull
                ?: TelegramR8TranslationsAutoWebFingerprint.methodOrNull
                ?: MessagesControllerIsTranslationsAutoEnabledFingerprint.methodOrNull
        translationsAuto?.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        UserConfigHasPremiumOnAccountsFingerprint.methodOrNull?.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        UserConfigGetMaxAccountCountFingerprint.methodOrNull?.addInstructions(0, """
            const/16 v0, 0x3E7
            return v0
        """)

        // Device performance class is only changed on the two targets where
        // the exact R8/legacy accessor is known.
        val devicePerformanceClass =
            TelegramR8DevicePerformanceClassNormalFingerprint.methodOrNull
                ?: TelegramR8DevicePerformanceClassWebFingerprint.methodOrNull
                ?: SharedConfigGetDevicePerformanceClassFingerprint.methodOrNull
        devicePerformanceClass?.addInstructions(0, """
            const/4 v0, 0x2
            return v0
        """)
    }
}
