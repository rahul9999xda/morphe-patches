package app.template.patches.telegram.signature

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants.TELEGRAM_PLUS_COMPATIBILITY
import app.template.patches.telegram.TelegramPlus13430LocationControllerConstructorFingerprint
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val PLUS_CLONE_SIGNATURE_HASH = "7907B891941A"

private val PLUS_13430_STARTUP_COMPATIBILITY = Compatibility(
    name = "Telegram Plus",
    packageName = "org.telegram.plus",
    apkFileType = ApkFileType.APK,
    appIconColor = 0x2CA5E0,
    targets = listOf(AppTarget(version = "13.4.3.0", versionCode = 22798)),
)

/**
 * Plus 13.4.3.0 build 22798 computes its signing-certificate hash in u2a.p() and checks
 * the result with String.contains("7907B891941A"). The check appends IsClone: True
 * when the marker is found.
 */
private val PlusSignatureVerificationFingerprint = Fingerprint(
    definingClass = "Lu2a;",
    name = "p",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
    strings = listOf(PLUS_CLONE_SIGNATURE_HASH),
)

/** Plus 13.4.3.0 build 22791 reference repository layout. */
private val PlusSignatureVerificationReferenceFingerprint = Fingerprint(
    definingClass = "Lw2a;",
    name = "p",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
    strings = listOf(PLUS_CLONE_SIGNATURE_HASH),
)

/**
 * Targeted Plus clone-signature bypass. This avoids replacing Android's global
 * PackageInfo.CREATOR / Parcel creator caches. It changes only the String.contains
 * argument in Plus's own signature-check method.
 *
 * Important: insert AFTER the hash const-string (hashIndex + 1). The label for the
 * normal branch is attached to the hash const-string; inserting before it places the
 * replacement on the exception-handler path and the normal branch skips it.
 */
@Suppress("unused")
val telegramPlusSignatureKillerPatch = bytecodePatch(
    name = "0 Signature Killer",
    description = "Disables Plus Messenger's in-app clone-signature marker check without changing Android PackageManager or Parcel state.",
    default = true,
) {
    compatibleWith(TELEGRAM_PLUS_COMPATIBILITY)

    execute {
        val currentMethod = PlusSignatureVerificationFingerprint.methodOrNull
        val referenceMethod = PlusSignatureVerificationReferenceFingerprint.methodOrNull
        val method = currentMethod ?: referenceMethod
            ?: throw PatchException("Could not resolve Plus 13.4.3.0 signature verification method (Lu2a.p or Lw2a.p)")
        val methodLabel = if (currentMethod != null) "u2a.p()" else "w2a.p()"
        val instructions = method.implementation?.instructions?.toList()
            ?: throw PatchException("Plus signature verification method $methodLabel has no implementation")

        val hashIndexes = instructions.mapIndexedNotNull { index, instruction ->
            val value = (instruction as? Instruction21c)?.reference as? StringReference
            index.takeIf { value?.string == PLUS_CLONE_SIGNATURE_HASH }
        }
        if (hashIndexes.size != 1) {
            throw PatchException("Expected one Plus clone-signature hash in $methodLabel, found ${hashIndexes.size}")
        }

        val hashIndex = hashIndexes.single()
        val containsInstruction = instructions.getOrNull(hashIndex + 1)
            ?: throw PatchException("String.contains instruction is missing after Plus clone-signature hash")
        if (containsInstruction.opcode != Opcode.INVOKE_VIRTUAL) {
            throw PatchException("Expected invoke-virtual String.contains immediately after Plus clone-signature hash")
        }
        val containsReference = (containsInstruction as? ReferenceInstruction)?.reference as? MethodReference
            ?: throw PatchException("Could not resolve Plus signature String.contains reference")
        if (containsReference.definingClass != "Ljava/lang/String;" ||
            containsReference.name != "contains" ||
            containsReference.parameterTypes.size != 1 ||
            containsReference.parameterTypes[0].toString() != "Ljava/lang/CharSequence;" ||
            containsReference.returnType != "Z"
        ) {
            throw PatchException("Plus clone-signature hash is not followed by the expected String.contains(CharSequence)Z")
        }
        val invoke = containsInstruction as? FiveRegisterInstruction
            ?: throw PatchException("Could not resolve Plus String.contains register layout")
        if (invoke.registerCount != 2) {
            throw PatchException("Unexpected Plus String.contains argument count: ${invoke.registerCount}")
        }
        val receiver = invoke.registerC
        if (receiver !in 0..255) {
            throw PatchException("Plus String.contains receiver register is out of const-string range: v$receiver")
        }

        // The receiver register is overwritten with the empty string immediately
        // before contains. Empty string never contains the clone marker.
        method.addInstruction(hashIndex + 1, "const-string v$receiver, \"\"")

        val patched = method.implementation?.instructions?.toList()
            ?: throw PatchException("Plus signature verification method lost its implementation after insertion")
        val inserted = patched.getOrNull(hashIndex + 1) as? Instruction21c
            ?: throw PatchException("Plus Signature Killer insertion did not emit const-string")
        val insertedValue = (inserted.reference as? StringReference)?.string
        if (insertedValue != "") {
            throw PatchException("Plus Signature Killer inserted an unexpected value: $insertedValue")
        }
        val shiftedContains = patched.getOrNull(hashIndex + 2)
        val shiftedReference = (shiftedContains as? ReferenceInstruction)?.reference as? MethodReference
        if (shiftedReference?.definingClass != "Ljava/lang/String;" || shiftedReference.name != "contains") {
            throw PatchException("Plus Signature Killer did not preserve the original String.contains instruction")
        }

        println("Plus Signature Killer: neutralized the in-app clone hash comparison in $methodLabel.")
    }
}

