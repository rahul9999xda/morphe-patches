package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_1350_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_1350_COMPATIBILITY
import app.template.patches.telegram.Telegram1350FileLoadOperationUpdateParamsAndroidFingerprint
import app.template.patches.telegram.Telegram1350FileLoadOperationUpdateParamsWebFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val telegramDownloadBoostPatch = patch(
    name = "Download speed boost",
    description = "Raises eligible download chunk size to 1 MB and concurrent parts to 12 while preserving Telegram's small-chunk retry paths.",
) {
    compatibleWith(TELEGRAM_1350_COMPATIBILITY, TELEGRAM_WEB_1350_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val methods = listOfNotNull(
            Telegram1350FileLoadOperationUpdateParamsAndroidFingerprint.methodOrNull,
            Telegram1350FileLoadOperationUpdateParamsWebFingerprint.methodOrNull,
        ).distinct()
        require(methods.size == 1) {
            "Expected exactly one Telegram 13.5.0 FileLoadOperation.r()V method, found ${methods.size}"
        }

        val method = methods.single()
        val owner = method.definingClass
        require(owner == "La94;" || owner == "Lb94;") {
            "Unexpected Telegram 13.5.0 FileLoadOperation owner: $owner"
        }
        require(method.accessFlags and 0x8 == 0) {
            "Telegram 13.5.0 FileLoadOperation.r()V must be an instance method"
        }
        val implementation = requireNotNull(method.implementation) {
            "Telegram 13.5.0 FileLoadOperation.r()V has no implementation"
        }
        require(implementation.registerCount >= 3) {
            "Telegram 13.5.0 FileLoadOperation.r()V has insufficient registers"
        }

        val instructions = implementation.instructions.toList()
        val setupCalls = instructions.indices.filter { index ->
            val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
            instructions[index].opcode == Opcode.INVOKE_VIRTUAL &&
                reference?.definingClass == owner &&
                reference.name == "u" &&
                reference.parameterTypes.isEmpty() &&
                reference.returnType == "V"
        }
        require(setupCalls.size == 1) {
            "Expected one FileLoadOperation.u()V setup call in r(), found ${setupCalls.size}"
        }
        val setupIndex = setupCalls.single()
        require(setupIndex + 1 < instructions.size) {
            "FileLoadOperation.r()V setup call is unexpectedly terminal"
        }

        // u() applies Telegram's device/network policy to the baseline fields:
        // o = preferred chunk size, p = normal part count, q = large-file part count.
        // Override only those policy inputs immediately after u() returns. The
        // subsequent stock decision tree still selects 32 KiB chunks for small
        // files and 32 KiB/4-part retry behavior after Telegram's fallback flags.
        method.addInstructions(
            setupIndex + 1,
            """
                const/high16 v0, 0x100000
                iput v0, p0, $owner->o:I
                const/16 v0, 0xC
                iput-byte v0, p0, $owner->p:B
                iput-byte v0, p0, $owner->q:B
            """.trimIndent(),
        )
    }
}
