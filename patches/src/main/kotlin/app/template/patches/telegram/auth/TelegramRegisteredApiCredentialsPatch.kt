package app.template.patches.telegram.auth

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

private val Telegram1350BuildVarsAndroidStaticInitializerFingerprint = Fingerprint(
    definingClass = "Lvy0;", name = "<clinit>", returnType = "V", parameters = emptyList(),
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList().orEmpty()
        instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.SPUT_BYTE && field?.definingClass == "Lvy0;" &&
                field.name == "d" && field.type == "B"
        } && instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.SPUT_OBJECT && field?.definingClass == "Lvy0;" &&
                field.name == "e" && field.type == "Ljava/lang/String;"
        } && instructions.any { instruction ->
            val string = (instruction as? ReferenceInstruction)?.reference as? com.android.tools.smali.dexlib2.iface.reference.StringReference
            string?.string == "13.4.6"
        }
    },
)
private val Telegram1350BuildVarsWebStaticInitializerFingerprint = Fingerprint(
    definingClass = "Luy0;", name = "<clinit>", returnType = "V", parameters = emptyList(),
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList().orEmpty()
        instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.SPUT_BYTE && field?.definingClass == "Luy0;" &&
                field.name == "d" && field.type == "B"
        } && instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.SPUT_OBJECT && field?.definingClass == "Luy0;" &&
                field.name == "e" && field.type == "Ljava/lang/String;"
        } && instructions.any { instruction ->
            val string = (instruction as? ReferenceInstruction)?.reference as? com.android.tools.smali.dexlib2.iface.reference.StringReference
            string?.string == "13.4.6"
        }
    },
)
private val Telegram1350BuildVarsApiIdReadAndroidFingerprint = Fingerprint(
    filters = listOf(fieldAccess(definingClass = "Lvy0;", name = "d", type = "B", opcode = Opcode.SGET_BYTE)),
)
private val Telegram1350BuildVarsApiIdReadWebFingerprint = Fingerprint(
    filters = listOf(fieldAccess(definingClass = "Luy0;", name = "d", type = "B", opcode = Opcode.SGET_BYTE)),
)

