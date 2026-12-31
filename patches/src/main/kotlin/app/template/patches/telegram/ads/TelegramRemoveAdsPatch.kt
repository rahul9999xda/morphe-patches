package app.template.patches.telegram.ads

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramGetSponsoredMessagesFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Format
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private val videoAdsLoadFingerprint = app.morphe.patcher.Fingerprint(
    definingClass = "Lorg/telegram/messenger/video/VideoAds;",
    name = "load",
    returnType = "V",
    parameters = emptyList(),
)

@Suppress("unused")
val telegramRemoveAdsPatch = patch(
    name = "Remove ads",
    description = "Suppresses sponsored-message refresh requests and video-ad loading in Telegram 13.5.0.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val getSponsoredMessages = requireNotNull(
            TelegramGetSponsoredMessagesFingerprint.methodOrNull,
        ) { "Missing Telegram 13.5.0 MessagesController.getSponsoredMessages(J) cache loader" }
        val instructions = requireNotNull(getSponsoredMessages.implementation) {
            "Telegram 13.5.0 sponsored-message cache loader has no implementation"
        }.instructions.toList()
        val requestIndexes = instructions.indices.filter { index ->
            val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
            reference?.definingClass == "Lorg/telegram/tgnet/ConnectionsManager;" &&
                reference.name == "sendRequest" &&
                reference.parameterTypes.map { it.toString() } == listOf(
                    "Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;",
                ) && reference.returnType == "I"
        }
        require(requestIndexes.size == 1) {
            "Expected exactly one Telegram 13.5.0 sponsored-message request, found ${requestIndexes.size}"
        }
        val requestIndex = requestIndexes.single()
        require(instructions[requestIndex].opcode in setOf(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) &&
            instructions[requestIndex].opcode.format in setOf(Format.Format35c, Format.Format3rc)) {
            "Telegram 13.5.0 sponsored-message request invoke is not a 35c instruction"
        }
        require(instructions.getOrNull(requestIndex + 1)?.opcode !in setOf(
            Opcode.MOVE_RESULT, Opcode.MOVE_RESULT_WIDE, Opcode.MOVE_RESULT_OBJECT,
        )) {
            "Telegram 13.5.0 sponsored-message request result is consumed; refusing unsafe suppression"
        }
        // Keep the R1 cache wrapper return path and suppress only the network refresh.
        getSponsoredMessages.addInstructions(requestIndex, "nop\nnop")
        getSponsoredMessages.replaceInstruction(requestIndex + 2, "nop")
        val verified = requireNotNull(getSponsoredMessages.implementation).instructions.toList()
        require(verified.drop(requestIndex).take(3).let { block ->
            block.size == 3 && block.all { it.opcode == Opcode.NOP } &&
                block.sumOf { it.opcode.format.size } == instructions[requestIndex].opcode.format.size
        }) { "Telegram 13.5.0 sponsored-message suppression changed instruction width" }

        requireNotNull(videoAdsLoadFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 VideoAds.load()V entry point"
        }.addInstructions(0, "return-void")
    }
}
