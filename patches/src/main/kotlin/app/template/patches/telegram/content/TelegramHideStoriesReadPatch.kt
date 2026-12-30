package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_1350_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_1350_COMPATIBILITY
import app.template.patches.telegram.Telegram1346StoriesReadReceiptAndroidFingerprint
import app.template.patches.telegram.Telegram1346StoriesReadReceiptWebFingerprint
import app.template.patches.telegram.Telegram1350StoriesReadReceiptAndroidFingerprint
import app.template.patches.telegram.Telegram1350StoriesReadReceiptWebFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val telegramHideStoriesReadPatch = patch(
    name = "Hide Stories read status",
    description = "Suppresses outgoing Stories read receipts while preserving local max_read_id and notification updates.",
    default = true,
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY,
        TELEGRAM_WEB_COMPATIBILITY,
        TELEGRAM_1350_COMPATIBILITY,
        TELEGRAM_WEB_1350_COMPATIBILITY,
    )

    execute {
        // Telegram 13.4.6 / 13.5.0: suppress only the network request. X() also updates local
        // max_read_id and story notification state; an early return would break those
        // local updates. Both supplied APKs contain exactly one readStories sendRequest.
        val telegramStoriesMethods = listOf(
            Telegram1346StoriesReadReceiptAndroidFingerprint,
            Telegram1346StoriesReadReceiptWebFingerprint,
            Telegram1350StoriesReadReceiptAndroidFingerprint,
            Telegram1350StoriesReadReceiptWebFingerprint,
        ).mapNotNull { it.methodOrNull }.distinct()
        require(telegramStoriesMethods.size == 1) {
            "Expected exactly one Telegram Stories receipt sender, found ${telegramStoriesMethods.size}"
        }
        run {
            require(telegramStoriesMethods.size == 1) {
                "Expected exactly one Telegram Stories receipt sender, found ${telegramStoriesMethods.size}"
            }
            val method = telegramStoriesMethods.single()
            val instructions = requireNotNull(method.implementation) {
                "Telegram Stories receipt sender has no implementation"
            }.instructions.toList()
            val sendIndexes = instructions.mapIndexedNotNull { index, instruction ->
                val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                if (instruction.opcode == Opcode.INVOKE_VIRTUAL &&
                    reference?.definingClass == "Lorg/telegram/tgnet/ConnectionsManager;" &&
                    reference.name == "sendRequest" &&
                    reference.returnType == "I" &&
                    reference.parameterTypes.map { it.toString() } == listOf(
                        if (method.definingClass == "Lb2b;" || method.definingClass == "Lu2b;") "Lorg/telegram/tgnet/TLMethod;" else "Lorg/telegram/tgnet/TLObject;",
                        "Lorg/telegram/tgnet/RequestDelegate;",
                    )
                ) index else null
            }
            require(sendIndexes.size == 1) {
                "Telegram Stories sender must contain exactly one matching sendRequest, found ${sendIndexes.size}"
            }
            val index = sendIndexes.single()
            require(instructions[index].opcode.format.size == 6) {
                "Telegram Stories sendRequest is not the expected three-code-unit invoke"
            }
            // Three NOP code units preserve all subsequent branch/try offsets.
            method.addInstructions(index, "nop\nnop")
            method.replaceInstruction(index + 2, "nop")
            val verified = requireNotNull(method.implementation).instructions.toList()
            require(verified.drop(index).take(3).let { block ->
                block.size == 3 && block.all { it.opcode == Opcode.NOP } &&
                    block.sumOf { it.opcode.format.size } == 6
            }) {
                "Telegram Stories request suppression did not preserve invoke width"
            }
        }
    }
}