@Suppress("unused")
val telegramRegisteredApiCredentialsPatch = patch(
    name = "Use registered Telegram API credentials",
    description = "Uses the API ID and API hash of an app registered at my.telegram.org instead of Telegram's bundled credentials. This can help when Telegram rejects the bundled API ID during sign-in. Telegram still chooses the available login-code delivery methods.",
    default = false,
) {
    compatibleWith(
        TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY,
    )

    val apiIdOption by stringOption(
        key = "apiId",
        default = null,
        title = "API ID",
        description = "App api_id from https://my.telegram.org/apps. Leave both fields empty to keep Telegram's bundled credentials.",
        required = false,
    ) { value -> value == null || value.isBlank() || value.trim().toIntOrNull()?.let { it > 0 } == true }

    val apiHashOption by stringOption(
        key = "apiHash",
        default = null,
        title = "API hash",
        description = "App api_hash from https://my.telegram.org/apps. Keep this value private.",
        required = false,
    ) { value -> value == null || value.isBlank() || value.trim().matches(Regex("^[0-9a-fA-F]{32}$")) }

    execute {
        val apiIdText = apiIdOption?.trim()?.takeIf(String::isNotEmpty)
        val apiHash = apiHashOption?.trim()?.takeIf(String::isNotEmpty)

        if (apiIdText == null && apiHash == null) {
            println("Registered Telegram API credentials: both options are empty; bundled credentials retained.")
            return@execute
        }
        if (apiIdText == null || apiHash == null) {
            throw PatchException("Both apiId and apiHash must be supplied together. Leave both empty to retain Telegram's bundled credentials.")
        }

        val apiId = apiIdText.toIntOrNull()
            ?: throw PatchException("apiId must be a positive 32-bit integer.")
        if (apiId <= 0) throw PatchException("apiId must be a positive 32-bit integer.")
        if (!apiHash.matches(Regex("^[0-9a-fA-F]{32}$"))) {
            throw PatchException("apiHash must contain exactly 32 hexadecimal characters.")
        }

        val android1350BuildVars = Telegram1350BuildVarsAndroidStaticInitializerFingerprint.methodOrNull
        val web1350BuildVars = Telegram1350BuildVarsWebStaticInitializerFingerprint.methodOrNull
        val matchedBuildVars = listOfNotNull(android1350BuildVars, web1350BuildVars)
        if (matchedBuildVars.size != 1) {
            throw PatchException("Expected exactly one Telegram 13.5.0 BuildVars initializer; found Android=${android1350BuildVars != null}, Web=${web1350BuildVars != null}.")
        }
        val buildVarsType = if (android1350BuildVars != null) "Lvy0;" else "Luy0;"
        val buildVarsMethod = matchedBuildVars.single()
        val apiIdFieldType = "B"
        val apiIdWriteOpcode = Opcode.SPUT_BYTE
        val instructions = buildVarsMethod.implementation?.instructions?.toList()
            ?: throw PatchException("Telegram BuildVars static initializer has no implementation.")

        val apiIdFieldIndex = instructions.indices.firstOrNull { index ->
            val field = (instructions[index] as? ReferenceInstruction)?.reference as? FieldReference
            instructions[index].opcode == apiIdWriteOpcode &&
                field?.definingClass == buildVarsType && field.name == "d" && field.type == apiIdFieldType
        } ?: throw PatchException("Could not locate the API ID assignment in Telegram BuildVars.")

        val apiHashFieldIndex = instructions.indices.firstOrNull { index ->
            val field = (instructions[index] as? ReferenceInstruction)?.reference as? FieldReference
            instructions[index].opcode == com.android.tools.smali.dexlib2.Opcode.SPUT_OBJECT &&
                field?.definingClass == buildVarsType && field.name == "e" && field.type == "Ljava/lang/String;"
        } ?: throw PatchException("Could not locate the API hash assignment in Telegram BuildVars.")

        if (apiIdFieldIndex == 0 || apiHashFieldIndex == 0) {
            throw PatchException("Telegram BuildVars assignments do not have the expected constant producers.")
        }

        val apiIdProducer = instructions[apiIdFieldIndex - 1] as? OneRegisterInstruction
            ?: throw PatchException("API ID assignment is not preceded by a register constant.")
        val apiHashProducer = instructions[apiHashFieldIndex - 1] as? OneRegisterInstruction
            ?: throw PatchException("API hash assignment is not preceded by a register constant.")

        val apiIdOpcode = instructions[apiIdFieldIndex - 1].opcode
        if (apiIdOpcode != Opcode.CONST_4 &&
            apiIdOpcode != Opcode.CONST_16 &&
            apiIdOpcode != Opcode.CONST) {
            throw PatchException("Unexpected API ID constant instruction: $apiIdOpcode")
        }

        val apiHashOpcode = instructions[apiHashFieldIndex - 1].opcode
        if (apiHashOpcode != Opcode.CONST_STRING &&
            apiHashOpcode != Opcode.CONST_STRING_JUMBO) {
            throw PatchException("Unexpected API hash constant instruction: $apiHashOpcode")
        }

        val apiIdRegister = apiIdProducer.registerA
        val apiHashRegister = apiHashProducer.registerA
        val escapedHash = apiHash.replace("\\", "\\\\").replace("\"", "\\\"")

        // The 13.4.6 APP_ID field is a signed byte. Patch every verified read
        // with a full-width const so registered API IDs above 127 are preserved.
        val apiIdReadFingerprint = if (android1350BuildVars != null)
            Telegram1350BuildVarsApiIdReadAndroidFingerprint
        else Telegram1350BuildVarsApiIdReadWebFingerprint
        val apiIdReadMatches = apiIdReadFingerprint.matchAllOrNull().orEmpty()
        val apiIdReadCount = apiIdReadMatches.sumOf { it.instructionMatches.size }
        if (apiIdReadCount != 6) {
            throw PatchException("Expected exactly 6 Telegram 13.5.0 APP_ID byte reads; found $apiIdReadCount.")
        }
        apiIdReadMatches.forEach { match ->
            match.instructionMatches.map { it.index }.distinct().sortedDescending().forEach { index ->
                val read = match.method.implementation?.instructions?.elementAtOrNull(index)
                    ?: throw PatchException("APP_ID read instruction $index disappeared before mutation.")
                if (read.opcode != Opcode.SGET_BYTE) {
                    throw PatchException("Unexpected APP_ID read opcode at $index: ${read.opcode}")
                }
                val register = (read as? OneRegisterInstruction)?.registerA
                    ?: throw PatchException("APP_ID read at $index has no destination register.")
                match.method.replaceInstruction(index, "const v$register, 0x${apiId.toString(16)}")
            }
        }

        buildVarsMethod.replaceInstruction(
            apiHashFieldIndex - 1,
            "const-string/jumbo v$apiHashRegister, \"$escapedHash\"",
        )

        println("Registered Telegram API credentials applied (API ID $apiId; hash not logged).")
    }
}
