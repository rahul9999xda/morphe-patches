package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1346GetRestrictionReasonAndroidFingerprint
import app.template.patches.telegram.Telegram1346GetRestrictionReasonWebFingerprint
import app.template.patches.telegram.Telegram1346IsSensitiveAndroidFingerprint
import app.template.patches.telegram.Telegram1346IsSensitiveWebFingerprint
import app.template.patches.telegram.Telegram1346ShowSensitiveContentAndroidFingerprint
import app.template.patches.telegram.Telegram1346ShowSensitiveContentWebFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectSensitiveAndroidFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectSensitiveWebFingerprint
import app.template.patches.telegram.Telegram1346ShowCantOpenAlertAndroidFingerprint
import app.template.patches.telegram.Telegram1346ShowCantOpenAlertWebFingerprint
import app.template.patches.telegram.Telegram1346SendHelperAndroidForwardFingerprint
import app.template.patches.telegram.Telegram1346SendHelperAndroidCopyFingerprint
import app.template.patches.telegram.Telegram1346SendHelperWebCopyFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import app.template.patches.telegram.Telegram1346SendHelperWebForwardFingerprint
import app.template.patches.telegram.Telegram1346ApplicationOnCreateFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency

@Suppress("unused")
val telegramBypassChannelRestrictionsPatch = patch(
    name = "Bypass channel restrictions",
    description = "Bypasses restricted-channel access gates and re-sends protected forwards as new messages, preserving text entities, webpage previews, captions and media.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val android = Telegram1346GetRestrictionReasonAndroidFingerprint.methodOrNull
        val web = Telegram1346GetRestrictionReasonWebFingerprint.methodOrNull
        require((android != null) xor (web != null)) {
            "Expected exactly one Telegram 13.4.6 Android/Web restriction-reason method; Android=${android != null}, Web=${web != null}"
        }
        val isAndroid = android != null

        val startup = requireNotNull(Telegram1346ApplicationOnCreateFingerprint.methodOrNull) {
            "Telegram 13.4.6 Application.onCreate()V was not found"
        }
        require(startup.accessFlags and 0x8 == 0) {
            "Telegram Application.onCreate()V is not an instance method"
        }
        startup.addInstructions(0,
            "invoke-static/range {p0 .. p0}, Lapp/template/extension/telegram/MorpheProtectedForward;->install(Ljava/lang/Object;)V")

        requireNotNull(android ?: web).addInstructions(0, """
            const/4 v0, 0x0
            return-object v0
        """)

        requireNotNull(
            if (isAndroid) Telegram1346IsSensitiveAndroidFingerprint.methodOrNull
            else Telegram1346IsSensitiveWebFingerprint.methodOrNull,
        ) { "Missing Telegram 13.4.6 isSensitive restriction predicate" }.addInstructions(0, """
            const/4 v0, 0x0
            return v0
        """)

        requireNotNull(
            if (isAndroid) Telegram1346ShowSensitiveContentAndroidFingerprint.methodOrNull
            else Telegram1346ShowSensitiveContentWebFingerprint.methodOrNull,
        ) { "Missing Telegram 13.4.6 showSensitiveContent setting" }.addInstructions(0, """
            const/4 v0, 0x1
            return v0
        """)

        requireNotNull(
            if (isAndroid) Telegram1346MessageObjectSensitiveAndroidFingerprint.methodOrNull
            else Telegram1346MessageObjectSensitiveWebFingerprint.methodOrNull,
        ) { "Missing Telegram 13.4.6 MessageObject sensitive-content gate" }.addInstructions(0, """
            const/4 v0, 0x0
            return v0
        """)

        requireNotNull(
            if (isAndroid) Telegram1346ShowCantOpenAlertAndroidFingerprint.methodOrNull
            else Telegram1346ShowCantOpenAlertWebFingerprint.methodOrNull,
        ) { "Missing Telegram 13.4.6 showCantOpenAlert handler" }.addInstructions(0, "return-void")

        val androidForward = Telegram1346SendHelperAndroidForwardFingerprint.methodOrNull
        val webForward = Telegram1346SendHelperWebForwardFingerprint.methodOrNull
        require((androidForward != null) xor (webForward != null)) {
            "Expected exactly one Telegram 13.4.6 Android/Web SendMessagesHelper.p0 forward method; Android=${androidForward != null}, Web=${webForward != null}"
        }
        // Telegram 13.4.6's native b0(MessageObject, ...) copy composer filters
        // MessageEntity subclasses before creating SendMessageParams. Its stock
        // whitelist omits TL_messageEntityBlockquote, which is why protected text
        // loses quote styling even when the source entity list is passed intact.
        // Extend only that exact Android/Web composer whitelist; keep the native
        // composer, entity offsets, webpage handling, context and q0 send path.
        val androidCopy = Telegram1346SendHelperAndroidCopyFingerprint.methodOrNull
        val webCopy = Telegram1346SendHelperWebCopyFingerprint.methodOrNull
        require((androidCopy != null) xor (webCopy != null)) {
            "Expected exactly one Telegram 13.4.6 Android/Web native text-copy composer; Android=${androidCopy != null}, Web=${webCopy != null}"
        }
        val copyComposer = requireNotNull(androidCopy ?: webCopy)
        val instructions = copyComposer.implementation?.instructions?.toList()
            ?: error("Telegram native text-copy composer has no implementation")
        val customEmojiChecks = instructions.indices.filter { index ->
            val reference = (instructions[index] as? ReferenceInstruction)?.reference as? TypeReference
            reference?.type == "Lorg/telegram/tgnet/TLRPC\$TL_messageEntityCustomEmoji;"
        }
        require(customEmojiChecks.size == 1) {
            "Expected exactly one custom-emoji whitelist check in Telegram native text-copy composer; found ${customEmojiChecks.size}"
        }
        val customEmojiIndex = customEmojiChecks.single()
        val customEmojiInstruction = instructions[customEmojiIndex] as? TwoRegisterInstruction
            ?: error("Telegram custom-emoji whitelist check is not an instance-of instruction")
        require(instructions[customEmojiIndex].opcode == Opcode.INSTANCE_OF &&
                customEmojiInstruction.registerA == 10 && customEmojiInstruction.registerB == 3) {
            "Telegram native text-copy entity whitelist register layout changed"
        }
        require(instructions.getOrNull(customEmojiIndex + 1)?.opcode == Opcode.IF_EQZ) {
            "Telegram native text-copy custom-emoji whitelist branch changed"
        }
        // Keep the new branch entirely inside the replacement block. Referencing
        // Telegram's existing :cond_1e9 from an inserted snippet leaves an unbound
        // label in dexlib's temporary instruction builder and aborts patch assembly.
        // The following original IF_EQZ still routes unsupported entities to the
        // native rejection path; v10=1 for either Blockquote or CustomEmoji.
        copyComposer.replaceInstruction(customEmojiIndex, """
            instance-of v${customEmojiInstruction.registerA}, v${customEmojiInstruction.registerB}, Lorg/telegram/tgnet/TLRPC${'

        val forward = requireNotNull(androidForward ?: webForward)
        require(forward.accessFlags and 0x8 == 0) { "Telegram SendMessagesHelper.p0 must be an instance method" }
        require((forward.implementation?.registerCount ?: 0) >= 20) {
            "Telegram SendMessagesHelper.p0 does not have enough local registers for protected-forward interception"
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
}TL_messageEntityBlockquote;
            if-nez v${customEmojiInstruction.registerA}, :morphe_entity_is_supported
            instance-of v${customEmojiInstruction.registerA}, v${customEmojiInstruction.registerB}, Lorg/telegram/tgnet/TLRPC${'

        val forward = requireNotNull(androidForward ?: webForward)
        require(forward.accessFlags and 0x8 == 0) { "Telegram SendMessagesHelper.p0 must be an instance method" }
        require((forward.implementation?.registerCount ?: 0) >= 20) {
            "Telegram SendMessagesHelper.p0 does not have enough local registers for protected-forward interception"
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
}TL_messageEntityCustomEmoji;
            :morphe_entity_is_supported
        """)

        val forward = requireNotNull(androidForward ?: webForward)
        require(forward.accessFlags and 0x8 == 0) { "Telegram SendMessagesHelper.p0 must be an instance method" }
        require((forward.implementation?.registerCount ?: 0) >= 20) {
            "Telegram SendMessagesHelper.p0 does not have enough local registers for protected-forward interception"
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
