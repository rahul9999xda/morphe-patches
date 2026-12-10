package app.template.patches.telegram.content

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants.TELEGRAM_1346_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_1346_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.telegram.signature.telegramSpoofDependency
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.SendScreenshotMessageSecretFingerprint
import app.template.patches.telegram.SendScreenshotMessageUserFingerprint
import app.template.patches.telegram.Telegram1344ScreenshotNotificationAndroidFingerprint
import app.template.patches.telegram.Telegram1344ScreenshotNotificationWebFingerprint
import app.template.patches.telegram.Telegram1343ScreenshotNotificationAndroidFingerprint
import app.template.patches.telegram.Telegram1343ScreenshotNotificationWebFingerprint
import app.template.patches.telegram.Telegram1342ScreenshotNotificationAndroidFingerprint
import app.template.patches.telegram.Telegram1342ScreenshotNotificationWebFingerprint
import app.template.patches.telegram.Telegram1341ScreenshotNotificationAndroidFingerprint
import app.template.patches.telegram.Telegram1341ScreenshotNotificationWebFingerprint
import app.template.patches.telegram.Telegram1340SendScreenshotNotificationNormalFingerprint
import app.template.patches.telegram.Telegram1340SendScreenshotNotificationWebFingerprint
import app.template.patches.telegram.Telegram1331SendScreenshotNotificationNormalFingerprint
import app.template.patches.telegram.Telegram1331SendScreenshotNotificationWebFingerprint
import app.template.patches.telegram.TelegramR8SendScreenshotNotificationNormalFingerprint
import app.template.patches.telegram.TelegramR8SendScreenshotNotificationWebFingerprint
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

// Telegram / Telegram Web 13.4.6 screenshot action processors (74211 / 74219).
// j0 builds TL_messages_sendScreenshotNotification and passes it to this class's
// M(TLObject, MessageObject, String, helper, Object, HashMap, boolean) dispatcher.
// Only that one M call is suppressed; j0 also handles unrelated encrypted actions.
private fun telegram1346ScreenshotDispatchIndex(method: com.android.tools.smali.dexlib2.iface.Method): Int? {
    val instructions = method.implementation?.instructions?.toList() ?: return null
    val calls = instructions.indices.filter { index ->
        val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
        reference?.name == "M" && reference.returnType == "V" &&
            reference.parameterTypes.map { it.toString() } == listOf(
                "Lorg/telegram/tgnet/TLObject;",
                if (method.definingClass == "Lh4a;") "Ls07;" else "Lw07;",
                "Ljava/lang/String;",
                if (method.definingClass == "Lh4a;") "Lt3a;" else "Lt4a;",
                "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
            ) &&
            reference.definingClass == method.definingClass &&
            instructions[index].opcode.format.size == 6
    }
    return calls.singleOrNull()
}
private val telegram1346ScreenshotAndroidFingerprint = Fingerprint(
    definingClass = "Lh4a;", name = "j0", returnType = "Z",
    parameters = listOf("J", "Ls07;", "Z"),
    custom = { method, _ -> telegram1346ScreenshotDispatchIndex(method) != null },
)
private val telegram1346ScreenshotWebFingerprint = Fingerprint(
    definingClass = "Lh5a;", name = "j0", returnType = "Z",
    parameters = listOf("J", "Lw07;", "Z"),
    custom = { method, _ -> telegram1346ScreenshotDispatchIndex(method) != null },
)

