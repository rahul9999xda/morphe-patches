package app.template.patches.telegram.privacy

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1346ApplicationOnCreateFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val GHOST_RUNTIME = "Lapp/template/extension/telegram/MorpheGhostModeRuntime;"
private const val GHOST_BUTTONS = "Lapp/template/extension/telegram/MorpheGhostModeButtons;"
private const val CONNECTIONS_MANAGER = "Lorg/telegram/tgnet/ConnectionsManager;"

private val sendRequestInternalFingerprint = Fingerprint(
    definingClass = CONNECTIONS_MANAGER,
    name = "sendRequestInternal",
    returnType = "V",
    parameters = listOf(
        "Lorg/telegram/tgnet/TLObject;",
        "Lorg/telegram/tgnet/RequestDelegate;",
        "Lorg/telegram/tgnet/RequestDelegateTimestamp;",
        "Lorg/telegram/tgnet/QuickAckDelegate;",
        "Lorg/telegram/tgnet/WriteToSocketDelegate;",
        "I", "I", "I", "Z", "I",
    ),
)

/**
 * The first patch only installs the tiny runtime bridge. The request gates and toolbar buttons are
 * independent patches, so Manager selection controls exactly which behavior is present in an APK.
 */
@Suppress("unused")
val telegramGhostModePatch = patch(
    name = "Ghost Mode",
    description = "Adds the runtime Ghost Mode switch used by the selected privacy features.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val startup = requireNotNull(Telegram1346ApplicationOnCreateFingerprint.methodOrNull) {
            "Telegram 13.4.6 Application.onCreate()V was not found"
        }
        val startupBody = startup.implementation?.instructions?.toList()
            ?: throw PatchException("Telegram Application.onCreate()V has no implementation")
        val returns = startupBody.indices.filter { startupBody[it].opcode == Opcode.RETURN_VOID }
        if (returns.isEmpty()) throw PatchException("Telegram Application.onCreate()V has no return-void exit")
        if (startup.implementation!!.registerCount <= startup.parameterTypes.size + 1) {
            throw PatchException("Telegram Application.onCreate()V has no local register for Ghost Mode initialization")
        }
        startup.addInstructions(returns.last(), """
            move-object/from16 v0, p0
            invoke-static {v0}, $GHOST_RUNTIME->install(Ljava/lang/Object;)V
        """.trimIndent())
    }
}

/** Keeps read receipts on the device while Ghost Mode is enabled. */
@Suppress("unused")
val telegramNoReadReceiptsPatch = patch(
    name = "No Read Receipts",
    description = "Holds message-read and played-media receipts while Ghost Mode is enabled.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramGhostModePatch)

    execute {
        val gate = requireNotNull(sendRequestInternalFingerprint.methodOrNull) {
            "Telegram ConnectionsManager.sendRequestInternal(TLObject, RequestDelegate, ...) was not found"
        }
        require(gate.implementation != null && gate.accessFlags and 0x8 == 0) {
            "ConnectionsManager.sendRequestInternal is not an editable instance method"
        }
        require(gate.implementation!!.registerCount > gate.parameterTypes.size + 1) {
            "ConnectionsManager.sendRequestInternal has no local register for the read-receipt gate"
        }
        gate.addInstructions(0, """
            invoke-static {p1, p2}, $GHOST_RUNTIME->dropReadReceipt(Ljava/lang/Object;Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :morphe_read_receipt_continue
            return-void
            :morphe_read_receipt_continue
        """.trimIndent())
    }
}

/** Holds only transitions to online; offline updates always pass through. */
@Suppress("unused")
val telegramHideOnlineStatusPatch = patch(
    name = "Hide Online Status",
    description = "Suppresses account.updateStatus(offline=false) while Ghost Mode is enabled.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramGhostModePatch)

    execute {
        val gate = requireNotNull(sendRequestInternalFingerprint.methodOrNull) {
            "Telegram ConnectionsManager.sendRequestInternal(TLObject, RequestDelegate, ...) was not found"
        }
        require(gate.implementation != null && gate.accessFlags and 0x8 == 0) {
            "ConnectionsManager.sendRequestInternal is not an editable instance method"
        }
        require(gate.implementation!!.registerCount > gate.parameterTypes.size + 1) {
            "ConnectionsManager.sendRequestInternal has no local register for the online-status gate"
        }
        gate.addInstructions(0, """
            invoke-static {p1, p2}, $GHOST_RUNTIME->dropOnlineStatus(Ljava/lang/Object;Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :morphe_online_status_continue
            return-void
            :morphe_online_status_continue
        """.trimIndent())
        val startup = requireNotNull(Telegram1346ApplicationOnCreateFingerprint.methodOrNull) {
            "Telegram 13.4.6 Application.onCreate()V was not found"
        }
        val startupBody = startup.implementation?.instructions?.toList()
            ?: throw PatchException("Telegram Application.onCreate()V has no implementation")
        val returns = startupBody.indices.filter { startupBody[it].opcode == Opcode.RETURN_VOID }
        if (returns.isEmpty()) throw PatchException("Telegram Application.onCreate()V has no return-void exit")
        startup.addInstructions(returns.last(),
            "invoke-static {}, $GHOST_RUNTIME->enableHideOnlineStatus()V")
    }
}

