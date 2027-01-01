package app.template.patches.telegram.content

import app.morphe.patcher.Fingerprint
import app.template.patches.telegram.TelegramAndroidTimedMediaStorageFingerprint
import app.template.patches.telegram.TelegramWebTimedMediaStorageFingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.SwitchPayload
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val TIMED_MEDIA_QUERY =
    "SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN ("
private const val TIMED_MEDIA_RUNTIME =
    "Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;"
private const val TIMED_MEDIA_VIEWER = "Lorg/telegram/ui/SecretMediaViewer;"
private const val TIMED_MEDIA_EXPIRY_RUNNABLE = "Lm97;"

/**
 * Match dexlib2 conditional opcodes by enum, not their display mnemonic.
 */
private val CONDITIONAL_BRANCH_OPCODES = setOf(
    Opcode.IF_EQ, Opcode.IF_NE, Opcode.IF_LT, Opcode.IF_GE, Opcode.IF_GT, Opcode.IF_LE,
    Opcode.IF_EQZ, Opcode.IF_NEZ, Opcode.IF_LTZ, Opcode.IF_GEZ, Opcode.IF_GTZ, Opcode.IF_LEZ,
)

internal fun installTelegramTimedMediaRetentionHooks(android: Boolean) {
    // These are the actual Telegram lifecycle entry points: Qb/Pb starts a timed-media
    // destroy timer and sends the opened mark; Pb/Ob marks view-once media expired.
    // Viewer-open and m97 guards remain as defensive fallbacks for already queued timers.
    installTimedMediaOpenGuard(android)
    installViewOnceExpiryGuard(android)
    installViewerOpenTracking(android)
    installViewerExpiryGuard(android)

    val fingerprint = if (android) TelegramAndroidTimedMediaStorageFingerprint
        else TelegramWebTimedMediaStorageFingerprint
    val matches = requireNotNull(fingerprint.matchAllOrNull()) {
        "Telegram 13.5.0 timed-media storage cleanup runnable not found"
    }
    require(matches.size == 1) {
        "Expected one Telegram 13.5.0 timed-media storage cleanup runnable, found ${matches.size}"
    }
    injectStorageCleanup(
        matches.single().method,
        "$TIMED_MEDIA_RUNTIME->keepStoredTimedMedia1350(Ljava/lang/Object;)Z",
    )
}

/**
 * Telegram's chat-level timed-media opener. Android 13.5.0 uses Lor1.Qb(MessageObject,Z)
 * and Web uses Lpr1.Pb(MessageObject,Z). This is the point that writes Message.destroyTime
 * and calls MessagesController.D3(...), so returning null here prevents both the local timer
 * and the server's media-open mark. A viewer-open observer alone is too late.
 */
private fun installTimedMediaOpenGuard(android: Boolean) {
    val messageObject = if (android) "Lg27;" else "Lh27;"
    val fingerprint = Fingerprint(
        definingClass = if (android) "Lor1;" else "Lpr1;",
        name = if (android) "Qb" else "Pb",
        returnType = if (android) "Lhj1;" else "Ljj1;",
        parameters = listOf(messageObject, "Z"),
        custom = { method, _ ->
            val instructions = method.implementation?.instructions?.toList().orEmpty()
            val hasDestroyTime = instructions.any { instruction ->
                val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                instruction.opcode == Opcode.IPUT && field?.definingClass == "Lorg/telegram/tgnet/TLRPC\$Message;" &&
                    field.name == "destroyTime" && field.type == "I"
            }
            val hasTtl = instructions.any { instruction ->
                val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                instruction.opcode == Opcode.IGET && field?.definingClass == "Lorg/telegram/tgnet/TLRPC\$Message;" &&
                    field.name == "ttl" && field.type == "I"
            }
            val channel = if (android) "Lbqb;" else "Lyqb;"
            val startsServerTimer = instructions.any { instruction ->
                val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                instruction.opcode in setOf(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) &&
                    reference?.definingClass == "Lra7;" && reference.name == "D3" &&
                    reference.parameterTypes == listOf("J", "I", channel, "I", "J", "Z") &&
                    reference.returnType == "V"
            }
            hasDestroyTime && hasTtl && startsServerTimer
        },
    )
    val matches = requireNotNull(fingerprint.matchAllOrNull()) {
        "Telegram 13.5.0 timed-media timer opener was not found"
    }
    require(matches.size == 1) {
        "Expected one Telegram 13.5.0 timed-media timer opener, found ${matches.size}"
    }
    val method = matches.single().method
    require(method.accessFlags and 0x8 == 0 && method.implementation != null) {
        "Telegram 13.5.0 timed-media timer opener is no longer an instance method with code"
    }
    method.addInstructions(
        0,
        """
            move-object/from16 v0, p1
            invoke-static {v0}, $TIMED_MEDIA_RUNTIME->shouldSuppressTimedMediaOpen1350(Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :morphe_timed_media_stock_open
            const/4 v0, 0x0
            return-object v0
            :morphe_timed_media_stock_open
        """.trimIndent(),
    )
}

