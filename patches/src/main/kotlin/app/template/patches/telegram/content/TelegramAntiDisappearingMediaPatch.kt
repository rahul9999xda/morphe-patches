package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramSecretMediaViewerCloseFingerprint
import app.template.patches.telegram.TelegramAndroidMessageObjectTimedMediaClassifierFingerprint
import app.template.patches.telegram.TelegramWebMessageObjectTimedMediaClassifierFingerprint
import app.template.patches.telegram.TelegramAndroidMessageObjectDialogIdFingerprint
import app.template.patches.telegram.TelegramWebMessageObjectDialogIdFingerprint
import app.template.patches.telegram.TelegramAndroidTimedMediaStorageFingerprint
import app.template.patches.telegram.TelegramWebTimedMediaStorageFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val telegramAntiDisappearingMediaPatch = patch(
    name = "Anti-disappearing media",
    description = "Retains received timed and view-once media by suppressing only the verified SecretMediaViewer expiry callback; pair with Anti-delete for remote deletion updates.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)

    execute {
        val closeMethod = requireNotNull(TelegramSecretMediaViewerCloseFingerprint.methodOrNull) {
            "Missing Telegram 13.5.0 SecretMediaViewer.c(ZZ)Z expiry callback in Android/Web APK"
        }
        require(closeMethod.accessFlags and 0x8 == 0) {
            "Telegram 13.5.0 SecretMediaViewer close callback must be an instance method"
        }
        val implementation = requireNotNull(closeMethod.implementation) {
            "Telegram 13.5.0 SecretMediaViewer close method has no implementation"
        }
        val instructions = implementation.instructions.toList()
        val callbackReads = instructions.mapIndexedNotNull { index, instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            val registers = instruction as? TwoRegisterInstruction
            index.takeIf {
                instruction.opcode == Opcode.IGET_OBJECT &&
                    registers?.registerA == 1 && registers.registerB == 0 &&
                    field?.definingClass == "Lorg/telegram/ui/SecretMediaViewer;" &&
                    field.name == "q0" && field.type == "Ljava/lang/Runnable;"
            }
        }
        require(callbackReads.size == 1) {
            "Expected exactly one SecretMediaViewer.q0 close-callback read, found ${callbackReads.size}"
        }
        val callbackRead = callbackReads.single()
        val runIndexes = instructions.indices.filter { index ->
            val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
            val receiver = when (val instruction = instructions[index]) {
                is FiveRegisterInstruction -> instruction.registerC.takeIf { instruction.registerCount > 0 }
                is RegisterRangeInstruction -> instruction.startRegister.takeIf { instruction.registerCount > 0 }
                else -> null
            }
            val clearInstruction = instructions.getOrNull(index + 1)
            val clearField = (clearInstruction as? ReferenceInstruction)?.reference as? FieldReference
            val clearRegisters = clearInstruction as? TwoRegisterInstruction
            reference?.definingClass == "Ljava/lang/Runnable;" &&
                reference.name == "run" && reference.parameterTypes.isEmpty() &&
                reference.returnType == "V" && index > callbackRead && receiver == 1 &&
                clearInstruction?.opcode == Opcode.IPUT_OBJECT &&
                clearField?.definingClass == "Lorg/telegram/ui/SecretMediaViewer;" &&
                clearField.name == "q0" && clearField.type == "Ljava/lang/Runnable;" &&
                clearRegisters?.registerB == 0
        }
        require(runIndexes.size == 1) {
            "Expected exactly one Runnable.run() followed by q0 reset for SecretMediaViewer.q0, found ${runIndexes.size}"
        }
            closeMethod.replaceInstruction(
            runIndexes.single(),
            "invoke-static {v0, v1}, Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;->runTelegramSecretMediaCloseCallback1350(Ljava/lang/Object;Ljava/lang/Runnable;)V",
        )

        val androidStorage = TelegramAndroidTimedMediaStorageFingerprint.methodOrNull
        val webStorage = TelegramWebTimedMediaStorageFingerprint.methodOrNull
        require((androidStorage != null).xor(webStorage != null)) {
            "Expected exactly one Telegram 13.5.0 timed-media storage cleanup runnable; Android=${androidStorage != null}, Web=${webStorage != null}"
        }
        val messageClassifier = if (androidStorage != null)
            TelegramAndroidMessageObjectTimedMediaClassifierFingerprint.methodOrNull
        else TelegramWebMessageObjectTimedMediaClassifierFingerprint.methodOrNull
        val messageDialogId = if (androidStorage != null)
            TelegramAndroidMessageObjectDialogIdFingerprint.methodOrNull
        else TelegramWebMessageObjectDialogIdFingerprint.methodOrNull
        requireNotNull(messageClassifier) {
            "Missing Telegram 13.5.0 MessageObject.g6(Message) timed-media classifier"
        }.also { method ->
            require(method.accessFlags and 0x8 != 0) {
                "Telegram 13.5.0 MessageObject.g6(Message) must be static"
            }
        }
        requireNotNull(messageDialogId) {
            "Missing Telegram 13.5.0 MessageObject.E0(Message) dialog-id resolver"
        }.also { method ->
            require(method.accessFlags and 0x8 != 0) {
                "Telegram 13.5.0 MessageObject.E0(Message) must be static"
            }
        }
        val expectedMessageObject = if (androidStorage != null) "Lg27;" else "Lh27;"
        require(closeMethod.implementation!!.instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.IGET_OBJECT &&
                field?.definingClass == "Lorg/telegram/ui/SecretMediaViewer;" &&
                field.name == "j0" && field.type == expectedMessageObject
        }) {
            "Telegram 13.5.0 SecretMediaViewer.j0 does not resolve to the active $expectedMessageObject MessageObject"
        }

        installTelegramTimedMediaRetentionHooks(androidStorage != null)
    }
}
