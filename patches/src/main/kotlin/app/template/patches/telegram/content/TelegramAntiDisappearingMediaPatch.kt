package app.template.patches.telegram.content

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_PLUS_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1344MessageObjectAndroidSecretMediaFingerprint
import app.template.patches.telegram.Telegram1344MessageObjectWebSecretMediaFingerprint
import app.template.patches.telegram.Telegram1344SecretMediaViewerCloseAndroidFingerprint
import app.template.patches.telegram.Telegram1344SecretMediaViewerCloseWebFingerprint
import app.template.patches.telegram.Telegram1343MessageObjectSecretMediaAndroidFingerprint
import app.template.patches.telegram.Telegram1343MessageObjectSecretMediaWebFingerprint
import app.template.patches.telegram.Telegram1343SecretMediaViewerCloseAndroidFingerprint
import app.template.patches.telegram.Telegram1343SecretMediaViewerCloseWebFingerprint
import app.template.patches.telegram.Telegram1342MessageObjectSecretMediaAndroidFingerprint
import app.template.patches.telegram.Telegram1342MessageObjectSecretMediaWebFingerprint
import app.template.patches.telegram.Telegram1342SecretMediaViewerCloseAndroidFingerprint
import app.template.patches.telegram.Telegram1342SecretMediaViewerCloseWebFingerprint
import app.template.patches.telegram.Telegram1341MessageObjectSecretMediaAndroidFingerprint
import app.template.patches.telegram.Telegram1341MessageObjectSecretMediaWebFingerprint
import app.template.patches.telegram.TelegramPlus13400MessageObjectSecretMediaFingerprint
import app.template.patches.telegram.TelegramPlus13430MessageObjectSecretMediaFingerprint
import app.template.patches.telegram.TelegramPlus13430SecretMediaViewerCloseFingerprint

/** Plus Messenger 13.4.3.0 build 22791 mapping from the maintained Plus reference patches. */
private val telegramPlus13430ReferenceMessageObjectSecretMediaFingerprint = Fingerprint(
    definingClass = "Lif8;",
    name = "p4",
    returnType = "Z",
    parameters = emptyList(),
)

private val telegramPlus13430ReferenceSecretMediaViewerCloseFingerprint = Fingerprint(
    definingClass = "Lzpb;",
    name = "onAnimationEnd",
    returnType = "V",
    parameters = listOf("Landroid/animation/Animator;"),
    filters = listOf(
        methodCall(
            definingClass = "Ljava/lang/Runnable;",
            name = "run",
            returnType = "V",
        ),
    ),
)
import app.template.patches.telegram.Telegram1341SecretMediaViewerCloseAndroidFingerprint
import app.template.patches.telegram.Telegram1341SecretMediaViewerCloseWebFingerprint
import app.template.patches.telegram.TelegramPlus13400SecretMediaViewerCloseFingerprint
import app.template.patches.telegram.Telegram1340MessageObjectIsSecretMediaInstanceNormalFingerprint
import app.template.patches.telegram.Telegram1340MessageObjectIsSecretMediaInstanceWebFingerprint
import app.template.patches.telegram.Telegram1340SecretMediaViewerCloseNormalFingerprint
import app.template.patches.telegram.Telegram1340SecretMediaViewerCloseWebFingerprint
import app.template.patches.telegram.Telegram1331MessageObjectIsSecretMediaNormalFingerprint
import app.template.patches.telegram.Telegram1331MessageObjectIsSecretMediaWebFingerprint
import app.template.patches.telegram.TelegramR8MessageObjectIsSecretMediaStaticNormalFingerprint
import app.template.patches.telegram.TelegramR8MessageObjectIsSecretMediaStaticWebFingerprint
import app.template.patches.telegram.TelegramR8MessageObjectIsSecretMediaInstanceNormalFingerprint
import app.template.patches.telegram.TelegramR8MessageObjectIsSecretMediaInstanceWebFingerprint
import app.template.patches.telegram.TelegramR8MessageObjectIsSecretMediaExpiryNormalFingerprint
import app.template.patches.telegram.TelegramR8MessageObjectIsSecretMediaExpiryWebFingerprint
import app.template.patches.telegram.TelegramPlusR8MessageObjectIsSecretMediaStaticFingerprint
import app.template.patches.telegram.TelegramPlus13221R8MessageObjectIsSecretMediaStaticFingerprint
import app.template.patches.telegram.TelegramPlusR8MessageObjectIsSecretMediaInstanceFingerprint
import app.template.patches.telegram.TelegramPlus13221R8MessageObjectIsSecretMediaInstanceFingerprint
import app.template.patches.telegram.TelegramPlusR8MessageObjectIsSecretMediaExpiryFingerprint
import app.template.patches.telegram.TelegramPlus13221R8MessageObjectIsSecretMediaExpiryFingerprint
import app.template.patches.telegram.TelegramR8SecretMediaViewerCloseFingerprint
import app.template.patches.telegram.TelegramPlusR8SecretMediaViewerCloseFingerprint
import app.template.patches.telegram.TelegramPlus13221R8SecretMediaViewerCloseFingerprint