/**
 * Plus 13.4.3.0 startup deadlock repair.
 *
 * jj7.f(I) creates the LocationController while holding jj7.class. The
 * LocationController constructor posts a Runnable to the main Handler. If
 * LaunchActivity holds MessageQueue while waiting for jj7.class, that creates
 * a lock inversion and ART aborts during startup. Defer only this constructor
 * post until the jj7 class monitor has been released; preserve the same gp.o3
 * scheduler and Runnable semantics after the lock is gone.
 */
@Suppress("unused")
val telegramPlusStartupLocationLockRepairPatch = bytecodePatch(
    name = "01 Plus startup location lock repair",
    description = "Defers the Plus LocationController main-thread post until its singleton class monitor is released, preventing the startup MessageQueue lock inversion.",
    default = true,
) {
    compatibleWith(PLUS_13430_STARTUP_COMPATIBILITY)
    extendWith("extensions/extension.mpe")

    execute {
        val method = requireNotNull(TelegramPlus13430LocationControllerConstructorFingerprint.methodOrNull) {
            "Plus 13.4.3.0 LocationController constructor lock path was not found"
        }
        val instructions = method.implementation?.instructions?.toList()
            ?: throw PatchException("Plus LocationController constructor has no implementation")
        val postIndexes = instructions.indices.filter { index ->
            val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
            instructions[index].opcode == Opcode.INVOKE_STATIC &&
                reference?.definingClass == "Lgp;" &&
                reference.name == "o3" &&
                reference.parameterTypes == listOf("Ljava/lang/Runnable;") &&
                reference.returnType == "V"
        }
        if (postIndexes.size != 1) {
            throw PatchException("Expected exactly one gp.o3(Runnable) in Plus LocationController constructor, found ${postIndexes.size}")
        }
        val postIndex = postIndexes.single()
        val invoke = instructions[postIndex] as? FiveRegisterInstruction
            ?: throw PatchException("Plus LocationController gp.o3 call has an unexpected register format")
        if (invoke.registerCount != 1) {
            throw PatchException("Plus LocationController gp.o3 call argument count changed: ${invoke.registerCount}")
        }
        val runnableRegister = invoke.registerC
        method.replaceInstruction(
            postIndex,
            "invoke-static {v$runnableRegister}, Lapp/template/extension/telegram/MorphePlusRuntime;->deferLocationControllerPost(Ljava/lang/Runnable;)V",
        )

        val patchedInstructions = method.implementation?.instructions?.toList()
            ?: throw PatchException("Plus LocationController constructor lost its implementation")
        val replacement = patchedInstructions.getOrNull(postIndex) as? ReferenceInstruction
            ?: throw PatchException("Plus startup lock repair did not emit the deferred post call")
        val replacementReference = replacement.reference as? MethodReference
        if (replacementReference?.definingClass != "Lapp/template/extension/telegram/MorphePlusRuntime;" ||
            replacementReference.name != "deferLocationControllerPost" ||
            replacementReference.parameterTypes != listOf("Ljava/lang/Runnable;") ||
            replacementReference.returnType != "V"
        ) {
            throw PatchException("Plus startup lock repair emitted an unexpected replacement method")
        }
        println("Plus startup lock repair: deferred the LocationController Runnable until jj7.class is unlocked.")
    }
}
