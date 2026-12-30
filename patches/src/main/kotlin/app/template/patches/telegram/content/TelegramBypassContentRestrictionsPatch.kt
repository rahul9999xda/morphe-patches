package app.template.patches.telegram.content

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1350ChatNoForwardsAndroidFingerprint
import app.template.patches.telegram.Telegram1350ChatNoForwardsWebFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction

private val messageNoForwardsReadFingerprint = Fingerprint(
    filters = listOf(
        fieldAccess(
            definingClass = "Lorg/telegram/tgnet/TLRPC\\$Message;",
            name = "noforwards", type = "Z", opcode = Opcode.IGET_BOOLEAN,
        ),
    ),
    custom = { method, _ ->
        !method.definingClass.startsWith("Lorg/telegram/tgnet/") &&
            method.name != "serializeToStream" &&
            method.definingClass != "Lapp/template/extension/telegram/MorpheProtectedForward;"
    },
)

private val chatNoForwardsReadAndroidFingerprint = Fingerprint(
    filters = listOf(fieldAccess(
        definingClass = "Lnib;", name = "noforwards", type = "Z", opcode = Opcode.IGET_BOOLEAN,
    )),
    custom = { method, _ ->
        !method.definingClass.startsWith("Lorg/telegram/tgnet/") &&
            method.name != "serializeToStream" &&
            !(method.definingClass == "Lra7;" && method.name == "q2") &&
            method.definingClass != "Lapp/template/extension/telegram/MorpheProtectedForward;"
    },
)
private val chatNoForwardsReadWebFingerprint = Fingerprint(
    filters = listOf(fieldAccess(
        definingClass = "Lkjb;", name = "noforwards", type = "Z", opcode = Opcode.IGET_BOOLEAN,
    )),
    custom = { method, _ ->
        !method.definingClass.startsWith("Lorg/telegram/tgnet/") &&
            method.name != "serializeToStream" &&
            !(method.definingClass == "Lra7;" && method.name == "q2") &&
            method.definingClass != "Lapp/template/extension/telegram/MorpheProtectedForward;"
    },
)

@Suppress("unused")
val telegramBypassContentRestrictionsPatch = patch(
    name = "Bypass content restrictions",
    description = "Allows saving and forwarding otherwise-forwardable content from restricted chats and channels.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val helpers = listOf(
            Telegram1350ChatNoForwardsAndroidFingerprint.methodOrNull,
            Telegram1350ChatNoForwardsWebFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(helpers.size == 1) {
            "Expected exactly one Telegram 13.5.0 Chat no-forwards predicate, found ${helpers.size}"
        }
        helpers.single().addInstructions(0, """
            invoke-static {}, Lapp/template/extension/telegram/MorpheProtectedForward;->isStockQuery()Z
            move-result v0
            if-nez v0, :morphe_stock_noforwards
            const/4 v0, 0x0
            return v0
            :morphe_stock_noforwards
        """.trimIndent())

        // Preserve MessageObject.canForwardMessage() and its secret/view-once/service
        // checks. Only the explicit message/chat noforwards bits are bypassed.
        listOf(
            messageNoForwardsReadFingerprint,
            chatNoForwardsReadAndroidFingerprint,
            chatNoForwardsReadWebFingerprint,
        ).forEach { fingerprint ->
            fingerprint.matchAllOrNull().orEmpty().forEach { match ->
                match.method.apply {
                    match.instructionMatches.map { it.index }.reversed().forEach { index ->
                        val register = getInstruction<TwoRegisterInstruction>(index).registerA
                        replaceInstruction(index, "const/4 v$register, 0x0")
                    }
                }
            }
        }
    }
}
