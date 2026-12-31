package app.template.patches.telegram.content

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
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
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val TIMED_MEDIA_QUERY =
    "SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN ("
private const val TIMED_MEDIA_RUNTIME =
    "Lapp/template/extension/telegram/TelegramAntiDisappearingRuntime;"

private fun localCount(m: Method): Int =
    m.implementation!!.registerCount - (if (m.accessFlags and 0x8 == 0) 1 else 0) -
        m.parameterTypes.sumOf { if (it.toString() == "J" || it.toString() == "D") 2 else 1 }

internal fun installTelegramTimedMediaRetentionHooks(android: Boolean) {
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

    val first = m.getInstruction(start)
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
        ExternalLabel("morphe_timed_media_stock", first),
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