private val isSecretMediaInstanceFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "isSecretMedia",
    returnType = "Z",
    parameters = emptyList(),
)

private val isSecretMediaStaticFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "isSecretMedia",
    returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)

private val isSecretPhotoOrVideoFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "isSecretPhotoOrVideo",
    returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)

private val shouldEncryptPhotoOrVideoFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "shouldEncryptPhotoOrVideo",
    returnType = "Z",
    parameters = listOf("I", "Lorg/telegram/tgnet/TLRPC\$Message;"),
)

private val isVoiceOnceFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "isVoiceOnce",
    returnType = "Z",
    parameters = emptyList(),
)

private val isRoundOnceFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "isRoundOnce",
    returnType = "Z",
    parameters = emptyList(),
)

private val needDrawBluredPreviewFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/MessageObject;",
    name = "needDrawBluredPreview",
    returnType = "Z",
    parameters = emptyList(),
)

/**
 * The current MessageObject methods are classifiers used by the actual media
 * viewer, not safe expiry kill-switches. m5()/T7() gates opening SecretMediaViewer
 * and l4()/A6() participates in view-once callback setup. Returning false from
 * those methods blocks viewer behavior. Instead, the current R8 patch guards the
 * viewer's close-time Runnable invocation using the current MessageObject's
 * secret-media predicate. It skips only the expiry/delete callback for secret
 * media, clears the callback field normally, and leaves read-state/viewer setup
 * and non-media callbacks untouched.
 */
