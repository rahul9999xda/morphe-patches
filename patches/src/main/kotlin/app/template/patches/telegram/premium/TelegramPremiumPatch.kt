package app.template.patches.telegram.premium

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_1346_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_1346_COMPATIBILITY
import app.template.patches.telegram.MessagesControllerIsPremiumUserFingerprint
import app.template.patches.telegram.MessagesControllerIsTranslationsAutoEnabledFingerprint
import app.template.patches.telegram.MessagesControllerIsTranslationsManualEnabledFingerprint
import app.template.patches.telegram.SharedConfigGetDevicePerformanceClassFingerprint

import app.template.patches.telegram.UserConfigGetMaxAccountCountFingerprint
import app.template.patches.telegram.UserConfigHasPremiumOnAccountsFingerprint
import app.template.patches.telegram.UserConfigIsPremiumFingerprint
import app.template.patches.telegram.Telegram1344PremiumUserAndroidFingerprint
import app.template.patches.telegram.Telegram1344PremiumUserWebFingerprint
import app.template.patches.telegram.Telegram1344UserConfigPremiumAndroidFingerprint
import app.template.patches.telegram.Telegram1344UserConfigPremiumWebFingerprint
import app.template.patches.telegram.Telegram1343PremiumUserAndroidFingerprint
import app.template.patches.telegram.Telegram1343PremiumUserWebFingerprint
import app.template.patches.telegram.Telegram1343UserConfigPremiumAndroidFingerprint
import app.template.patches.telegram.Telegram1343UserConfigPremiumWebFingerprint
import app.template.patches.telegram.Telegram1342PremiumUserAndroidFingerprint
import app.template.patches.telegram.Telegram1342PremiumUserWebFingerprint
import app.template.patches.telegram.Telegram1342UserConfigPremiumAndroidFingerprint
import app.template.patches.telegram.Telegram1342UserConfigPremiumWebFingerprint
import app.template.patches.telegram.Telegram1341PremiumUserAndroidFingerprint
import app.template.patches.telegram.Telegram1341PremiumUserWebFingerprint
import app.template.patches.telegram.Telegram1341UserConfigPremiumAndroidFingerprint
import app.template.patches.telegram.Telegram1341UserConfigPremiumWebFingerprint
import app.template.patches.telegram.Telegram1340PremiumUserNormalFingerprint
import app.template.patches.telegram.Telegram1340PremiumUserWebFingerprint
import app.template.patches.telegram.Telegram1340UserConfigPremiumNormalFingerprint
import app.template.patches.telegram.Telegram1340UserConfigPremiumWebFingerprint
import app.template.patches.telegram.Telegram1331PremiumUserNormalFingerprint
import app.template.patches.telegram.Telegram1331PremiumUserWebFingerprint
import app.template.patches.telegram.Telegram1331UserConfigPremiumNormalFingerprint
import app.template.patches.telegram.Telegram1331UserConfigPremiumWebFingerprint
import app.template.patches.telegram.TelegramR8MessagesControllerIsPremiumUserNormalFingerprint
import app.template.patches.telegram.TelegramR8UserConfigIsPremiumFingerprint
import app.template.patches.telegram.TelegramR8MessagesControllerIsPremiumUserWebFingerprint
import app.template.patches.telegram.TelegramR8TranslationsManualNormalFingerprint
import app.template.patches.telegram.TelegramR8TranslationsManualWebFingerprint
import app.template.patches.telegram.TelegramR8TranslationsAutoNormalFingerprint
import app.template.patches.telegram.TelegramR8TranslationsAutoWebFingerprint
import app.template.patches.telegram.TelegramR8DevicePerformanceClassNormalFingerprint
import app.template.patches.telegram.TelegramR8DevicePerformanceClassWebFingerprint
import app.template.patches.telegram.Telegram1346TranslationsManualAndroidFingerprint
import app.template.patches.telegram.Telegram1346TranslationsManualWebFingerprint
import app.template.patches.telegram.Telegram1346TranslationsAutoAndroidFingerprint
import app.template.patches.telegram.Telegram1346TranslationsAutoWebFingerprint
import app.template.patches.telegram.Telegram1346DevicePerformanceClassAndroidFingerprint
import app.template.patches.telegram.Telegram1346DevicePerformanceClassWebFingerprint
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
    description = "Unlocks the local Premium entitlement gates and supported legacy Premium conveniences.",
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY,
        TELEGRAM_WEB_COMPATIBILITY,
        TELEGRAM_1346_COMPATIBILITY,
        TELEGRAM_WEB_1346_COMPATIBILITY,
    )

    dependsOn(telegramSpoofDependency())

    execute {
        // Select only fingerprints belonging to Telegram Android/Web targets.
        val premiumUserMethod = requireNotNull(
            telegram1346PremiumUserAndroidFingerprint.methodOrNull
                ?: telegram1346PremiumUserWebFingerprint.methodOrNull
                ?: Telegram1344PremiumUserAndroidFingerprint.methodOrNull
                ?: Telegram1344PremiumUserWebFingerprint.methodOrNull
                ?: Telegram1343PremiumUserAndroidFingerprint.methodOrNull
                ?: Telegram1343PremiumUserWebFingerprint.methodOrNull
                ?: Telegram1342PremiumUserAndroidFingerprint.methodOrNull
                ?: Telegram1342PremiumUserWebFingerprint.methodOrNull
                ?: Telegram1341PremiumUserAndroidFingerprint.methodOrNull
                ?: Telegram1341PremiumUserWebFingerprint.methodOrNull
                ?: Telegram1340PremiumUserNormalFingerprint.methodOrNull
                ?: Telegram1340PremiumUserWebFingerprint.methodOrNull
                ?: Telegram1331PremiumUserNormalFingerprint.methodOrNull
                ?: Telegram1331PremiumUserWebFingerprint.methodOrNull
                ?: TelegramR8MessagesControllerIsPremiumUserNormalFingerprint.methodOrNull
                ?: TelegramR8MessagesControllerIsPremiumUserWebFingerprint.methodOrNull
                ?: MessagesControllerIsPremiumUserFingerprint.methodOrNull,
        ) { "Missing target-specific MessagesController Premium gate" }

        premiumUserMethod.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        // The old named UserConfig fingerprint remains a legacy-only fallback.
        val userConfigPremium = requireNotNull(
            telegram1346UserConfigPremiumAndroidFingerprint.methodOrNull
                ?: telegram1346UserConfigPremiumWebFingerprint.methodOrNull
                ?: Telegram1344UserConfigPremiumAndroidFingerprint.methodOrNull
                ?: Telegram1344UserConfigPremiumWebFingerprint.methodOrNull
                ?: Telegram1343UserConfigPremiumAndroidFingerprint.methodOrNull
                ?: Telegram1343UserConfigPremiumWebFingerprint.methodOrNull
                ?: Telegram1342UserConfigPremiumAndroidFingerprint.methodOrNull
                ?: Telegram1342UserConfigPremiumWebFingerprint.methodOrNull
                ?: Telegram1341UserConfigPremiumAndroidFingerprint.methodOrNull
                ?: Telegram1341UserConfigPremiumWebFingerprint.methodOrNull
                ?: Telegram1340UserConfigPremiumNormalFingerprint.methodOrNull
                ?: Telegram1340UserConfigPremiumWebFingerprint.methodOrNull
                ?: Telegram1331UserConfigPremiumNormalFingerprint.methodOrNull
                ?: Telegram1331UserConfigPremiumWebFingerprint.methodOrNull
                ?: TelegramR8UserConfigIsPremiumFingerprint.methodOrNull
                ?: UserConfigIsPremiumFingerprint.methodOrNull,
        ) { "Missing target-specific UserConfig Premium gate" }
        userConfigPremium.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        // Translation toggles are present in the Telegram and Telegram Web targets.
        val translationsManual =
            Telegram1346TranslationsManualAndroidFingerprint.methodOrNull
                ?: Telegram1346TranslationsManualWebFingerprint.methodOrNull
                ?: TelegramR8TranslationsManualNormalFingerprint.methodOrNull
                ?: TelegramR8TranslationsManualWebFingerprint.methodOrNull
                ?: MessagesControllerIsTranslationsManualEnabledFingerprint.methodOrNull
        translationsManual?.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        val translationsAuto =
            Telegram1346TranslationsAutoAndroidFingerprint.methodOrNull
                ?: Telegram1346TranslationsAutoWebFingerprint.methodOrNull
                ?: TelegramR8TranslationsAutoNormalFingerprint.methodOrNull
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
            Telegram1346DevicePerformanceClassAndroidFingerprint.methodOrNull
                ?: Telegram1346DevicePerformanceClassWebFingerprint.methodOrNull
                ?: TelegramR8DevicePerformanceClassNormalFingerprint.methodOrNull
                ?: TelegramR8DevicePerformanceClassWebFingerprint.methodOrNull
                ?: SharedConfigGetDevicePerformanceClassFingerprint.methodOrNull
        devicePerformanceClass?.addInstructions(0, """
            const/4 v0, 0x2
            return v0
        """)
    }
}