/**
 * Telegram has a separate view-once path. Android Lor1.Pb(MessageObject) and Web
 * Lpr1.Ob(MessageObject) set MessageObject.I0 and queue the delete-show-once task.
 * Return null before those side effects for eligible received media.
 */
private fun installViewOnceExpiryGuard(android: Boolean) {
    val messageObject = if (android) "Lg27;" else "Lh27;"
    val fingerprint = Fingerprint(
        definingClass = if (android) "Lor1;" else "Lpr1;",
        name = if (android) "Pb" else "Ob",
        returnType = if (android) "Lfc2;" else "Lgc2;",
        parameters = listOf(messageObject),
        custom = { method, _ ->
            val instructions = method.implementation?.instructions?.toList().orEmpty()
            val hasForceExpired = instructions.any { instruction ->
                val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                instruction.opcode == Opcode.IPUT_BOOLEAN && field?.definingClass == messageObject &&
                    field.name == "I0" && field.type == "Z"
            }
            val schedulesExpiry = instructions.any { instruction ->
                val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                instruction.opcode == Opcode.INVOKE_VIRTUAL && reference?.definingClass == "Lra7;" &&
                    reference.name == "T" && reference.parameterTypes == listOf("I", "J") &&
                    reference.returnType == "J"
            }
            val checksViewOnce = instructions.any { instruction ->
                val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                instruction.opcode == Opcode.INVOKE_VIRTUAL && reference?.definingClass == messageObject &&
                    reference.name == "x4" && reference.parameterTypes.isEmpty() && reference.returnType == "Z"
            }
            hasForceExpired && schedulesExpiry && checksViewOnce
        },
    )
    val matches = requireNotNull(fingerprint.matchAllOrNull()) {
        "Telegram 13.5.0 view-once expiry method was not found"
    }
    require(matches.size == 1) {
        "Expected one Telegram 13.5.0 view-once expiry method, found ${matches.size}"
    }
    val method = matches.single().method
    require(method.accessFlags and 0x8 == 0 && method.implementation != null) {
        "Telegram 13.5.0 view-once expiry method is no longer an instance method with code"
    }
    method.addInstructions(
        0,
        """
            move-object/from16 v0, p1
            invoke-static {v0}, $TIMED_MEDIA_RUNTIME->shouldSuppressViewOnceExpiry1350(Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :morphe_view_once_stock_expiry
            const/4 v0, 0x0
            return-object v0
            :morphe_view_once_stock_expiry
        """.trimIndent(),
    )
}

/**
 * Track the SecretMediaViewer media-open entry as a secondary retention signal. The actual
 * timer start and view-once expiry are intercepted earlier in the chat activity handlers above.
 * The viewer open/render implementation itself remains stock.
 */
private fun installViewerOpenTracking(android: Boolean) {
    val messageObject = if (android) "Lg27;" else "Lh27;"
    val parameters = if (android) {
        listOf(messageObject, "Llp1;", "Lhj1;", "Lfc2;")
    } else {
        listOf(messageObject, "Lmp1;", "Ljj1;", "Lgc2;")
    }
    val fingerprint = Fingerprint(
        definingClass = TIMED_MEDIA_VIEWER,
        name = "h",
        returnType = "V",
        parameters = parameters,
    )
    val matches = requireNotNull(fingerprint.matchAllOrNull()) {
        "Telegram 13.5.0 SecretMediaViewer.h(MessageObject,...) open method not found"
    }
    require(matches.size == 1) {
        "Expected one Telegram 13.5.0 media viewer open method, found " + matches.size
    }
    val method = matches.single().method
    require(method.accessFlags and 0x8 == 0 && method.implementation != null) {
        "Telegram 13.5.0 SecretMediaViewer.h is no longer an instance method with code"
    }
    require(method.implementation!!.registerCount > 0) {
        "Telegram 13.5.0 SecretMediaViewer.h has no scratch register for retention tracking"
    }
    method.addInstructions(
        0,
        """
            move-object/from16 v0, p1
            invoke-static/range {v0 .. v0}, $TIMED_MEDIA_RUNTIME->trackOpenedTimedMedia1350(Ljava/lang/Object;)V
        """.trimIndent(),
    )
}

