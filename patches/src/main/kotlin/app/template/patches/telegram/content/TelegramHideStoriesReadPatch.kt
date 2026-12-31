package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramAndroidStoriesReadReceiptFingerprint
import app.template.patches.telegram.TelegramWebStoriesReadReceiptFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Format
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val telegramHideStoriesReadPatch = patch(
    name = "Hide Stories read status",
    description = "Suppresses outgoing Stories read receipts while preserving local max_read_id and notification updates.",
    default = true,
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)

    execute {
        val methods = listOf(
            TelegramAndroidStoriesReadReceiptFingerprint.methodOrNull,
            TelegramWebStoriesReadReceiptFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(methods.size == 1) {
            "Expected exactly one Telegram 13.5.0 Stories receipt sender, found ${methods.size}"
        }
        val method = methods.single()
        val instructions = requireNotNull(method.implementation) {
            "Telegram Stories receipt sender has no implementation"
        }.instructions.toList()
        val sendIndexes = instructions.mapIndexedNotNull { index, instruction ->
            val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            if (instruction.opcode in setOf(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) &&
                reference?.definingClass == "Lorg/telegram/tgnet/ConnectionsManager;" &&
                reference.name == "sendRequest" &&
                reference.returnType == "I" &&
                reference.parameterTypes.map { it.toString() } == listOf(
                    "Lorg/telegram/tgnet/TLMethod;",
                    "Lorg/telegram/tgnet/RequestDelegate;",
                )
            ) index else null
        }
        require(sendIndexes.size == 1) {
            "Telegram Stories sender must contain exactly one sendRequest, found ${sendIndexes.size}"
        }
        val index = sendIndexes.single()
        require(instructions[index].opcode.format == Format.Format35c) {
            "Telegram Stories sendRequest is not the expected 35c invoke width"
        }
        method.addInstructions(index, "nop\nnop")
        method.replaceInstruction(index + 2, "nop")
        val verified = requireNotNull(method.implementation).instructions.toList()
        require(verified.drop(index).take(3).let { block ->
            block.size == 3 && block.all { it.opcode == Opcode.NOP } &&
                block.sumOf { it.opcode.format.size } == instructions[index].opcode.format.size
        }) {
            "Telegram Stories request suppression did not preserve invoke width"
        }
    }
}