@Suppress("unused")
val telegramAntiScreenshotNotificationPatch = bytecodePatch(
    name = "Anti-screenshot notification",
    description = "Blocks screenshot notifications from being sent to the other user.",
    default = true,
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY, TELEGRAM_1346_COMPATIBILITY, TELEGRAM_WEB_1346_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        // 13.4.6 uses a new action owner and helper signature in each APK.
        val currentAndroid1346 = telegram1346ScreenshotAndroidFingerprint.methodOrNull
        val currentWeb1346 = telegram1346ScreenshotWebFingerprint.methodOrNull
        // Telegram/Web use the audited boolean dispatchers or request-specific
        // handlers below; retain the legacy named helpers as a fallback.
        val currentAndroid1344 = Telegram1344ScreenshotNotificationAndroidFingerprint.methodOrNull
        val currentWeb1344 = Telegram1344ScreenshotNotificationWebFingerprint.methodOrNull
        val currentAndroid1343 = Telegram1343ScreenshotNotificationAndroidFingerprint.methodOrNull
        val currentWeb1343 = Telegram1343ScreenshotNotificationWebFingerprint.methodOrNull
        val currentAndroid1342 = Telegram1342ScreenshotNotificationAndroidFingerprint.methodOrNull
        val currentWeb1342 = Telegram1342ScreenshotNotificationWebFingerprint.methodOrNull
        val currentAndroid1341 = Telegram1341ScreenshotNotificationAndroidFingerprint.methodOrNull
        val currentWeb1341 = Telegram1341ScreenshotNotificationWebFingerprint.methodOrNull
        val currentAndroid1340 = Telegram1340SendScreenshotNotificationNormalFingerprint.methodOrNull
        val currentWeb1340 = Telegram1340SendScreenshotNotificationWebFingerprint.methodOrNull
        val currentAndroid = Telegram1331SendScreenshotNotificationNormalFingerprint.methodOrNull
            ?: TelegramR8SendScreenshotNotificationNormalFingerprint.methodOrNull
        val currentWeb = Telegram1331SendScreenshotNotificationWebFingerprint.methodOrNull
            ?: TelegramR8SendScreenshotNotificationWebFingerprint.methodOrNull

        require(listOf(currentAndroid1346, currentWeb1346, currentAndroid1344, currentWeb1344, currentAndroid1343, currentWeb1343, currentAndroid1342, currentWeb1342, currentAndroid1341, currentWeb1341, currentAndroid1340, currentWeb1340, currentAndroid, currentWeb).count { it != null } <= 1) {
            "Ambiguous screenshot-notification dispatcher: more than one target profile matched"
        }

        when {
            currentAndroid1346 != null -> {
                val method = currentAndroid1346
                val index = requireNotNull(telegram1346ScreenshotDispatchIndex(method)) {
                    "Telegram 13.4.6 Android screenshot notification helper call could not be isolated"
                }
                method.addInstructions(index, "nop\\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentWeb1346 != null -> {
                val method = currentWeb1346
                val index = requireNotNull(telegram1346ScreenshotDispatchIndex(method)) {
                    "Telegram Web 13.4.6 screenshot notification helper call could not be isolated"
                }
                method.addInstructions(index, "nop\\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentAndroid1344 != null -> {
                val method = currentAndroid1344
                val instructions = requireNotNull(method.implementation) { "Telegram 13.4.4 Android screenshot action method has no implementation" }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lj2a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf("Lorg/telegram/tgnet/TLObject;", "Lzz6;", "Ljava/lang/String;", "Lv1a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z") && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) { "Expected one screenshot request dispatch in Telegram 13.4.4 Android; found ${requestIndexes.size}" }
                val index = requestIndexes.single()
                require(method.implementation!!.instructions.elementAt(index).opcode.format.size == 6) { "Telegram 13.4.4 Android screenshot invoke width changed" }
                method.addInstructions(index, "nop\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentWeb1344 != null -> {
                val method = currentWeb1344
                val instructions = requireNotNull(method.implementation) { "Telegram Web 13.4.4 screenshot action method has no implementation" }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lj3a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf("Lorg/telegram/tgnet/TLObject;", "Le07;", "Ljava/lang/String;", "Lv2a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z") && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) { "Expected one screenshot request dispatch in Telegram Web 13.4.4; found ${requestIndexes.size}" }
                val index = requestIndexes.single()
                require(method.implementation!!.instructions.elementAt(index).opcode.format.size == 6) { "Telegram Web 13.4.4 screenshot invoke width changed" }
                method.addInstructions(index, "nop\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentAndroid1343 != null -> {
                val method = currentAndroid1343
                val instructions = requireNotNull(method.implementation) { "Telegram 13.4.3 Android screenshot action method has no implementation" }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lj2a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf("Lorg/telegram/tgnet/TLObject;", "Lyz6;", "Ljava/lang/String;", "Lv1a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z") && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) { "Expected one screenshot-notification request dispatch in Telegram 13.4.3 Android; found ${requestIndexes.size}" }
                val index = requestIndexes.single()
                require(method.implementation!!.instructions.elementAt(index).opcode.format.size == 6) { "Telegram 13.4.3 Android screenshot request invoke width changed" }
                method.addInstructions(index, "nop\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentWeb1343 != null -> {
                val method = currentWeb1343
                val instructions = requireNotNull(method.implementation) { "Telegram Web 13.4.3 screenshot action method has no implementation" }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lj3a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf("Lorg/telegram/tgnet/TLObject;", "Ld07;", "Ljava/lang/String;", "Lv2a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z") && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) { "Expected one screenshot-notification request dispatch in Telegram Web 13.4.3; found ${requestIndexes.size}" }
                val index = requestIndexes.single()
                require(method.implementation!!.instructions.elementAt(index).opcode.format.size == 6) { "Telegram Web 13.4.3 screenshot request invoke width changed" }
                method.addInstructions(index, "nop\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentAndroid1342 != null -> {
                val method = currentAndroid1342
                val instructions = requireNotNull(method.implementation) { "Telegram 13.4.2 screenshot action method has no implementation" }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lz1a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf("Lorg/telegram/tgnet/TLObject;", "Ljz6;", "Ljava/lang/String;", "Ll1a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z") && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) { "Expected one screenshot-notification request dispatch in Telegram 13.4.2 Android; found ${requestIndexes.size}" }
                val index = requestIndexes.single()
                require(method.implementation!!.instructions.elementAt(index).opcode.format.size == 6) { "Telegram 13.4.2 Android screenshot request invoke width changed" }
                method.addInstructions(index, "nop\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentWeb1342 != null -> {
                val method = currentWeb1342
                val instructions = requireNotNull(method.implementation) { "Telegram Web 13.4.2 screenshot action method has no implementation" }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Ly2a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf("Lorg/telegram/tgnet/TLObject;", "Llz6;", "Ljava/lang/String;", "Lk2a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z") && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) { "Expected one screenshot-notification request dispatch in Telegram Web 13.4.2; found ${requestIndexes.size}" }
                val index = requestIndexes.single()
                require(method.implementation!!.instructions.elementAt(index).opcode.format.size == 6) { "Telegram Web 13.4.2 screenshot request invoke width changed" }
                method.addInstructions(index, "nop\nnop")
                method.replaceInstruction(index + 2, "nop")
            }
            currentAndroid1341 != null -> {
                val method = currentAndroid1341
                val instructions = requireNotNull(method.implementation) {
                    "Telegram 13.4.1 screenshot action method has no implementation"
                }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lw0a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf(
                            "Lorg/telegram/tgnet/TLObject;", "Lmy6;", "Ljava/lang/String;",
                            "Li0a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
                        ) && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) {
                    "Expected one screenshot-notification request dispatch in Telegram 13.4.1; found ${requestIndexes.size}"
                }
                run {
                    val index = requestIndexes.single()
                    val widthBytes = method.implementation!!.instructions.elementAt(index).opcode.format.size
                    require(widthBytes == 6) {
                        "Expected a three-code-unit screenshot notification invoke, found $widthBytes bytes"
                    }
                    // invoke-virtual/range is three DEX code units. Keep the
                    // original method width so branch and try offsets stay stable.
                    method.addInstructions(index, "nop\nnop")
                    method.replaceInstruction(index + 2, "nop")
                }
            }
            currentWeb1341 != null -> {
                val method = currentWeb1341
                val instructions = requireNotNull(method.implementation) {
                    "Telegram Web 13.4.1 screenshot action method has no implementation"
                }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lv1a;" && reference.name == "M" &&
                        reference.parameterTypes == listOf(
                            "Lorg/telegram/tgnet/TLObject;", "Lny6;", "Ljava/lang/String;",
                            "Lh1a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
                        ) && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) {
                    "Expected one screenshot-notification request dispatch in Telegram Web 13.4.1; found ${requestIndexes.size}"
                }
                run {
                    val index = requestIndexes.single()
                    val widthBytes = method.implementation!!.instructions.elementAt(index).opcode.format.size
                    require(widthBytes == 6) {
                        "Expected a three-code-unit screenshot notification invoke, found $widthBytes bytes"
                    }
                    // invoke-virtual/range is three DEX code units. Keep the
                    // original method width so branch and try offsets stay stable.
                    method.addInstructions(index, "nop\nnop")
                    method.replaceInstruction(index + 2, "nop")
                }
            }
            currentAndroid1340 != null -> {
                // j0 also processes unrelated encrypted-chat actions. Do not return
                // early from it. Remove only the one request dispatch for the
                // screenshot notification, preserving local service-message state.
                val method = currentAndroid1340
                val instructions = requireNotNull(method.implementation) {
                    "Telegram 13.4.0 screenshot action method has no implementation"
                }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Lex9;" &&
                        reference.name == "M" &&
                        reference.parameterTypes == listOf(
                            "Lorg/telegram/tgnet/TLObject;", "Lbw6;", "Ljava/lang/String;",
                            "Lqw9;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
                        ) && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) {
                    "Expected one screenshot-notification request dispatch in Telegram 13.4.0; found ${requestIndexes.size}"
                }
                run {
                    val index = requestIndexes.single()
                    val widthBytes = method.implementation!!.instructions.elementAt(index).opcode.format.size
                    require(widthBytes == 6) {
                        "Expected a three-code-unit screenshot notification invoke, found $widthBytes bytes"
                    }
                    // invoke-virtual/range is three DEX code units. Keep the
                    // original method width so branch and try offsets stay stable.
                    method.addInstructions(index, "nop\nnop")
                    method.replaceInstruction(index + 2, "nop")
                }
            }
            currentWeb1340 != null -> {
                // Web uses a distinct action processor and native helper signature.
                // Remove only its screenshot request dispatch, not the whole action handler.
                val method = currentWeb1340
                val instructions = requireNotNull(method.implementation) {
                    "Telegram Web 13.4.0 screenshot action method has no implementation"
                }.instructions.toList()
                val requestIndexes = instructions.indices.filter { index ->
                    val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.definingClass == "Ldy9;" &&
                        reference.name == "M" &&
                        reference.parameterTypes == listOf(
                            "Lorg/telegram/tgnet/TLObject;", "Ldw6;", "Ljava/lang/String;",
                            "Lpx9;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
                        ) && reference.returnType == "V"
                }
                require(requestIndexes.size == 1) {
                    "Expected one screenshot-notification request dispatch in Telegram Web 13.4.0; found ${requestIndexes.size}"
                }
                run {
                    val index = requestIndexes.single()
                    val widthBytes = method.implementation!!.instructions.elementAt(index).opcode.format.size
                    require(widthBytes == 6) {
                        "Expected a three-code-unit screenshot notification invoke, found $widthBytes bytes"
                    }
                    // invoke-virtual/range is three DEX code units. Keep the
                    // original method width so branch and try offsets stay stable.
                    method.addInstructions(index, "nop\nnop")
                    method.replaceInstruction(index + 2, "nop")
                }
            }
            currentAndroid != null -> currentAndroid.addInstructions(0, """
                const/4 v0, 0x0
                return v0
            """)
            currentWeb != null -> currentWeb.addInstructions(0, """
                const/4 v0, 0x0
                return v0
            """)
            else -> {
                // Older named builds retain the two historical notification helpers.
                val legacy = listOfNotNull(
                    SendScreenshotMessageUserFingerprint.methodOrNull,
                    SendScreenshotMessageSecretFingerprint.methodOrNull,
                )
                require(legacy.isNotEmpty()) {
                    "No audited screenshot-notification dispatcher matched this APK"
                }
                legacy.forEach { it.addInstructions(0, "return-void") }
            }
        }
    }
}