/**
 * Telegram 13.5.0 folded the active-viewer expiry work into m97.run(). Skip only the destructive
 * branch for tracked media; leave its ID in the cleanup list so the storage hook can filter that
 * ID while allowing Telegram to clean unrelated IDs in the same batch.
 */
private fun installViewerExpiryGuard(android: Boolean) {
    val messageObject = if (android) "Lg27;" else "Lh27;"
    val fingerprint = Fingerprint(
        definingClass = TIMED_MEDIA_EXPIRY_RUNNABLE,
        name = "run",
        returnType = "V",
        parameters = emptyList(),
        custom = { method, _ -> isTimedMediaExpiryRunnable(method, messageObject) },
    )
    val matches = requireNotNull(fingerprint.matchAllOrNull()) {
        "Telegram 13.5.0 active-viewer timed-media expiry runnable m97.run()V not found"
    }
    require(matches.size == 1) {
        "Expected one Telegram 13.5.0 active-viewer expiry runnable, found " + matches.size
    }
    injectViewerExpiryGuard(matches.single().method, android, messageObject)
}

private fun isTimedMediaExpiryRunnable(method: Method, messageObject: String): Boolean {
    if (method.accessFlags and 0x8 != 0 || method.implementation == null ||
        method.parameterTypes.isNotEmpty() || method.returnType != "V") return false
    val instructions = method.implementation!!.instructions.toList()
    val hasViewerMessage = instructions.any { instruction ->
        val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
        instruction.opcode == Opcode.IGET_OBJECT &&
            field?.definingClass == TIMED_MEDIA_VIEWER &&
            field.name == "j0" && field.type == messageObject
    }
    val hasExpiryFlagWrite = instructions.any { instruction ->
        val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
        instruction.opcode == Opcode.IPUT_BOOLEAN &&
            field?.definingClass == messageObject && field.name == "I0" && field.type == "Z"
    }
    val hasControllerExpiry = instructions.any { instruction ->
        val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
        instruction.opcode == Opcode.INVOKE_VIRTUAL &&
            reference?.definingClass == "Lra7;" && reference.name == "T" &&
            reference.parameterTypes == listOf("I", "J") && reference.returnType == "J"
    }
    val removeCount = instructions.count { instruction ->
        val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
        instruction.opcode == Opcode.INVOKE_VIRTUAL &&
            reference?.definingClass == "Ljava/util/ArrayList;" && reference.name == "remove" &&
            reference.parameterTypes == listOf("Ljava/lang/Object;") && reference.returnType == "Z"
    }
    return hasViewerMessage && hasExpiryFlagWrite && hasControllerExpiry &&
        removeCount == 1 && instructions.any { it.opcode == Opcode.PACKED_SWITCH }
}

