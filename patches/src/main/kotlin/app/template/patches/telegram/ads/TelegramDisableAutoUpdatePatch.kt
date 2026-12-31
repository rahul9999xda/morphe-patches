package app.template.patches.telegram.ads

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramAndroidAppUpdateRequestFingerprint
import app.template.patches.telegram.TelegramWebAppUpdateRequestFingerprint
import app.template.patches.telegram.TelegramCheckPromoInfoInternalFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Format
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

private fun telegram1350AppUpdateRequestIndex(method: Method): Int? {
    val instructions = method.implementation?.instructions?.toList() ?: return null
    val calls = instructions.indices.filter { index ->
        val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
        val requestArgument = when (val registers = instructions[index]) {
            is FiveRegisterInstruction -> registers.registerD.takeIf { registers.registerCount == 3 }
            is RegisterRangeInstruction -> (registers.startRegister + 1).takeIf { registers.registerCount == 3 }
            else -> null
        }
        val requestAllocation = requestArgument?.let { register ->
            instructions.indices.lastOrNull { allocationIndex ->
                allocationIndex < index &&
                    instructions[allocationIndex].opcode == Opcode.NEW_INSTANCE &&
                    (instructions[allocationIndex] as? OneRegisterInstruction)?.registerA == register
            }
        }
        val allocatedRequestType = requestAllocation?.let { allocationIndex ->
            ((instructions[allocationIndex] as? ReferenceInstruction)?.reference as? TypeReference)?.type
        }
        instructions[index].opcode in setOf(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) &&
            reference?.definingClass == "Lorg/telegram/tgnet/ConnectionsManager;" &&
            reference.name == "sendRequest" &&
            reference.parameterTypes.map { it.toString() } ==
                listOf("Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;") &&
            reference.returnType == "I" &&
            allocatedRequestType in setOf("Lpid;", "Lpjd;") &&
            index + 1 < instructions.size &&
            instructions[index + 1].opcode == Opcode.RETURN_VOID
    }
    return calls.singleOrNull()
}

@Suppress("unused")
val telegramDisableAutoUpdatePatch = patch(
    name = "Disable auto-update",
    description = "Suppresses Telegram 13.5.0 help.getAppUpdate requests and proxy sponsor-channel promo polling.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val requestMethods = listOf(
            TelegramAndroidAppUpdateRequestFingerprint.methodOrNull,
            TelegramWebAppUpdateRequestFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(requestMethods.size == 1) {
            "Expected exactly one Telegram 13.5.0 app-update dispatcher, found ${requestMethods.size}"
        }
        val method = requestMethods.single()
        val requestIndex = requireNotNull(telegram1350AppUpdateRequestIndex(method)) {
            "Telegram 13.5.0 help.getAppUpdate sendRequest branch could not be isolated"
        }
        val invoke = requireNotNull(method.implementation).instructions.elementAt(requestIndex)
        require(invoke.opcode in setOf(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) &&
            invoke.opcode.format in setOf(Format.Format35c, Format.Format3rc)) {
            "Telegram 13.5.0 app-update request invoke width changed"
        }
        method.addInstructions(requestIndex, "nop\nnop")
        method.replaceInstruction(requestIndex + 2, "nop")
        val verified = requireNotNull(method.implementation).instructions.toList()
        require(verified.drop(requestIndex).take(3).let { block ->
            block.size == 3 && block.all { it.opcode == Opcode.NOP } &&
                block.sumOf { it.opcode.format.size } == invoke.opcode.format.size
        }) {
            "Telegram 13.5.0 update request suppression changed instruction width"
        }

        val promo = requireNotNull(TelegramCheckPromoInfoInternalFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 checkPromoInfoInternal(Z)V"
        }
        promo.addInstructions(0, "return-void")
    }
}