@Suppress("unused")
val telegramAntiDisappearingMediaPatch = bytecodePatch(
    name = "Anti-disappearing media",
    description = "Keeps timed and view-once media locally after viewer close; pair with Anti-delete to retain the message after Telegram's server-side TTL deletion update.",
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY,
        TELEGRAM_PLUS_COMPATIBILITY,
        TELEGRAM_WEB_COMPATIBILITY,
    )

    execute {
        val currentR8Methods = listOf(
            Telegram1344MessageObjectAndroidSecretMediaFingerprint,
            Telegram1344MessageObjectWebSecretMediaFingerprint,
            Telegram1343MessageObjectSecretMediaAndroidFingerprint,
            Telegram1343MessageObjectSecretMediaWebFingerprint,
            Telegram1342MessageObjectSecretMediaAndroidFingerprint,
            Telegram1342MessageObjectSecretMediaWebFingerprint,
            Telegram1341MessageObjectSecretMediaAndroidFingerprint,
            Telegram1341MessageObjectSecretMediaWebFingerprint,
            TelegramPlus13430MessageObjectSecretMediaFingerprint,
            telegramPlus13430ReferenceMessageObjectSecretMediaFingerprint,
            TelegramPlus13400MessageObjectSecretMediaFingerprint,
            Telegram1340MessageObjectIsSecretMediaInstanceNormalFingerprint,
            Telegram1340MessageObjectIsSecretMediaInstanceWebFingerprint,
            Telegram1331MessageObjectIsSecretMediaNormalFingerprint,
            Telegram1331MessageObjectIsSecretMediaWebFingerprint,
            TelegramR8MessageObjectIsSecretMediaStaticNormalFingerprint,
            TelegramR8MessageObjectIsSecretMediaStaticWebFingerprint,
            TelegramR8MessageObjectIsSecretMediaInstanceNormalFingerprint,
            TelegramR8MessageObjectIsSecretMediaInstanceWebFingerprint,
            TelegramR8MessageObjectIsSecretMediaExpiryNormalFingerprint,
            TelegramR8MessageObjectIsSecretMediaExpiryWebFingerprint,
            TelegramPlus13221R8MessageObjectIsSecretMediaStaticFingerprint,
            TelegramPlusR8MessageObjectIsSecretMediaStaticFingerprint,
            TelegramPlus13221R8MessageObjectIsSecretMediaInstanceFingerprint,
            TelegramPlusR8MessageObjectIsSecretMediaInstanceFingerprint,
            TelegramPlus13221R8MessageObjectIsSecretMediaExpiryFingerprint,
            TelegramPlusR8MessageObjectIsSecretMediaExpiryFingerprint,
        ).mapNotNull { it.methodOrNull }

        val legacyMethods = listOf(
            isSecretMediaInstanceFingerprint,
            isSecretMediaStaticFingerprint,
            isSecretPhotoOrVideoFingerprint,
            shouldEncryptPhotoOrVideoFingerprint,
            isVoiceOnceFingerprint,
            isRoundOnceFingerprint,
            needDrawBluredPreviewFingerprint,
        ).mapNotNull { it.methodOrNull }

        val current1331 = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "m5" &&
            currentR8Methods.single().definingClass in setOf("Lorg/telegram/messenger/jj;", "Lorg/telegram/messenger/fj;")
        val current1340Android = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Lbw6;"
        val current1340Web = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Ldw6;"
        val current1341Android = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Lmy6;"
        val current1341Web = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Lny6;"
        val current1341Plus = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Lob8;"
        val plus13430Classifier = currentR8Methods.singleOrNull()
        val currentPlus13430 = currentR8Methods.size == 1 &&
            plus13430Classifier?.definingClass in setOf("Lhf8;", "Lif8;") &&
            plus13430Classifier.name in setOf("t5", "p4")
        val currentPlus13430ReferenceLayout = currentPlus13430 &&
            plus13430Classifier?.definingClass == "Lif8;" && plus13430Classifier.name == "p4"
        val current1344Android = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "n5" &&
            currentR8Methods.single().definingClass == "Lzz6;"
        val current1344Web = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "n5" &&
            currentR8Methods.single().definingClass == "Le07;"
        val current1343Android = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Lyz6;"
        val current1343Web = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Ld07;"
        val current1342Android = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Ljz6;"
        val current1342Web = currentR8Methods.size == 1 &&
            currentR8Methods.single().name == "k4" &&
            currentR8Methods.single().definingClass == "Llz6;"
        require(
            current1331 || current1344Android || current1344Web || current1340Android || current1340Web || current1341Android || current1341Web || current1341Plus || currentPlus13430 || currentPlus13430ReferenceLayout || current1342Android || current1342Web || current1343Android || current1343Web || (currentR8Methods.size == 3 && legacyMethods.isEmpty()) ||
                (currentR8Methods.isEmpty() && legacyMethods.size == 7)
        ) {
            "Could not uniquely resolve current R8 or complete legacy secret-media classifiers: " +
                "current=${currentR8Methods.size}, legacy=${legacyMethods.size}"
        }

        // Legacy named-class builds do not share the current R8 viewer close
        // layout; retain compatibility without applying an unverified edit.
        if (currentR8Methods.isEmpty()) return@execute

        val current1344CloseFingerprint = when {
            current1344Android -> Telegram1344SecretMediaViewerCloseAndroidFingerprint
            current1344Web -> Telegram1344SecretMediaViewerCloseWebFingerprint
            else -> null
        }
        val current1340CloseFingerprint = when {
            current1340Android -> Telegram1340SecretMediaViewerCloseNormalFingerprint
            current1340Web -> Telegram1340SecretMediaViewerCloseWebFingerprint
            else -> null
        }
        val current1343CloseFingerprint = when {
            current1343Android -> Telegram1343SecretMediaViewerCloseAndroidFingerprint
            current1343Web -> Telegram1343SecretMediaViewerCloseWebFingerprint
            else -> null
        }
        val current1342CloseFingerprint = when {
            current1342Android -> Telegram1342SecretMediaViewerCloseAndroidFingerprint
            current1342Web -> Telegram1342SecretMediaViewerCloseWebFingerprint
            else -> null
        }
        val current1341CloseFingerprint = when {
            current1341Android -> Telegram1341SecretMediaViewerCloseAndroidFingerprint
            current1341Web -> Telegram1341SecretMediaViewerCloseWebFingerprint
            current1341Plus -> TelegramPlus13400SecretMediaViewerCloseFingerprint
            currentPlus13430ReferenceLayout -> telegramPlus13430ReferenceSecretMediaViewerCloseFingerprint
            currentPlus13430 -> TelegramPlus13430SecretMediaViewerCloseFingerprint
            else -> null
        }
        val closeMethods = listOfNotNull(
            current1344CloseFingerprint?.methodOrNull,
            current1343CloseFingerprint?.methodOrNull,
            current1342CloseFingerprint?.methodOrNull,
            current1341CloseFingerprint?.methodOrNull,
            current1340CloseFingerprint?.methodOrNull,
            // Telegram 13.3.1 uses the same R8 e(ZZ)Z signature as the
            // existing current-R8 fingerprint. Do not register a second,
            // identical fingerprint for the same method.
            TelegramR8SecretMediaViewerCloseFingerprint.methodOrNull,
            TelegramPlus13221R8SecretMediaViewerCloseFingerprint.methodOrNull,
            TelegramPlusR8SecretMediaViewerCloseFingerprint.methodOrNull,
        )
        require(closeMethods.size == 1) {
            "Expected exactly one current R8 SecretMediaViewer close method, found ${closeMethods.size}"
        }
        val closeMethod = closeMethods.single()
        if (current1344Android || current1344Web || current1343Android || current1343Web || current1342Android || current1342Web || current1341Android || current1341Web || current1341Plus || currentPlus13430 || currentPlus13430ReferenceLayout || current1340Android || current1340Web) {
            require(closeMethod.accessFlags and 0x8 == 0) {
                "Current SecretMediaViewer close callback must be an instance method"
            }
            require(closeMethod.implementation!!.registerCount >= 4) {
                "Current SecretMediaViewer close callback has insufficient scratch registers"
            }
        }
        val instructions = requireNotNull(closeMethod.implementation) {
            "SecretMediaViewer close method has no implementation"
        }.instructions.toList()
        val runIndexes = instructions.indices.filter { index ->
            val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
            reference?.definingClass == "Ljava/lang/Runnable;" &&
                reference.name == "run" && reference.parameterTypes.isEmpty() && reference.returnType == "V"
        }

        if (currentPlus13430ReferenceLayout) {
            require(runIndexes.isNotEmpty()) {
                "Plus 13.4.3.0 reference close listener contains no Runnable.run() callback"
            }
            runIndexes.sortedDescending().forEach { runIndex ->
                require(instructions[runIndex].opcode == Opcode.INVOKE_INTERFACE) {
                    "Expected invoke-interface Runnable.run() in Plus close listener"
                }
                val callbackReceiver = when (val invoke = instructions[runIndex]) {
                    is FiveRegisterInstruction -> invoke.registerC
                    is RegisterRangeInstruction -> invoke.startRegister
                    else -> throw app.morphe.patcher.patch.PatchException(
                        "Unexpected invoke-interface Runnable.run() register format"
                    )
                }
                val viewerFieldIndex = (0 until runIndex).lastOrNull { index ->
                    val field = (instructions[index] as? ReferenceInstruction)?.reference as? FieldReference
                    instructions[index].opcode == Opcode.IGET_OBJECT &&
                        field?.definingClass == "Lorg/telegram/ui/SecretMediaViewer;" &&
                        field.name == "D0" && field.type == "Ljava/lang/Runnable;"
                } ?: throw app.morphe.patcher.patch.PatchException(
                    "Could not find SecretMediaViewer.D0 before Plus Runnable.run()"
                )
                val fieldInstruction = instructions[viewerFieldIndex] as TwoRegisterInstruction
                val callbackRegister = fieldInstruction.registerA
                val viewerRegister = fieldInstruction.registerB
                require(callbackRegister == callbackReceiver) {
                    "Plus D0 callback register v$callbackRegister does not match Runnable receiver v$callbackReceiver"
                }
                require(viewerRegister in 0..15) {
                    "Plus SecretMediaViewer register v$viewerRegister cannot be encoded in iget-object"
                }
                val afterInvoke = instructions.getOrNull(runIndex + 1)
                    ?: throw app.morphe.patcher.patch.PatchException(
                        "No instruction follows Plus Runnable.run() for skip label"
                    )
                val runLabel = "morphe_ad_run_callback_$runIndex"
                val skipLabel = "morphe_ad_skip_callback_$runIndex"
                closeMethod.addInstructionsWithLabels(
                    runIndex,
                    """
                        iget-object v0, v$viewerRegister, Lorg/telegram/ui/SecretMediaViewer;->w0:Lif8;
                        if-eqz v0, :$runLabel
                        invoke-static {v0}, Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;->isPlus13430ReferenceSecretMedia(Ljava/lang/Object;)Z
                        move-result v0
                        if-nez v0, :$skipLabel
                        :$runLabel
                    """.trimIndent(),
                    ExternalLabel(skipLabel, afterInvoke),
                )
            }
            return@execute
        }

        val messageClassifier = if (
            current1331 || current1344Android || current1344Web || current1340Android || current1340Web || current1341Android || current1341Web || current1341Plus || currentPlus13430 || currentPlus13430ReferenceLayout || current1342Android || current1342Web || current1343Android || current1343Web
        ) currentR8Methods.single() else currentR8Methods.first { it.name == "l4" || it.name == "A6" }
        require(messageClassifier.accessFlags and 0x8 == 0) {
            "MessageObject secret-media classifier must be an instance method"
        }
        val plusClassifier = messageClassifier.definingClass in setOf(
            "Lorg/telegram/messenger/x20;", "Lorg/telegram/messenger/z20;", "Lob8;", "Lhf8;", "Lif8;",
        )
        // n0 is the animation/transition completion callback in 13.3.1.
        // The one-shot callback is o1 in Telegram/Web, D0 in Plus 13.4.0.0, and E1 in Plus 13.4.3.0.
        // Plus 13.4.0.0's c(ZZ)Z close method uses viewer.w0 with D0.
        // Plus 13.4.3.0 uses viewer.w0 with E1 for the caller-supplied expiry callback.
        // Plus 13.4.0.0 uses w0/D0; Plus 13.4.3.0 uses w0/E1.
        // Older synthetic Plus callbacks remain on their separate p2/p1 path.
        val currentPlusCloseLayout = current1341Plus || (currentPlus13430 && !currentPlus13430ReferenceLayout)
        val legacyPlusCloseLayout = plusClassifier && !current1341Plus && !currentPlus13430
        val callbackFieldName = when {
            currentPlus13430ReferenceLayout -> "D0"
            currentPlus13430 -> "E1"
            current1341Plus -> "D0"
            else -> "o1"
        }
        val callbackIndex = if (legacyPlusCloseLayout) {
            require(runIndexes.size == 1) {
                "Expected one legacy Plus close-time Runnable.run() callback, found ${runIndexes.size}"
            }
            runIndexes.single()
        } else {
            // Current Android/Web use SecretMediaViewer.g0 + o1. Plus 13.4.0.0 uses w0 + D0; Plus 13.4.3.0 uses w0 + E1.
            // Verify both exact fields and their receiver register.
            val activeMessageFieldName = if (currentPlusCloseLayout) "w0" else "g0"
            val activeMessageFieldIndexes = instructions.indices.filter { index ->
                val instruction = instructions[index]
                val reference = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                instruction.opcode == Opcode.IGET_OBJECT &&
                    (instruction as? TwoRegisterInstruction)?.registerB == 0 &&
                    reference?.definingClass == "Lorg/telegram/ui/SecretMediaViewer;" &&
                    reference.name == activeMessageFieldName &&
                    reference.type == messageClassifier.definingClass
            }
            require(activeMessageFieldIndexes.isNotEmpty()) {
                "Could not verify SecretMediaViewer.$activeMessageFieldName as the active MessageObject field"
            }

            val callbackFieldIndexes = instructions.indices.filter { index ->
                val reference = (instructions[index] as? ReferenceInstruction)?.reference as? FieldReference
                val registers = instructions[index] as? TwoRegisterInstruction
                instructions[index].opcode == Opcode.IGET_OBJECT &&
                    registers?.registerA == 1 && registers?.registerB == 0 &&
                    reference?.definingClass == "Lorg/telegram/ui/SecretMediaViewer;" &&
                    reference.name == callbackFieldName && reference.type == "Ljava/lang/Runnable;"
            }
            require(callbackFieldIndexes.size == 1) {
                "Expected one SecretMediaViewer.$callbackFieldName close-callback read, found ${callbackFieldIndexes.size}"
            }
            val callbackFieldIndex = callbackFieldIndexes.single()
            val callbackReceiverRegister = (instructions[callbackFieldIndex] as TwoRegisterInstruction).registerA
            val closeCallbackRuns = runIndexes.filter { index ->
                val instruction = instructions[index]
                val receiver = when (instruction) {
                    is FiveRegisterInstruction -> instruction.registerC.takeIf { instruction.registerCount > 0 }
                    is RegisterRangeInstruction -> instruction.startRegister.takeIf { instruction.registerCount > 0 }
                    else -> null
                }
                index > callbackFieldIndex && receiver == callbackReceiverRegister
            }
            require(closeCallbackRuns.isNotEmpty()) {
                "No close callback Runnable.run() follows the active callback field register"
            }
            // Bind the run call to the exact callback field read. Plus 13.4.3.0's E1 is the
            // caller-supplied expiry Runnable; D0 is the unrelated transition callback.
            closeCallbackRuns.minByOrNull { it - callbackFieldIndex }!!
        }
        require(callbackIndex in runIndexes) { "Resolved callback index is not a Runnable.run() call" }

        val replacement = when {
            currentPlus13430 -> {
                // Plus 13.4.3.0 stores the actual expiry callback in E1 and uses
                // t5() for timed/view-once media. D0 is only the transition callback.
                "invoke-static {v0, v1}, Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;->runPlus13430SecretMediaCloseCallback(Ljava/lang/Object;Ljava/lang/Runnable;)V"
            }
            currentPlusCloseLayout -> {
                // Older Plus builds keep their separate D0/k4 callback layout.
                "invoke-static {v0, v1}, Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;->runSecretMediaCloseCallback(Ljava/lang/Object;Ljava/lang/Runnable;)V"
            }
            legacyPlusCloseLayout -> {
                // Historical Plus synthetic close animation receives its active
                // MessageObject and callback in the original p2/p1 parameter slots.
                """
                    if-eqz p1, :morphe_skip_expiry_callback
                    if-eqz p2, :morphe_run_expiry_callback
                    invoke-virtual {p2}, ${messageClassifier.definingClass}->A6()Z
                    move-result v2
                    if-nez v2, :morphe_skip_expiry_callback
                    :morphe_run_expiry_callback
                    invoke-interface {p1}, Ljava/lang/Runnable;->run()V
                    :morphe_skip_expiry_callback
                """.trimIndent()
            }
            current1344Android || current1344Web -> {
                // 13.4.4 Normal Android/Web use SecretMediaViewer.g0 and
                // MessageObject.n5(). Use a single-instruction Java bridge rather
                // than a multi-line replaceInstruction() payload.
                "invoke-static {v0, v1}, Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;->runTelegramSecretMediaCloseCallback(Ljava/lang/Object;Ljava/lang/Runnable;)V"
            }
            else -> {
            val messageClass = messageClassifier.definingClass
            val classifierName = messageClassifier.name
            """
                iget-object v2, v0, Lorg/telegram/ui/SecretMediaViewer;->g0:${messageClass}
                if-eqz v2, :morphe_run_expiry_callback
                invoke-virtual {v2}, ${messageClass}->${classifierName}()Z
                move-result v2
                if-nez v2, :morphe_skip_expiry_callback
                :morphe_run_expiry_callback
                invoke-interface {v1}, Ljava/lang/Runnable;->run()V
                :morphe_skip_expiry_callback
            """.trimIndent()
            }
        }
        // Secret-media callback is skipped, but the surrounding close method
        // still clears the callback field and completes the viewer lifecycle normally.
        closeMethod.replaceInstruction(callbackIndex, replacement)
    }
}