private fun injectViewerExpiryGuard(method: MutableMethod, android: Boolean, messageObject: String) {
    val body = method.implementation!!.instructions.toList()
    val removeIndices = body.indices.filter { index ->
        val reference = (body[index] as? ReferenceInstruction)?.reference as? MethodReference
        body[index].opcode == Opcode.INVOKE_VIRTUAL &&
            reference?.definingClass == "Ljava/util/ArrayList;" && reference.name == "remove" &&
            reference.parameterTypes == listOf("Ljava/lang/Object;") && reference.returnType == "Z"
    }
    require(removeIndices.size == 1) {
        "Telegram 13.5.0 m97.run() no longer has one active message-ID removal point"
    }
    val removeIndex = removeIndices.single()

    // Resolve the first forward conditional target after the destructive block. In both APKs this
    // is the stock :cond_119 (Android) / :cond_116 (Web) continuation after I0/T/r1 handling.
    val addresses = IntArray(body.size + 1)
    for (index in body.indices) addresses[index + 1] = addresses[index] + body[index].codeUnits
    val indexAtAddress = addresses.withIndex().associate { it.value to it.index }
    val skipTargets = body.indices.mapNotNull { index ->
        if (index >= removeIndex) return@mapNotNull null
        val instruction = body[index]
        if (instruction !is OffsetInstruction || instruction.opcode !in CONDITIONAL_BRANCH_OPCODES) {
            return@mapNotNull null
        }
        indexAtAddress[addresses[index] + instruction.codeOffset]?.takeIf { it > removeIndex }
    }
    val skipIndex = skipTargets.minOrNull()
        ?: error("Telegram 13.5.0 m97.run() has no verified continuation after active expiry")

    val forceExpiredIndex = body.indices.firstOrNull { index ->
        val field = (body[index] as? ReferenceInstruction)?.reference as? FieldReference
        index > removeIndex && body[index].opcode == Opcode.IPUT_BOOLEAN &&
            field?.definingClass == messageObject && field.name == "I0" && field.type == "Z"
    } ?: error("Telegram 13.5.0 m97.run() no longer writes MessageObject.I0 after ID removal")
    val timerIndex = body.indices.firstOrNull { index ->
        val reference = (body[index] as? ReferenceInstruction)?.reference as? MethodReference
        index > removeIndex && reference?.definingClass == "Lra7;" &&
            reference.name == "T" && reference.parameterTypes == listOf("I", "J") &&
            reference.returnType == "J"
    } ?: error("Telegram 13.5.0 m97.run() no longer invokes the active media expiry controller")
    val viewerCallbackIndex = body.indices.firstOrNull { index ->
        val field = (body[index] as? ReferenceInstruction)?.reference as? FieldReference
        index > removeIndex && body[index].opcode == Opcode.IPUT_OBJECT &&
            field?.definingClass == TIMED_MEDIA_VIEWER && field.name == "r1" &&
            field.type == "Ljava/lang/Runnable;"
    } ?: error("Telegram 13.5.0 m97.run() no longer schedules the viewer expiry callback")
    require(skipIndex > maxOf(forceExpiredIndex, timerIndex, viewerCallbackIndex)) {
        "Telegram 13.5.0 m97.run() expiry continuation no longer skips all destructive callbacks"
    }

    val scratch = 20
    require(method.implementation!!.registerCount > scratch) {
        "Telegram 13.5.0 m97.run() no longer has the audited v20 scratch register"
    }
    val activeMessageRegister = if (android) "v2" else "v3"
    val skip = method.getInstruction(skipIndex)
    method.addInstructions(
        removeIndex,
        """
            move-object/from16 v$scratch, $activeMessageRegister
            invoke-static/range {v$scratch .. v$scratch}, $TIMED_MEDIA_RUNTIME->shouldKeepTimedMediaExpiry1350(Ljava/lang/Object;)Z
            move-result v$scratch
            if-nez v$scratch, :morphe_timed_media_skip_expiry
        """.trimIndent(),
        ExternalLabel("morphe_timed_media_skip_expiry", skip),
    )
}

private fun injectStorageCleanup(m: MutableMethod, keepRef: String) {
    require(m.parameterTypes.isEmpty() && m.accessFlags and 0x8 == 0) {
        "Telegram 13.5.0 storage target is no longer instance run()V"
    }
    val body = m.implementation!!.instructions.toList()
    val queries = body.indices.filter {
        ((body[it] as? ReferenceInstruction)?.reference as? StringReference)?.string == TIMED_MEDIA_QUERY
    }
    val switches = body.indices.filter {
        body[it].opcode == Opcode.PACKED_SWITCH || body[it].opcode == Opcode.SPARSE_SWITCH
    }
    require(queries.size == 1) { "Expected one Telegram 13.5.0 expired-media SQL query, found ${queries.size}" }
    require(switches.size == 1) { "Expected one Telegram 13.5.0 expired-media switch, found ${switches.size}" }

    val flow = TimedFlow.of(m)
    val query = queries.single()
    val switch = switches.single()
    val start = flow.normal[switch].filter { it in (switch + 1)..query }.maxOrNull()
        ?: error("Telegram 13.5.0 expired-media SQL query is not a switch arm")
    require((start until query).all { body[it] !is OffsetInstruction && body[it].opcode.canContinue() } &&
        body.indices.none { from ->
            from !in start until query && (flow.normal[from] + flow.exceptional[from]).any { it in (start + 1)..query }
        }) { "Telegram 13.5.0 expired-media cleanup arm is no longer straight-line code" }

    val fields = body.mapNotNull { instruction ->
        val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
        field?.takeIf {
            instruction.opcode == Opcode.IGET_WIDE &&
                it.definingClass == m.definingClass && it.type == "J"
        }
    }.distinctBy { it.toString() }
    require(fields.size == 1 && fields.single().name == "d") {
        "Telegram 13.5.0 storage runnable dialog-id field is not uniquely d:J"
    }
    val idsField = body.any { instruction ->
        val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
        instruction.opcode == Opcode.IGET_OBJECT &&
            field?.definingClass == m.definingClass &&
            field.name == "c" && field.type == "Ljava/util/ArrayList;"
    }
    require(idsField) {
        "Telegram 13.5.0 storage runnable no longer stores message IDs in c:ArrayList"
    }
    require(m.implementation!!.registerCount == 24) {
        "Telegram 13.5.0 storage cleanup register layout changed; refusing the audited v22 scratch mapping"
    }
    val scratchRegister = 22
    val firstScratchUse = body.indices.firstOrNull { index ->
        val instruction = body[index]
        when (instruction) {
            is com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction ->
                instruction.registerCount > 0 && instruction.registerC == scratchRegister ||
                    instruction.registerCount > 1 && instruction.registerD == scratchRegister ||
                    instruction.registerCount > 2 && instruction.registerE == scratchRegister ||
                    instruction.registerCount > 3 && instruction.registerF == scratchRegister ||
                    instruction.registerCount > 4 && instruction.registerG == scratchRegister
            is com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction ->
                scratchRegister in instruction.startRegister until (instruction.startRegister + instruction.registerCount)
            is com.android.tools.smali.dexlib2.iface.instruction.ThreeRegisterInstruction ->
                instruction.registerA == scratchRegister || instruction.registerB == scratchRegister ||
                    instruction.registerC == scratchRegister
            is com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction ->
                instruction.registerA == scratchRegister || instruction.registerB == scratchRegister
            is com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction ->
                instruction.registerA == scratchRegister
            else -> false
        }
    } ?: error("Telegram 13.5.0 storage cleanup has no verified scratch-register use")
    require(firstScratchUse > start && body[firstScratchUse].opcode == Opcode.CONST_16 &&
        (body[firstScratchUse] as? com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction)?.registerA == scratchRegister) {
        "Telegram 13.5.0 storage cleanup v22 is no longer dead until its stock const/16 assignment"
    }

    m.addInstructions(
        start,
        """
            move-object/from16 v22, p0
            invoke-static/range {v22 .. v22}, $keepRef
            move-result v0
            if-eqz v0, :morphe_timed_media_stock
            return-void
            :morphe_timed_media_stock
            move-object/from16 v0, v22
        """.trimIndent(),
    )
}

