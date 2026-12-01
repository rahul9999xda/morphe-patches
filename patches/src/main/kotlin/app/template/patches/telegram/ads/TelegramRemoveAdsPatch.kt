package app.template.patches.telegram.ads

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_PLUS_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.PlusApplicationLoaderLoadAdsFingerprint
import app.template.patches.telegram.PlusApplicationLoaderLoadAdsLegacyFingerprint
import app.template.patches.telegram.Telegram1340GetSponsoredMessagesNormalFingerprint
import app.template.patches.telegram.Telegram1340GetSponsoredMessagesWebFingerprint
import app.template.patches.telegram.Telegram1331IsSponsoredDisabledNormalFingerprint
import app.template.patches.telegram.Telegram1331IsSponsoredDisabledWebFingerprint
import app.template.patches.telegram.TelegramR8MessagesControllerIsSponsoredDisabledNormalFingerprint
import app.template.patches.telegram.TelegramR8MessagesControllerIsSponsoredDisabledWebFingerprint
import app.template.patches.telegram.TelegramPlusR8GetSponsoredMessagesFingerprint
import app.template.patches.telegram.TelegramPlusR8IsSponsoredDisabledFingerprint
import app.template.patches.telegram.TelegramPlus13221R8IsSponsoredDisabledFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency

private val messageObjectIsSponsoredFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "isSponsored",
    returnType = "Z",
)

private val messagesControllerIsSponsoredDisabledFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessagesController;",
    name = "isSponsoredDisabled",
    returnType = "Z",
)

private val messagesControllerGetSponsoredMessagesFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessagesController;",
    name = "getSponsoredMessages",
    returnType = "Lorg/telegram/messenger/MessagesController\$SponsoredMessagesInfo;",
    parameters = listOf("J"),
)

private val videoAdsLoadFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/video/VideoAds;",
    name = "load",
    returnType = "V",
)

@Suppress("unused")
val telegramRemoveAdsPatch = bytecodePatch(
    name = "Remove ads",
    description = "Removes sponsored messages and video ads. On Telegram Plus also blocks current and legacy Plus ad-loader entry points.",
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY,
        TELEGRAM_PLUS_COMPATIBILITY,
        TELEGRAM_WEB_COMPATIBILITY,
    )
    dependsOn(telegramSpoofDependency())

    execute {
        // Do not patch MessageObject.s4() on current 13.2.2 R8 builds.
        // DEX inspection shows the Web implementation is a Star Gift predicate,
        // not a sponsored-message classifier. Returning false here corrupts
        // unrelated message semantics and does not reliably hide sponsored cards.
        // Keep only independently identified controller/ad-loader hooks below.

        val currentControllerMethod =
            Telegram1331IsSponsoredDisabledNormalFingerprint.methodOrNull
                ?: Telegram1331IsSponsoredDisabledWebFingerprint.methodOrNull
                ?: TelegramR8MessagesControllerIsSponsoredDisabledNormalFingerprint.methodOrNull
                ?: TelegramR8MessagesControllerIsSponsoredDisabledWebFingerprint.methodOrNull
                ?: TelegramPlus13221R8IsSponsoredDisabledFingerprint.methodOrNull
                ?: TelegramPlusR8IsSponsoredDisabledFingerprint.methodOrNull
        val getSponsoredMessagesMethod =
            Telegram1340GetSponsoredMessagesNormalFingerprint.methodOrNull
                ?: Telegram1340GetSponsoredMessagesWebFingerprint.methodOrNull
                ?: messagesControllerGetSponsoredMessagesFingerprint.methodOrNull
        require(currentControllerMethod != null || getSponsoredMessagesMethod != null) {
            "Missing sponsored-message controller hooks; refusing a partial Remove Ads patch"
        }
        currentControllerMethod?.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        // Telegram 13.4.0 renamed the sponsored-message cache getter separately:
        // Android e47.N1(J)Lb47; and Web i47.N1(J)Lf47;. Returning null here
        // prevents stale cached cards from being exposed to the UI.
        getSponsoredMessagesMethod?.addInstructions(0, """
            const/4 v0, 0x0
            return-object v0
        """)

        requireNotNull(videoAdsLoadFingerprint.methodOrNull) {
            "Missing VideoAds.load()V; refusing to leave video-ad loading active"
        }.addInstructions(0, "return-void")

        // Plus Messenger's current R8 controller also owns the sponsored-message request cache.
        // Keep the historical no-argument signature as a separate fallback for older Plus builds.
        listOf(
            PlusApplicationLoaderLoadAdsFingerprint.methodOrNull,
            PlusApplicationLoaderLoadAdsLegacyFingerprint.methodOrNull,
        ).filterNotNull().distinct().forEach { method ->
            method.addInstructions(0, "return-void")
        }
    }
}