/** Adds the optional Ghost Mode runtime toggle to Telegram's chat-list action bar. */
@Suppress("unused")
val telegramGhostModeButtonPatch = patch(
    name = "Ghost Mode Button",
    description = "Adds a toolbar button that turns Ghost Mode on or off.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramGhostModePatch)

    execute {
        installChatListButton("attachGhost")
    }
}

/** Adds the optional button that releases the held read receipts. */
@Suppress("unused")
val telegramReadReceiptsButtonPatch = patch(
    name = "Read Receipts Button",
    description = "Adds a toolbar button that sends the read receipts held by Ghost Mode.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramNoReadReceiptsPatch, telegramGhostModeButtonPatch)

    execute {
        installChatListButton("attachReads")
    }
}

/**
 * Finds the one chat-list createView that turns telegram_logo_2 into the action-bar title, then
 * attaches the optional button to that exact action bar. This deliberately avoids Morphe Settings
 * and does not alter its startup or UI implementation.
 */
private fun BytecodePatchContext.installChatListButton(entryPoint: String) {
    val logoOwner = "Lorg/telegram/messenger/R\$drawable;"
    val logoField = "telegram_logo_2"
    val candidates = mutableListOf<Triple<String, Int, Int>>()

    classDefForEach { classDef ->
        if (classDef.type.startsWith("Lapp/template/extension/")) return@classDefForEach
        for (method in classDef.methods) {
            if (method.parameterTypes.map { it.toString() } != listOf("Landroid/content/Context;") ||
                method.returnType.toString() != "Landroid/view/View;") continue
            val body = method.implementation?.instructions?.toList() ?: continue
            val logoReads = body.indices.filter { index ->
                val field = (body[index] as? ReferenceInstruction)?.reference as? FieldReference
                field?.definingClass == logoOwner && field.name == logoField && field.type == "I"
            }
            if (logoReads.size != 1) continue
            val logoAt = logoReads.single()
            val setterAt = (logoAt + 1 until body.size).firstOrNull { index ->
                val reference = (body[index] as? ReferenceInstruction)?.reference as? MethodReference
                body[index].opcode == Opcode.INVOKE_VIRTUAL &&
                    reference?.returnType?.toString() == "V" &&
                    reference.parameterTypes.map { it.toString() }.let {
                        it.size == 2 && it[0] == "Ljava/lang/CharSequence;"
                    }
            } ?: continue

            val setterReference = (body[setterAt] as? ReferenceInstruction)?.reference as? MethodReference
            val call = body[setterAt] as? FiveRegisterInstruction
            val receiver = when {
                call != null && call.registerCount >= 1 -> call.registerC
                body[setterAt] is RegisterRangeInstruction ->
                    (body[setterAt] as RegisterRangeInstruction).startRegister
                else -> -1
            }
            if (receiver < 0) continue

            // The receiver must be the ActionBar field, not an unrelated view receiving a title.
            val actionBarLoad = (logoAt until setterAt).lastOrNull { index ->
                val instruction = body[index]
                val registers = instruction as? TwoRegisterInstruction
                val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                instruction.opcode == Opcode.IGET_OBJECT &&
                    registers?.registerA == receiver && field?.name == "actionBar"
            } ?: continue

            val after = setterAt + 1
            if (after >= body.size || actionBarLoad >= setterAt) continue
            candidates.add(Triple(classDef.type, after, receiver))
        }
    }

    if (candidates.size != 1) {
        throw PatchException(
            "Expected one Telegram chat-list action-bar title site for $entryPoint, found ${candidates.size}"
        )
    }

    val (owner, after, barRegister) = candidates.single()
    val method = mutableClassDefBy(owner).methods.single {
        it.parameterTypes.map { type -> type.toString() } == listOf("Landroid/content/Context;") &&
            it.returnType == "Landroid/view/View;" &&
            it.implementation?.instructions?.any { instruction ->
                val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                field?.definingClass == logoOwner && field.name == logoField
            } == true
    }
    method.addInstructions(after,
        "invoke-static/range { v$barRegister .. v$barRegister }, $GHOST_BUTTONS->$entryPoint(Landroid/view/View;)V")
}