private class TimedFlow private constructor(
    val instructions: List<Instruction>,
    val normal: Array<List<Int>>,
    val exceptional: Array<List<Int>>,
) {
    companion object {
        private val payloads = setOf(Opcode.PACKED_SWITCH_PAYLOAD, Opcode.SPARSE_SWITCH_PAYLOAD, Opcode.ARRAY_PAYLOAD)
        private val switches = setOf(Opcode.PACKED_SWITCH, Opcode.SPARSE_SWITCH)
        fun of(m: Method): TimedFlow {
            val impl = requireNotNull(m.implementation)
            val ins = impl.instructions.toList()
            val count = ins.size
            val addresses = IntArray(count + 1)
            val indexAt = HashMap<Int, Int>(count * 2)
            for (i in 0 until count) {
                indexAt[addresses[i]] = i
                addresses[i + 1] = addresses[i] + ins[i].codeUnits
            }
            fun target(from: Int, offset: Int) =
                indexAt[addresses[from] + offset] ?: error("Timed-media branch lands between instructions")
            val normal = Array(count) { mutableListOf<Int>() }
            for (i in 0 until count) {
                val instruction = ins[i]
                val opcode = instruction.opcode
                val out = normal[i]
                when {
                    opcode in payloads -> Unit
                    opcode in switches -> {
                        val payload = ins[target(i, (instruction as OffsetInstruction).codeOffset)] as SwitchPayload
                        payload.switchElements.forEach { out += target(i, it.offset) }
                        if (i + 1 < count) out += i + 1
                    }
                    opcode == Opcode.FILL_ARRAY_DATA -> if (i + 1 < count) out += i + 1
                    instruction is OffsetInstruction -> {
                        out += target(i, instruction.codeOffset)
                        if (opcode.canContinue() && i + 1 < count) out += i + 1
                    }
                    opcode.canContinue() -> if (i + 1 < count) out += i + 1
                }
            }
            val exceptional = Array(count) { mutableListOf<Int>() }
            impl.tryBlocks.forEach { block ->
                val start = block.startCodeAddress
                val end = start + block.codeUnitCount
                val handlers = block.exceptionHandlers.map {
                    indexAt[it.handlerCodeAddress] ?: error("Timed-media handler lands between instructions")
                }
                for (i in 0 until count) if (addresses[i] >= start && addresses[i] < end) exceptional[i] += handlers
            }
            return TimedFlow(ins, Array(count) { normal[it] }, Array(count) { exceptional[it] })
        }
    }
}
