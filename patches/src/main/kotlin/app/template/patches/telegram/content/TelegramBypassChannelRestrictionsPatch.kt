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
import app.template.patches.telegram.TelegramMessagesControllerGetInstanceFingerprint
import app.template.patches.telegram.TelegramAndroidMessagesControllerGetChatFingerprint
import app.template.patches.telegram.TelegramAndroidMessagesControllerGetChatDirectFingerprint
import app.template.patches.telegram.TelegramAndroidMessagesControllerGetUserFullFingerprint
import app.template.patches.telegram.TelegramWebMessagesControllerGetChatFingerprint
import app.template.patches.telegram.TelegramWebMessagesControllerGetChatDirectFingerprint
import app.template.patches.telegram.TelegramWebMessagesControllerGetUserFullFingerprint
import app.template.patches.telegram.TelegramAndroidMessagesControllerProcessUpdatesFingerprint
import app.template.patches.telegram.TelegramWebMessagesControllerProcessUpdatesFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderGetInstanceFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderGetInstanceFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderGetMessagePathFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderGetMessagePathFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderGetAttachPathFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderGetAttachPathFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderGetAttachFileNameFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderGetAttachFileNameFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderIsLoadingFileFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderIsLoadingFileFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderCancelFileFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderCancelFileFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderLoadDocumentFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderLoadDocumentFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderLoadPhotoFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderLoadPhotoFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoadOperationErrorFingerprint
import app.template.patches.telegram.TelegramWebFileLoadOperationErrorFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoadOperationFileReferenceExpiredFingerprint
import app.template.patches.telegram.TelegramWebFileLoadOperationFileReferenceExpiredFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoadOperationReferenceRefreshCompletedFingerprint
import app.template.patches.telegram.TelegramWebFileLoadOperationReferenceRefreshCompletedFingerprint
import app.template.patches.telegram.TelegramAndroidFileLoaderSelectPhotoSizeFingerprint
import app.template.patches.telegram.TelegramWebFileLoaderSelectPhotoSizeFingerprint
import app.template.patches.telegram.TelegramAndroidImageLocationPhotoFingerprint
import app.template.patches.telegram.TelegramWebImageLocationPhotoFingerprint
import app.template.patches.telegram.TelegramAndroidSendMessageParamsTextFactoryFingerprint
import app.template.patches.telegram.TelegramWebSendMessageParamsTextFactoryFingerprint
import app.template.patches.telegram.TelegramAndroidSendHelperCopySendFingerprint
import app.template.patches.telegram.TelegramWebSendHelperCopySendFingerprint
import app.template.patches.telegram.TelegramAndroidSendHelperTextCopyFingerprint
import app.template.patches.telegram.TelegramWebSendHelperTextCopyFingerprint
import app.template.patches.telegram.TelegramAndroidSendHelperPhotoFingerprint
import app.template.patches.telegram.TelegramWebSendHelperPhotoFingerprint
import app.template.patches.telegram.TelegramAndroidSendHelperDocumentFingerprint
import app.template.patches.telegram.TelegramWebSendHelperDocumentFingerprint
import app.template.patches.telegram.TelegramAndroidSendHelperStoryFingerprint
import app.template.patches.telegram.TelegramWebSendHelperStoryFingerprint
import app.template.patches.telegram.TelegramAndroidAccountInstanceFactoryFingerprint
import app.template.patches.telegram.TelegramWebAccountInstanceFactoryFingerprint
import app.template.patches.telegram.TelegramAndroidSendHelperInstanceFingerprint
import app.template.patches.telegram.TelegramWebSendHelperInstanceFingerprint
import app.template.patches.telegram.TelegramForwardOptionsDefaultFingerprint
import app.template.patches.telegram.TelegramAndroidChatNoForwardsFingerprint
import app.template.patches.telegram.TelegramWebChatNoForwardsFingerprint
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

        // Validate every obfuscated API used by MorpheProtectedForward before installing its
        // reflection bridge. The same fingerprint is reused for Android/Web when the descriptor
        // is genuinely identical; variant-specific owners and argument types remain separate.
        val protectedForwardRuntimeMethods = if (isAndroid) listOfNotNull(
            TelegramMessagesControllerGetInstanceFingerprint.methodOrNull,
            TelegramAndroidMessagesControllerGetChatFingerprint.methodOrNull,
            TelegramAndroidMessagesControllerGetChatDirectFingerprint.methodOrNull,
            TelegramAndroidMessagesControllerGetUserFullFingerprint.methodOrNull,
            TelegramAndroidMessagesControllerProcessUpdatesFingerprint.methodOrNull,
            TelegramAndroidAccountInstanceFactoryFingerprint.methodOrNull,
            TelegramAndroidSendHelperInstanceFingerprint.methodOrNull,
            TelegramAndroidSendHelperCopySendFingerprint.methodOrNull,
            TelegramAndroidSendHelperTextCopyFingerprint.methodOrNull,
            TelegramForwardOptionsDefaultFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetInstanceFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetMessagePathFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetAttachPathFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetAttachFileNameFingerprint.methodOrNull,
            TelegramAndroidFileLoaderIsLoadingFileFingerprint.methodOrNull,
            TelegramAndroidFileLoaderCancelFileFingerprint.methodOrNull,
            TelegramAndroidFileLoaderLoadDocumentFingerprint.methodOrNull,
            TelegramAndroidFileLoaderLoadPhotoFingerprint.methodOrNull,
            TelegramAndroidFileLoadOperationErrorFingerprint.methodOrNull,
            TelegramAndroidFileLoadOperationFileReferenceExpiredFingerprint.methodOrNull,
            TelegramAndroidFileLoaderSelectPhotoSizeFingerprint.methodOrNull,
            TelegramAndroidImageLocationPhotoFingerprint.methodOrNull,
            TelegramAndroidSendMessageParamsTextFactoryFingerprint.methodOrNull,
            TelegramAndroidSendHelperPhotoFingerprint.methodOrNull,
            TelegramAndroidSendHelperDocumentFingerprint.methodOrNull,
            TelegramAndroidSendHelperStoryFingerprint.methodOrNull,
            TelegramAndroidChatNoForwardsFingerprint.methodOrNull,
        ) else listOfNotNull(
            TelegramMessagesControllerGetInstanceFingerprint.methodOrNull,
            TelegramWebMessagesControllerGetChatFingerprint.methodOrNull,
            TelegramWebMessagesControllerGetChatDirectFingerprint.methodOrNull,
            TelegramWebMessagesControllerGetUserFullFingerprint.methodOrNull,
            TelegramWebMessagesControllerProcessUpdatesFingerprint.methodOrNull,
            TelegramWebAccountInstanceFactoryFingerprint.methodOrNull,
            TelegramWebSendHelperInstanceFingerprint.methodOrNull,
            TelegramWebSendHelperCopySendFingerprint.methodOrNull,
            TelegramWebSendHelperTextCopyFingerprint.methodOrNull,
            TelegramWebFileLoaderGetInstanceFingerprint.methodOrNull,
            TelegramWebFileLoaderGetMessagePathFingerprint.methodOrNull,
            TelegramWebFileLoaderGetAttachPathFingerprint.methodOrNull,
            TelegramWebFileLoaderGetAttachFileNameFingerprint.methodOrNull,
            TelegramWebFileLoaderIsLoadingFileFingerprint.methodOrNull,
            TelegramWebFileLoaderCancelFileFingerprint.methodOrNull,
            TelegramWebFileLoaderLoadDocumentFingerprint.methodOrNull,
            TelegramWebFileLoaderLoadPhotoFingerprint.methodOrNull,
            TelegramWebFileLoadOperationErrorFingerprint.methodOrNull,
            TelegramWebFileLoadOperationFileReferenceExpiredFingerprint.methodOrNull,
            TelegramWebFileLoaderSelectPhotoSizeFingerprint.methodOrNull,
            TelegramWebImageLocationPhotoFingerprint.methodOrNull,
            TelegramWebSendMessageParamsTextFactoryFingerprint.methodOrNull,
            TelegramWebSendHelperPhotoFingerprint.methodOrNull,
            TelegramWebSendHelperDocumentFingerprint.methodOrNull,
            TelegramWebSendHelperStoryFingerprint.methodOrNull,
            TelegramWebChatNoForwardsFingerprint.methodOrNull,
        )
        require(protectedForwardRuntimeMethods.size == if (isAndroid) 27 else 26) {
            "Telegram 13.5.0 protected-forward runtime mapping is incomplete: found ${protectedForwardRuntimeMethods.size}; expected ${if (isAndroid) 27 else 26} API fingerprints"
        }

        val staticProtectedForwardMethods = if (isAndroid) listOfNotNull(
            TelegramMessagesControllerGetInstanceFingerprint.methodOrNull,
            TelegramAndroidAccountInstanceFactoryFingerprint.methodOrNull,
            TelegramAndroidSendHelperInstanceFingerprint.methodOrNull,
            TelegramAndroidSendHelperTextCopyFingerprint.methodOrNull,
            TelegramForwardOptionsDefaultFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetInstanceFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetMessagePathFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetAttachPathFingerprint.methodOrNull,
            TelegramAndroidFileLoaderGetAttachFileNameFingerprint.methodOrNull,
            TelegramAndroidFileLoaderSelectPhotoSizeFingerprint.methodOrNull,
            TelegramAndroidImageLocationPhotoFingerprint.methodOrNull,
            TelegramAndroidSendMessageParamsTextFactoryFingerprint.methodOrNull,
            TelegramAndroidSendHelperPhotoFingerprint.methodOrNull,
            TelegramAndroidSendHelperDocumentFingerprint.methodOrNull,
            TelegramAndroidSendHelperStoryFingerprint.methodOrNull,
        ) else listOfNotNull(
            TelegramMessagesControllerGetInstanceFingerprint.methodOrNull,
            TelegramWebAccountInstanceFactoryFingerprint.methodOrNull,
            TelegramWebSendHelperInstanceFingerprint.methodOrNull,
            TelegramWebSendHelperTextCopyFingerprint.methodOrNull,
            TelegramForwardOptionsDefaultFingerprint.methodOrNull,
            TelegramWebFileLoaderGetInstanceFingerprint.methodOrNull,
            TelegramWebFileLoaderGetMessagePathFingerprint.methodOrNull,
            TelegramWebFileLoaderGetAttachPathFingerprint.methodOrNull,
            TelegramWebFileLoaderGetAttachFileNameFingerprint.methodOrNull,
            TelegramWebFileLoaderSelectPhotoSizeFingerprint.methodOrNull,
            TelegramWebImageLocationPhotoFingerprint.methodOrNull,
            TelegramWebSendMessageParamsTextFactoryFingerprint.methodOrNull,
            TelegramWebSendHelperPhotoFingerprint.methodOrNull,
            TelegramWebSendHelperDocumentFingerprint.methodOrNull,
            TelegramWebSendHelperStoryFingerprint.methodOrNull,
        )
        require(staticProtectedForwardMethods.size == 15) {
            "Telegram 13.5.0 protected-forward static API mapping is incomplete"
        }
        staticProtectedForwardMethods.forEach { method ->
            require(method.accessFlags and 0x8 != 0) {
                "Telegram 13.5.0 protected-forward API ${method.definingClass}->${method.name} must be static"
            }
        }

        val instanceProtectedForwardMethods = if (isAndroid) listOfNotNull(
            TelegramAndroidMessagesControllerGetChatFingerprint.methodOrNull,
            TelegramAndroidMessagesControllerGetChatDirectFingerprint.methodOrNull,
            TelegramAndroidMessagesControllerGetUserFullFingerprint.methodOrNull,
            TelegramAndroidMessagesControllerProcessUpdatesFingerprint.methodOrNull,
            TelegramAndroidSendHelperCopySendFingerprint.methodOrNull,
            TelegramAndroidFileLoaderIsLoadingFileFingerprint.methodOrNull,
            TelegramAndroidFileLoaderCancelFileFingerprint.methodOrNull,
            TelegramAndroidFileLoaderLoadDocumentFingerprint.methodOrNull,
            TelegramAndroidFileLoaderLoadPhotoFingerprint.methodOrNull,
            TelegramAndroidFileLoadOperationErrorFingerprint.methodOrNull,
            TelegramAndroidFileLoadOperationFileReferenceExpiredFingerprint.methodOrNull,
            TelegramAndroidChatNoForwardsFingerprint.methodOrNull,
        ) else listOfNotNull(
            TelegramWebMessagesControllerGetChatFingerprint.methodOrNull,
            TelegramWebMessagesControllerGetChatDirectFingerprint.methodOrNull,
            TelegramWebMessagesControllerGetUserFullFingerprint.methodOrNull,
            TelegramWebMessagesControllerProcessUpdatesFingerprint.methodOrNull,
            TelegramWebSendHelperCopySendFingerprint.methodOrNull,
            TelegramWebFileLoaderIsLoadingFileFingerprint.methodOrNull,
            TelegramWebFileLoaderCancelFileFingerprint.methodOrNull,
            TelegramWebFileLoaderLoadDocumentFingerprint.methodOrNull,
            TelegramWebFileLoaderLoadPhotoFingerprint.methodOrNull,
            TelegramWebFileLoadOperationErrorFingerprint.methodOrNull,
            TelegramWebFileLoadOperationFileReferenceExpiredFingerprint.methodOrNull,
            TelegramWebChatNoForwardsFingerprint.methodOrNull,
        )
        require(instanceProtectedForwardMethods.size == 12) {
            "Telegram 13.5.0 protected-forward instance API mapping is incomplete"
        }
        instanceProtectedForwardMethods.forEach { method ->
            require(method.accessFlags and 0x8 == 0) {
                "Telegram 13.5.0 protected-forward API ${method.definingClass}->${method.name} must be an instance method"
            }
        }

        val fileLoadFailure = requireNotNull(
            if (isAndroid) TelegramAndroidFileLoadOperationErrorFingerprint.methodOrNull
            else TelegramWebFileLoadOperationErrorFingerprint.methodOrNull,
        ) { "Telegram 13.5.0 FileLoadOperation TL_error callback was not found" }
        require(fileLoadFailure.accessFlags and 0x8 == 0) {
            "Telegram 13.5.0 FileLoadOperation error callback must be an instance method"
        }
        fileLoadFailure.addInstructions(0, """
            move-object/from16 v0, p0
            move-object/from16 v1, p2
            invoke-static {v0, v1}, Lapp/template/extension/telegram/MorpheProtectedForward;->recordFileLoaderFailure(Ljava/lang/Object;Ljava/lang/Object;)V
        """)

        val cancelFileLoad = requireNotNull(
            if (isAndroid) TelegramAndroidFileLoaderCancelFileFingerprint.methodOrNull
            else TelegramWebFileLoaderCancelFileFingerprint.methodOrNull,
        ) { "Telegram 13.5.0 FileLoader filename-cancellation method was not found" }
        require(cancelFileLoad.accessFlags and 0x8 == 0) {
            "Telegram 13.5.0 FileLoader filename-cancellation method must be an instance method"
        }
        cancelFileLoad.addInstructions(0, """
            move-object/from16 v0, p0
            move-object/from16 v1, p1
            invoke-static {v0, v1}, Lapp/template/extension/telegram/MorpheProtectedForward;->shouldPreserveProtectedDownload(Ljava/lang/Object;Ljava/lang/String;)Z
            move-result v0
            if-eqz v0, :morphe_allow_file_cancel
            return-void
            :morphe_allow_file_cancel
        """)

        val fileReferenceExpired = requireNotNull(
            if (isAndroid) TelegramAndroidFileLoadOperationFileReferenceExpiredFingerprint.methodOrNull
            else TelegramWebFileLoadOperationFileReferenceExpiredFingerprint.methodOrNull,
        ) { "Telegram 13.5.0 FileLoadOperation file-reference-expired callback was not found" }
        require(fileReferenceExpired.accessFlags and 0x8 == 0) {
            "Telegram 13.5.0 FileLoadOperation file-reference-expired callback must be an instance method"
        }
        fileReferenceExpired.addInstructions(0, """
            move-object/from16 v0, p0
            invoke-static {v0}, Lapp/template/extension/telegram/MorpheProtectedForward;->recordFileReferenceExpired(Ljava/lang/Object;)V
        """)

        val fileReferenceRefreshCompleted = requireNotNull(
            if (isAndroid) TelegramAndroidFileLoadOperationReferenceRefreshCompletedFingerprint.methodOrNull
            else TelegramWebFileLoadOperationReferenceRefreshCompletedFingerprint.methodOrNull,
        ) { "Telegram 13.5.0 FileLoadOperation native reference-resume callback was not found" }
        require(fileReferenceRefreshCompleted.accessFlags and 0x8 == 0) {
            "Telegram 13.5.0 FileLoadOperation reference-resume callback must be an instance method"
        }
        fileReferenceRefreshCompleted.addInstructions(0, """
            move-object/from16 v0, p0
            invoke-static {v0}, Lapp/template/extension/telegram/MorpheProtectedForward;->recordFileReferenceRefreshCompleted(Ljava/lang/Object;)V
        """)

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
