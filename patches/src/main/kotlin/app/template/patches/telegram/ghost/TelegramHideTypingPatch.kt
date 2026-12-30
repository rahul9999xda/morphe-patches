package app.template.patches.telegram.ghost

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1350SendTypingFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val telegramHideTypingPatch = patch(
    name = "Hide typing indicator",
    description = "Blocks Telegram's controller-level sendTyping network dispatch.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val method = requireNotNull(Telegram1350SendTypingFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 MessagesController.sendTyping dispatcher"
        }
        val implementation = requireNotNull(method.implementation) {
            "Telegram 13.5.0 sendTyping dispatcher has no implementation"
        }
        val sendCalls = implementation.instructions.count { instruction ->
            val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            instruction.opcode == Opcode.INVOKE_VIRTUAL &&
                reference?.definingClass == "Lorg/telegram/tgnet/ConnectionsManager;" &&
                reference.name == "sendRequest" &&
                reference.returnType == "I" &&
                reference.parameterTypes.map { it.toString() } == listOf(
                    "Lorg/telegram/tgnet/TLMethod;",
                    "Lorg/telegram/tgnet/RequestDelegate;",
                    "I",
                )
        }
        require(sendCalls == 2) {
            "Expected exactly two typing sendRequest paths, found $sendCalls"
        }
        method.addInstructions(0, """
            const/4 v0, 0x0
            return v0
        """.trimIndent())
    }
}
