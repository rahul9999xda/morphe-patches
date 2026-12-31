package app.template.patches.telegram.content

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramAndroidScreenshotFingerprint
import app.template.patches.telegram.TelegramWebScreenshotFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Format
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private fun telegram1350ScreenshotDispatchIndex(method: Method): Int? {
    val instructions = method.implementation?.instructions?.toList() ?: return null
    val calls = instructions.indices.filter { index ->
        val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
        val messageObject = if (method.definingClass == "Li5a;") "Lg27;" else "Lh27;"
        val sendHelper = if (method.definingClass == "Li5a;") "Lv4a;" else "Ls5a;"
        reference?.definingClass == method.definingClass &&
            reference.name == "M" && reference.returnType == "V" &&
            reference.parameterTypes.map { it.toString() } == listOf(
                "Lorg/telegram/tgnet/TLMethod;", messageObject, "Ljava/lang/String;",
                sendHelper, "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
            ) &&  instructions[index].opcode.format in setOf(Format.Format35c, Format.Format3rc)
    }
    return calls.singleOrNull()
}

@Suppress("unused")
val telegramAntiScreenshotNotificationPatch = patch(
    name = "Anti-screenshot notification",
    description = "Blocks messages.sendScreenshotNotification while preserving all other message and secret-chat processing.",
    default = true,
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val methods = listOf(
            TelegramAndroidScreenshotFingerprint.methodOrNull,
            TelegramWebScreenshotFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(methods.size == 1) {
            "Expected exactly one Telegram 13.5.0 screenshot notification sender, found ${methods.size}"
        }
        val method = methods.single()
        val index = requireNotNull(telegram1350ScreenshotDispatchIndex(method)) {
            "Telegram 13.5.0 screenshot notification helper call could not be isolated"
        }
        val instructions = requireNotNull(method.implementation) {
            "Telegram 13.5.0 screenshot action processor has no implementation"
        }.instructions.toList()
        require(instructions[index].opcode.format in setOf(Format.Format35c, Format.Format3rc)) {
            "Telegram 13.5.0 screenshot notification invoke is not a three-code-unit instruction"
        }
        method.addInstructions(index, "nop\nnop")
        method.replaceInstruction(index + 2, "nop")
        val verified = requireNotNull(method.implementation).instructions.toList()
        require(verified.drop(index).take(3).let { block ->
            block.size == 3 && block.all { it.opcode == Opcode.NOP } &&
                block.sumOf { it.opcode.format.size } == instructions[index].opcode.format.size
        }) {
            "Telegram 13.5.0 screenshot notification suppression changed DEX instruction width"
        }
    }
}
