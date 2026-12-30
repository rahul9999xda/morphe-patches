package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramGetRestrictionReasonFingerprint
import app.template.patches.telegram.TelegramIsSensitiveFingerprint
import app.template.patches.telegram.TelegramShowSensitiveContentFingerprint
import app.template.patches.telegram.TelegramAndroidMessageObjectSensitiveFingerprint
import app.template.patches.telegram.TelegramWebMessageObjectSensitiveFingerprint
import app.template.patches.telegram.TelegramShowCantOpenAlertFingerprint
import app.template.patches.telegram.TelegramAndroidSendHelperForwardFingerprint
import app.template.patches.telegram.TelegramWebSendHelperForwardFingerprint
import app.template.patches.telegram.TelegramApplicationOnCreateFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency

@Suppress("unused")
val telegramBypassChannelRestrictionsPatch = patch(
    name = "Bypass channel restrictions",
    description = "Bypasses restricted-channel access gates and re-sends protected forwards as new messages, preserving text entities, webpage previews, captions and media.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val androidForward = TelegramAndroidSendHelperForwardFingerprint.methodOrNull
        val webForward = TelegramWebSendHelperForwardFingerprint.methodOrNull
        require((androidForward != null) xor (webForward != null)) {
            "Expected exactly one Telegram 13.5.0 Android/Web SendMessagesHelper.p0 forward method; Android=${androidForward != null}, Web=${webForward != null}"
        }
        val isAndroid = androidForward != null
        val forward = requireNotNull(androidForward ?: webForward)

        val startup = requireNotNull(TelegramApplicationOnCreateFingerprint.methodOrNull) {
            "Telegram 13.5.0 Application.onCreate()V was not found"
        }
        require(startup.accessFlags and 0x8 == 0) {
            "Telegram Application.onCreate()V is not an instance method"
        }
        startup.addInstructions(0,
            "invoke-static/range {p0 .. p0}, Lapp/template/extension/telegram/MorpheProtectedForward;->install(Ljava/lang/Object;)V")

        requireNotNull(TelegramGetRestrictionReasonFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 restriction-reason resolver"
        }.addInstructions(0, """
            const/4 v0, 0x0
            return-object v0
        """)

        requireNotNull(TelegramIsSensitiveFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 sensitive-content predicate"
        }.addInstructions(0, """
            const/4 v0, 0x0
            return v0
        """)

        requireNotNull(TelegramShowSensitiveContentFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 show-sensitive-content setting"
        }.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        requireNotNull(
            if (isAndroid) TelegramAndroidMessageObjectSensitiveFingerprint.methodOrNull
            else TelegramWebMessageObjectSensitiveFingerprint.methodOrNull,
        ) { "Missing Telegram 13.5.0 MessageObject sensitive-content gate" }.addInstructions(0, """
            const/4 v0, 0x0
            return v0
        """)

        requireNotNull(TelegramShowCantOpenAlertFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 showCantOpenAlert handler"
        }.addInstructions(0, "return-void")

        require(forward.accessFlags and 0x8 == 0) { "Telegram 13.5.0 SendMessagesHelper.p0 must be an instance method" }
        require((forward.implementation?.registerCount ?: 0) >= 20) {
            "Telegram 13.5.0 SendMessagesHelper.p0 does not have enough local registers for protected-forward interception"
        }
        forward.addInstructions(0, """
            move-object/from16 v0, p0
            move-object/from16 v1, p1
            move-wide/from16 v2, p2
            invoke-static {v0, v1, v2, v3}, Lapp/template/extension/telegram/MorpheProtectedForward;->held(Ljava/lang/Object;Ljava/util/ArrayList;J)Ljava/util/ArrayList;
            move-result-object v0
            if-nez v0, :morphe_protected_forward_keep
            const/4 v0, 0x0
            return v0
            :morphe_protected_forward_keep
            move-object/16 p1, v0
        """)
    }
}
