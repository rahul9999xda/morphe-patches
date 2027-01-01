package app.template.patches.telegram.auth

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramAndroidLoginCodeSettingsFingerprint
import app.template.patches.telegram.TelegramWebLoginCodeSettingsFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

private const val ALLOW_FIREBASE = "allow_firebase"

@Suppress("unused")
val telegramPreferInAppLoginCodePatch = patch(
    name = "Prefer in-app login codes",
    description = "Disables Firebase SMS eligibility in the initial login request so Telegram can select another supported method when its servers permit it. Does not force server-side delivery or bypass email, 2-step verification, or other authentication requirements.",
    default = false,
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)

    execute {
        val androidMethod = TelegramAndroidLoginCodeSettingsFingerprint.methodOrNull
        val webMethod = TelegramWebLoginCodeSettingsFingerprint.methodOrNull
        val matched = listOfNotNull(androidMethod, webMethod)
        if (matched.size != 1) {
            throw PatchException(
                "Expected exactly one Telegram 13.5.0 auth.sendCode CodeSettings builder; " +
                    "Android=${androidMethod != null}, Web=${webMethod != null}."
            )
        }
        val method = matched.single()
        val target = if (androidMethod != null) "Telegram 13.5.0" else "Telegram Web 13.5.0"
        val instructions = method.implementation?.instructions?.toList()
            ?: throw PatchException("$target CodeSettings builder has no implementation.")
        val expectedWrites = if (androidMethod != null) 1 else 2
        val writes = instructions.mapIndexedNotNull { index, instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            index.takeIf {
                instruction.opcode == Opcode.IPUT_BOOLEAN &&
                    field?.name == ALLOW_FIREBASE && field.type == "Z"
            }
        }
        if (writes.size != expectedWrites) {
            throw PatchException(
                "Unexpected $target allow_firebase write count: ${writes.size}; expected $expectedWrites."
            )
        }
        val firstIndex = writes.first()
        val write = instructions[firstIndex] as? TwoRegisterInstruction
            ?: throw PatchException("Unexpected $target allow_firebase instruction format.")
        val settingsRegister = write.registerB
        val settingsType = ((instructions[firstIndex] as ReferenceInstruction).reference as FieldReference).definingClass
        // Android LaunchActivity.U initializes v13 to zero; the Web Lbg6.h
        // builder initializes v8 to zero before the first allow_firebase write.
        val zeroRegister = if (androidMethod != null) 13 else 8
        val zeroInitialized = instructions.take(firstIndex).any { instruction ->
            instruction.opcode == Opcode.CONST_4 &&
                (instruction as? OneRegisterInstruction)?.registerA == zeroRegister &&
                (instruction as? NarrowLiteralInstruction)?.narrowLiteral == 0
        }
        if (!zeroInitialized) {
            throw PatchException("Verified zero register v$zeroRegister is not initialized in $target.")
        }
        if (write.registerA == zeroRegister) {
            throw PatchException("Unexpected $target register alias for allow_firebase.")
        }
        method.replaceInstruction(
            firstIndex,
            "iput-boolean v$zeroRegister, v$settingsRegister, $settingsType->$ALLOW_FIREBASE:Z",
        )
    }
}
