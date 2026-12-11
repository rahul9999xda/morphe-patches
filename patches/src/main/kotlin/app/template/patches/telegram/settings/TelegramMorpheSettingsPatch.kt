package app.template.patches.telegram.settings

import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.AccessFlags
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.addMethod
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1346ProfileActivityCreateViewAndroidFingerprint
import app.template.patches.telegram.Telegram1346ProfileActivityCreateViewWebFingerprint
import app.template.patches.telegram.Telegram1346ProfileActivityUserIdFieldFingerprint
import app.template.patches.telegram.Telegram1346ProfileActivitySettingsBuilderFingerprint
import app.template.patches.telegram.Telegram1346ProfileActivitySettingsClickFingerprint
import app.template.patches.telegram.Telegram1346ProfileSettingsRowTypeAndroidFingerprint
import app.template.patches.telegram.Telegram1346ProfileSettingsRowTypeWebFingerprint
import app.template.patches.telegram.Telegram1346ProfileSettingsRowBindAndroidFingerprint
import app.template.patches.telegram.Telegram1346ProfileSettingsRowBindWebFingerprint
import app.template.patches.telegram.Telegram1346ApplicationOnCreateFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterAndroidGetInstanceFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterAndroidAddObserverFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterAndroidDelegateFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterAndroidPostFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterWebGetInstanceFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterWebAddObserverFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterWebDelegateFingerprint
import app.template.patches.telegram.Telegram1346NotificationCenterWebPostFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectAndroidOwnerFieldFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectAndroidTextFieldFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectWebOwnerFieldFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectWebTextFieldFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectAndroidCanForwardFingerprint
import app.template.patches.telegram.Telegram1346MessageObjectWebCanForwardFingerprint
import app.template.patches.telegram.Telegram1346AccountInstanceAndroidFactoryFingerprint
import app.template.patches.telegram.Telegram1346AccountInstanceWebFactoryFingerprint
import app.template.patches.telegram.Telegram1346SendHelperAndroidInstanceFingerprint
import app.template.patches.telegram.Telegram1346SendHelperWebInstanceFingerprint
import app.template.patches.telegram.Telegram1346SendHelperAndroidForwardFingerprint
import app.template.patches.telegram.Telegram1346SendHelperWebForwardFingerprint
import app.template.patches.telegram.Telegram1346ForwardOptionsAndroidDefaultFingerprint
import app.template.patches.telegram.Telegram1346ForwardOptionsWebDefaultFingerprint
import app.template.patches.telegram.Telegram1346SendHelperAndroidCopyFingerprint
import app.template.patches.telegram.Telegram1346SendHelperWebCopyFingerprint
import app.template.patches.telegram.Telegram1346SendHelperAndroidCopySendFingerprint
import app.template.patches.telegram.Telegram1346SendHelperWebCopySendFingerprint
import app.template.patches.telegram.Telegram1346SendHelperAndroidTextCopyFingerprint
import app.template.patches.telegram.Telegram1346SendHelperWebTextCopyFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import org.w3c.dom.Element

/**
 * Adds Morphe Settings to the native Telegram 13.4.6 ProfileActivity Settings page.
 * The row uses Telegram's own adapter and native settings-cell binding.
 */


@Suppress("unused")
val telegramMorpheSettingsPatch = patch(
    name = "Morphe Settings",
    description = "Adds the native Morphe Settings row and installs the Telegram 13.4.6 automation runtime.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency(), telegramMorpheBackgroundAutomationPatch)

    execute {
        fun registerMorpheSettingsComponents() {
            document("AndroidManifest.xml").use { doc ->
                val applications = doc.getElementsByTagName("application")
                require(applications.length > 0) { "AndroidManifest.xml has no application element" }
                val application = applications.item(0) as Element
                val androidNs = "http://schemas.android.com/apk/res/android"
                val manifest = doc.documentElement
                fun ensurePermission(name: String) {
                    val permissions = doc.getElementsByTagName("uses-permission")
                    for (i in 0 until permissions.length) {
                        val permission = permissions.item(i) as? Element ?: continue
                        if (permission.getAttributeNS(androidNs, "name") == name) return
                    }
                    val permission = doc.createElement("uses-permission")
                    permission.setAttributeNS(androidNs, "android:name", name)
                    manifest.insertBefore(permission, application)
                }
                ensurePermission("android.permission.FOREGROUND_SERVICE")
                ensurePermission("android.permission.FOREGROUND_SERVICE_SPECIAL_USE")
                ensurePermission("android.permission.POST_NOTIFICATIONS")
                val activityName = "app.template.extension.telegram.MorpheSettingsActivity"
                var foundActivity = false
                val children = application.childNodes
                for (i in 0 until children.length) {
                    val element = children.item(i) as? Element ?: continue
                    if (element.tagName == "activity" && element.getAttributeNS(androidNs, "name") == activityName) {
                        element.setAttributeNS(androidNs, "android:exported", "false")
                        element.setAttributeNS(androidNs, "android:launchMode", "singleTop")
                        foundActivity = true
                        break
                    }
                }
                if (!foundActivity) {
                    val activity = doc.createElement("activity")
                    activity.setAttributeNS(androidNs, "android:name", activityName)
                    activity.setAttributeNS(androidNs, "android:exported", "false")
                    activity.setAttributeNS(androidNs, "android:launchMode", "singleTop")
                    application.appendChild(activity)
                }
                val serviceName = "app.template.extension.telegram.MorpheForwardingKeepAliveService"
                var keepAliveService: Element? = null
                val applicationChildren = application.childNodes
                for (i in 0 until applicationChildren.length) {
                    val element = applicationChildren.item(i) as? Element ?: continue
                    if (element.tagName == "service" && element.getAttributeNS(androidNs, "name") == serviceName) {
                        keepAliveService = element
                        break
                    }
                }
                val service = keepAliveService ?: doc.createElement("service").also {
                    it.setAttributeNS(androidNs, "android:name", serviceName)
                    application.appendChild(it)
                }
                service.setAttributeNS(androidNs, "android:enabled", "true")
                service.setAttributeNS(androidNs, "android:exported", "false")
                service.setAttributeNS(androidNs, "android:stopWithTask", "false")
                service.setAttributeNS(androidNs, "android:foregroundServiceType", "specialUse")
                var subtype: Element? = null
                val serviceChildren = service.childNodes
                for (i in 0 until serviceChildren.length) {
                    val element = serviceChildren.item(i) as? Element ?: continue
                    if (element.tagName == "property" && element.getAttributeNS(androidNs, "name") == "android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE") {
                        subtype = element
                        break
                    }
                }
                val property = subtype ?: doc.createElement("property").also { service.appendChild(it) }
                property.setAttributeNS(androidNs, "android:name", "android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE")
                property.setAttributeNS(androidNs, "android:value", "User-enabled Telegram message forwarding automation")
            }
        }

        // Register components only when this user-selected patch is applied.
        // This avoids a separately default-disabled manifest dependency being skipped.
        registerMorpheSettingsComponents()

        /**
         * Telegram 13.4.6 uses ProfileActivity.p4() for native Settings row IDs,
         * I2() for clicks, and xo8/ip8 for native row type/binding.
         */
        fun patchTelegram1346NativeProfileSettingsMenu(androidProfile: Boolean) {
            val profileType = "Lorg/telegram/ui/ProfileActivity;"
            val adapterType = if (androidProfile) "Lxo8;" else "Lip8;"
            val holderType = if (androidProfile) "La59;" else "Lj59;"
            val rowCellType = if (androidProfile) "Lbgb;" else "Lahb;"
            val builderFingerprint = requireNotNull(
                Telegram1346ProfileActivitySettingsBuilderFingerprint.methodOrNull
            ) { "Missing Telegram 13.4.6 ProfileActivity.p4() Settings row builder" }
            val clickFingerprint = requireNotNull(
                Telegram1346ProfileActivitySettingsClickFingerprint.methodOrNull
            ) { "Missing Telegram 13.4.6 ProfileActivity.I2() Settings click dispatcher" }
            val rowTypeFingerprint = requireNotNull(
                (if (androidProfile) Telegram1346ProfileSettingsRowTypeAndroidFingerprint
                else Telegram1346ProfileSettingsRowTypeWebFingerprint).methodOrNull
            ) { "Missing Telegram 13.4.6 native Settings adapter row-type method" }
            val rowBindFingerprint = requireNotNull(
                (if (androidProfile) Telegram1346ProfileSettingsRowBindAndroidFingerprint
                else Telegram1346ProfileSettingsRowBindWebFingerprint).methodOrNull
            ) { "Missing Telegram 13.4.6 native Settings adapter row binder" }

            require(builderFingerprint.definingClass == profileType &&
                builderFingerprint.name == "p4" &&
                builderFingerprint.returnType == "V" &&
                builderFingerprint.parameterTypes.isEmpty()) {
                "Telegram 13.4.6 ProfileActivity Settings builder signature changed"
            }
            require(clickFingerprint.definingClass == profileType &&
                clickFingerprint.name == "I2" &&
                clickFingerprint.parameterTypes.map { it.toString() } ==
                    listOf("Landroid/content/Context;", "J", "Landroid/view/View;", "I", "F", "F")) {
                "Telegram 13.4.6 ProfileActivity Settings click signature changed"
            }
            require(rowTypeFingerprint.definingClass == adapterType &&
                rowTypeFingerprint.name == "d" &&
                rowTypeFingerprint.parameterTypes.map { it.toString() } == listOf("I") &&
                rowTypeFingerprint.returnType == "I") {
                "Telegram 13.4.6 native Settings adapter row-type signature changed"
            }
            require(rowBindFingerprint.definingClass == adapterType &&
                rowBindFingerprint.name == "t" &&
                rowBindFingerprint.parameterTypes.map { it.toString() } == listOf(holderType, "I") &&
                rowBindFingerprint.returnType == "V") {
                "Telegram 13.4.6 native Settings adapter binder signature changed"
            }

            var profilePatched = false
            classDefForEach { classDef ->
                if (classDef.type != profileType) return@classDefForEach
                require(classDef.superclass == "Lorg/telegram/ui/ActionBar/e;") {
                    "Telegram 13.4.6 ProfileActivity no longer extends ActionBar.BaseFragment"
                }
                val mutableProfile = mutableClassDefBy(classDef)
                val builder = mutableProfile.methods.singleOrNull {
                    it.name == "p4" && it.parameterTypes.isEmpty() && it.returnType == "V"
                } ?: error("Could not mutate Telegram 13.4.6 ProfileActivity.p4()")
                val click = mutableProfile.methods.singleOrNull {
                    it.name == "I2" &&
                        it.parameterTypes.map { parameter -> parameter.toString() } ==
                            listOf("Landroid/content/Context;", "J", "Landroid/view/View;", "I", "F", "F") &&
                        it.returnType == "V"
                } ?: error("Could not mutate Telegram 13.4.6 ProfileActivity.I2()")

                val builderInstructions = requireNotNull(builder.instructionsOrNull) {
                    "Telegram 13.4.6 ProfileActivity.p4() has no implementation"
                }
                require(builder.implementation!!.registerCount == 19 &&
                    builderInstructions.count { it.opcode == Opcode.RETURN_VOID } == 1 &&
                    builderInstructions.lastOrNull()?.opcode == Opcode.RETURN_VOID) {
                    "Telegram 13.4.6 ProfileActivity.p4() control-flow/register layout changed"
                }

                val resetIndex = builderInstructions.indexOfFirst { instruction ->
                    instruction.opcode == Opcode.CONST_4 &&
                        (instruction as? OneRegisterInstruction)?.registerA == 3 &&
                        (instruction as? NarrowLiteralInstruction)?.narrowLiteral == -1
                }
                require(resetIndex >= 0) {
                    "Telegram 13.4.6 ProfileActivity.p4() no longer initializes row IDs with v3 = -1"
                }
                val morpheAnchorIndices = builderInstructions.mapIndexedNotNull { index, instruction ->
                    val reference = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                    val registers = instruction as? TwoRegisterInstruction
                    index.takeIf {
                        instruction.opcode == Opcode.IPUT &&
                            reference?.definingClass == profileType &&
                            reference.name == "m3" && reference.type == "I" &&
                            registers?.registerA == 6 && registers.registerB == 0
                    }
                }
                require(morpheAnchorIndices.size == 1) {
                    "Telegram 13.4.6 Settings row insertion anchor m3:I changed: ${morpheAnchorIndices.size} matches"
                }
                val anchorIndex = morpheAnchorIndices.single()
                val anchorRegisters = builderInstructions[anchorIndex] as? TwoRegisterInstruction
                require(anchorRegisters?.registerA == 6 && anchorRegisters.registerB == 0) {
                    "Telegram 13.4.6 Settings m3 row index is no longer held in v6"
                }
                val priorCountWrite = builderInstructions.take(anchorIndex).mapIndexedNotNull { index, instruction ->
                    val reference = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                    index.takeIf {
                        instruction.opcode == Opcode.IPUT &&
                            reference?.definingClass == profileType &&
                            reference.name == "O2" && reference.type == "I"
                    }
                }.lastOrNull() ?: error("Telegram 13.4.6 Settings row count O2:I write was not found")
                val countRegisters = builderInstructions[priorCountWrite] as? TwoRegisterInstruction
                require(countRegisters?.registerA == 4 && countRegisters.registerB == 0) {
                    "Telegram 13.4.6 Settings row count is no longer held in v4"
                }

                // Insert Morphe immediately before the existing m3 row. Capture its
                // old index, shift m3, and increment O2 so every later native row ID
                // is shifted consistently rather than colliding with the new row.
                builder.addInstructions(anchorIndex + 1, """
                    add-int/lit8 v4, v4, 0x1
                    iput v4, v0, Lorg/telegram/ui/ProfileActivity;->O2:I
                """.trimIndent())
                builder.addInstructions(anchorIndex, """
                    invoke-static {v0, v6}, Lapp/template/extension/telegram/MorpheSettingsEntry;->setNativeProfileSettingsRowIndex(Ljava/lang/Object;I)V
                    add-int/lit8 v6, v6, 0x1
                """.trimIndent())
                builder.addInstructions(resetIndex + 1, """
                    invoke-static {v0, v3}, Lapp/template/extension/telegram/MorpheSettingsEntry;->setNativeProfileSettingsRowIndex(Ljava/lang/Object;I)V
                """.trimIndent())

                val clickInstructions = requireNotNull(click.instructionsOrNull) {
                    "Telegram 13.4.6 ProfileActivity.I2() has no implementation"
                }
                require(click.implementation!!.registerCount == 21 &&
                    clickInstructions.any { instruction ->
                        instruction.opcode == Opcode.MOVE_FROM16 &&
                            (instruction as? TwoRegisterInstruction)?.registerA == 1 &&
                            (instruction as? TwoRegisterInstruction)?.registerB == 18
                    }) {
                    "Telegram 13.4.6 ProfileActivity.I2() click-position register layout changed"
                }
                val parentGetterIndex = clickInstructions.indexOfFirst { instruction ->
                    val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.name == "getParentActivity" &&
                        reference.returnType == "Landroid/app/Activity;" &&
                        reference.parameterTypes.isEmpty()
                }
                require(parentGetterIndex >= 0) {
                    "Telegram 13.4.6 ProfileActivity.I2() no longer obtains the parent Activity"
                }
                val parentNullCheck = (parentGetterIndex + 1 until clickInstructions.size).firstOrNull { index ->
                    val instruction = clickInstructions[index]
                    instruction.opcode == Opcode.IF_EQZ &&
                        (instruction as? OneRegisterInstruction)?.registerA == 4
                } ?: error("Telegram 13.4.6 ProfileActivity.I2() parent Activity null guard changed")
                click.addInstructions(parentNullCheck + 1, """
                    invoke-static {p0}, Lapp/template/extension/telegram/MorpheSettingsEntry;->nativeProfileSettingsRowIndex(Ljava/lang/Object;)I
                    move-result v5
                    if-ne v1, v5, :morphe_profile_settings_click_continue_1346
                    invoke-static {v4}, Lapp/template/extension/telegram/MorpheSettingsEntry;->openFromNative(Landroid/app/Activity;)V
                    return-void
                    :morphe_profile_settings_click_continue_1346
                """.trimIndent())
                profilePatched = true
            }
            require(profilePatched) { "Telegram 13.4.6 ProfileActivity Settings builder/click dispatcher was not patched" }

            var adapterPatched = false
            classDefForEach { classDef ->
                if (classDef.type != adapterType) return@classDefForEach
                val adapter = mutableClassDefBy(classDef)
                val rowTypeMethod = adapter.methods.singleOrNull {
                    it.name == "d" &&
                        it.parameterTypes.map { parameter -> parameter.toString() } == listOf("I") &&
                        it.returnType == "I"
                } ?: error("Could not mutate Telegram 13.4.6 $adapterType row-type method d(I)I")
                val binder = adapter.methods.singleOrNull {
                    it.name == "t" &&
                        it.parameterTypes.map { parameter -> parameter.toString() } == listOf(holderType, "I") &&
                        it.returnType == "V"
                } ?: error("Could not mutate Telegram 13.4.6 $adapterType row binder t()")
                val rowTypeInstructions = requireNotNull(rowTypeMethod.instructionsOrNull)
                val binderInstructions = requireNotNull(binder.instructionsOrNull)
                require(rowTypeMethod.implementation!!.registerCount == 3 &&
                    binder.implementation!!.registerCount == 31) {
                    "Telegram 13.4.6 $adapterType row-type/binder register layout changed"
                }

                // The adapter binder receives the row position as its final int parameter.
                // Resolve the low register Telegram copies that parameter into instead of
                // assuming it is v8; the injected if-ne instruction requires a 4-bit register.
                val binderPositionParameter = binder.implementation!!.registerCount - 1
                val binderPositionCopies = binderInstructions.mapIndexedNotNull { index, instruction ->
                    val registers = instruction as? TwoRegisterInstruction
                    index.takeIf {
                        instruction.opcode in setOf(Opcode.MOVE, Opcode.MOVE_FROM16) &&
                            registers?.registerB == binderPositionParameter
                    }
                }
                require(binderPositionCopies.size == 1) {
                    "Telegram 13.4.6 $adapterType binder position parameter v$binderPositionParameter " +
                        "must have exactly one low-register copy; found ${binderPositionCopies.size}"
                }
                val binderPositionRegister = (binderInstructions[binderPositionCopies.single()] as TwoRegisterInstruction).registerA
                require(binderPositionRegister in 0..15) {
                    "Telegram 13.4.6 $adapterType binder position register v$binderPositionRegister cannot be encoded by if-ne"
                }

                fun profileAdapterFieldRead(instructions: List<com.android.tools.smali.dexlib2.iface.instruction.Instruction>): Int {
                    val matches = instructions.mapIndexedNotNull { index, instruction ->
                        val reference = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                        index.takeIf {
                            instruction.opcode == Opcode.IGET_OBJECT &&
                                reference?.definingClass == adapterType &&
                                reference.name == "f" &&
                                reference.type == profileType
                        }
                    }
                    require(matches.size == 1) {
                        "Telegram 13.4.6 $adapterType ProfileActivity adapter field read changed: ${matches.size} matches"
                    }
                    return matches.single()
                }

                val rowTypeProfileRead = profileAdapterFieldRead(rowTypeInstructions)
                val rowTypeProfileRegister = (rowTypeInstructions[rowTypeProfileRead] as? TwoRegisterInstruction)?.registerA
                    ?: error("Telegram 13.4.6 $adapterType row-type ProfileActivity field destination changed")
                rowTypeMethod.addInstructions(rowTypeProfileRead + 1, """
                    invoke-static {v$rowTypeProfileRegister}, Lapp/template/extension/telegram/MorpheSettingsEntry;->nativeProfileSettingsRowIndex(Ljava/lang/Object;)I
                    move-result v0
                    if-ne p1, v0, :morphe_profile_settings_type_continue_1346
                    const/4 p0, 0x4
                    return p0
                    :morphe_profile_settings_type_continue_1346
                """.trimIndent())

                val binderProfileRead = profileAdapterFieldRead(binderInstructions)
                val binderProfileRegister = (binderInstructions[binderProfileRead] as? TwoRegisterInstruction)?.registerA
                    ?: error("Telegram 13.4.6 $adapterType binder ProfileActivity field destination changed")
                binder.addInstructions(binderProfileRead + 1, """
                    invoke-static {v$binderProfileRegister}, Lapp/template/extension/telegram/MorpheSettingsEntry;->nativeProfileSettingsRowIndex(Ljava/lang/Object;)I
                    move-result v2
                    if-ne v$binderPositionRegister, v2, :morphe_profile_settings_bind_continue_1346
                    iget-object v0, p1, $holderType->a:Landroid/view/View;
                    check-cast v0, $rowCellType
                    invoke-static {}, Lapp/template/extension/telegram/MorpheSettingsEntry;->nativeSettingsIconResourceId()I
                    move-result v2
                    invoke-static {}, Lapp/template/extension/telegram/MorpheSettingsEntry;->nativeSettingsTitle()Ljava/lang/String;
                    move-result-object v3
                    const/4 v4, 0x1
                    invoke-virtual {v0, v2, v3, v4}, $rowCellType->o(ILjava/lang/CharSequence;Z)V
                    return-void
                    :morphe_profile_settings_bind_continue_1346
                """.trimIndent())
                adapterPatched = true
            }
            require(adapterPatched) { "Telegram 13.4.6 native Settings adapter $adapterType was not patched" }

            val expectedRowClass = if (androidProfile) "Lm62;" else "Ln62;"
            var rowClassVerified = false
            classDefForEach { classDef ->
                if (classDef.type == expectedRowClass && classDef.superclass == rowCellType) {
                    rowClassVerified = true
                }
            }
            require(rowClassVerified) {
                "Telegram 13.4.6 native Settings row view type 4 no longer extends $rowCellType"
            }
        
        }

        val current1346AndroidProfile = Telegram1346ProfileActivityCreateViewAndroidFingerprint.methodOrNull
        val current1346WebProfile = Telegram1346ProfileActivityCreateViewWebFingerprint.methodOrNull
        require((current1346AndroidProfile != null).xor(current1346WebProfile != null)) {
            "Expected exactly one Telegram 13.4.6 ProfileActivity.createView(Context) fingerprint; " +
                "Android=${current1346AndroidProfile != null}, Web=${current1346WebProfile != null}"
        }
        val current1346Profile = current1346AndroidProfile ?: current1346WebProfile!!

        fun injectStartup(
            startupClass: String,
            startupName: String,
            runtimeInstallInstructions: String,
            expectedReturnCount: Int,
            expectedProfileId: Int? = null
        ) {
            var startupFound = false
            classDefForEach { classDef ->
                if (classDef.type != startupClass) return@classDefForEach
                startupFound = true
                val startupMethod = mutableClassDefBy(classDef).methods.firstOrNull {
                    it.name == startupName && it.parameterTypes.isEmpty() && it.returnType == "V"
                } ?: error("Could not resolve editable startup method $startupClass->$startupName()V")
                val startupInstructions = requireNotNull(startupMethod.instructionsOrNull) {
                    "Startup method $startupClass->$startupName()V has no implementation"
                }
                val returnIndexes = startupInstructions.mapIndexedNotNull { index, instruction ->
                    index.takeIf { instruction.opcode == Opcode.RETURN_VOID }
                }
                if (expectedReturnCount > 0) {
                    require(returnIndexes.size == expectedReturnCount) {
                        "Unexpected startup control flow for $startupClass->$startupName()V: expected $expectedReturnCount RETURN_VOID sites, found ${returnIndexes.size}"
                    }
                } else {
                    require(returnIndexes.isNotEmpty()) {
                        "Startup method $startupClass->$startupName()V has no RETURN_VOID exit"
                    }
                }
                require(startupMethod.implementation!!.registerCount > 0) {
                    "Startup method $startupClass->$startupName()V has no register available for the profile argument"
                }
                if (runtimeInstallInstructions.contains("install(ILjava/lang/Object;)V")) {
                    require(startupMethod.implementation!!.registerCount > 1 && startupMethod.accessFlags and 0x8 == 0) {
                        "Startup method $startupClass->$startupName()V cannot pass its Application instance to MorpheForwardingRuntime"
                    }
                }
                // The 13.4.6 Application.onCreate method has a widget-process early return followed by the main-app startup path.
                // Install only before the final/main-process return.
                startupMethod.addInstructions(returnIndexes.last(), runtimeInstallInstructions)

                // Validate the emitted DEX, not only the source string. R8 Application.onCreate
                // methods pass their actual Application instance to the runtime; const/4 cannot
                // encode positive profile IDs 8 and 9, so use const/16 for those profiles.
                if (expectedProfileId != null) {
                    val patchedInstructions = requireNotNull(startupMethod.instructionsOrNull) {
                        "Startup method $startupClass->$startupName()V lost its instructions after injection"
                    }
                    val passesApplicationInstance = runtimeInstallInstructions.contains("install(ILjava/lang/Object;)V")
                    val expectedInstallParameters = if (passesApplicationInstance) {
                        listOf("I", "Ljava/lang/Object;")
                    } else {
                        listOf("I")
                    }
                    val installIndexes = patchedInstructions.mapIndexedNotNull { index, instruction ->
                        val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                        index.takeIf {
                            reference?.definingClass == "Lapp/template/extension/telegram/MorpheForwardingRuntime;" &&
                                reference.name == "install" && reference.returnType == "V" &&
                                reference.parameterTypes == expectedInstallParameters
                        }
                    }
                    require(installIndexes.size == 1) {
                        "Expected exactly one MorpheForwardingRuntime.install$expectedInstallParameters call in $startupClass->$startupName()V; found $installIndexes"
                    }
                    val installIndex = installIndexes.single()
                    require(installIndex > if (passesApplicationInstance) 1 else 0) {
                        "Morphe startup install call has no profile constant/context setup"
                    }
                    val invoke = patchedInstructions[installIndex]
                    val invokeRegisters = when (invoke) {
                        is FiveRegisterInstruction -> when (invoke.registerCount) {
                            1 -> listOf(invoke.registerC)
                            2 -> listOf(invoke.registerC, invoke.registerD)
                            3 -> listOf(invoke.registerC, invoke.registerD, invoke.registerE)
                            4 -> listOf(invoke.registerC, invoke.registerD, invoke.registerE, invoke.registerF)
                            5 -> listOf(invoke.registerC, invoke.registerD, invoke.registerE, invoke.registerF, invoke.registerG)
                            else -> emptyList()
                        }
                        is RegisterRangeInstruction -> (0 until invoke.registerCount)
                            .map { invoke.startRegister + it }
                        else -> emptyList()
                    }
                    val expectedRegisterCount = if (passesApplicationInstance) 2 else 1
                    require(invoke.opcode == Opcode.INVOKE_STATIC && invokeRegisters.size == expectedRegisterCount) {
                        "Morphe startup install must be invoke-static with $expectedRegisterCount register(s); found $invokeRegisters"
                    }
                    val profileRegister = invokeRegisters.first()
                    val constantIndex = installIndex - if (passesApplicationInstance) 2 else 1
                    val constant = patchedInstructions[constantIndex]
                    val constantRegister = constant as? OneRegisterInstruction
                    val constantLiteral = constant as? NarrowLiteralInstruction
                    require(
                        constant.opcode in setOf(Opcode.CONST_4, Opcode.CONST_16) &&
                            constantRegister?.registerA == profileRegister &&
                            constantLiteral?.narrowLiteral == expectedProfileId
                    ) {
                        "Invalid Morphe startup profile injection: expected const profile $expectedProfileId " +
                            "into v$profileRegister before install; found $constant"
                    }
                    if (passesApplicationInstance) {
                        val applicationRegister = invokeRegisters[1]
                        val move = patchedInstructions[installIndex - 1] as? com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
                        val expectedP0Register = startupMethod.implementation!!.registerCount - 1
                        require(
                            applicationRegister == 1 && move?.opcode == Opcode.MOVE_OBJECT_FROM16 &&
                                move.registerA == applicationRegister && move.registerB == expectedP0Register &&
                                startupMethod.accessFlags and 0x8 == 0
                        ) {
                            "Morphe startup must pass Application instance p0 through v1 to install(ILjava/lang/Object;); " +
                                "registers=${invokeRegisters}, move=${move}, p0=v${expectedP0Register}"
                        }
                    }
                }
            }
            require(startupFound) { "Could not find Telegram Application startup class $startupClass" }
        }


        requireNotNull(current1346Profile) {
            "Could not resolve Telegram 13.4.6 ProfileActivity.createView(Context)"
        }

                val androidProfile = Telegram1346NotificationCenterAndroidGetInstanceFingerprint.methodOrNull != null
                val webProfile = Telegram1346NotificationCenterWebGetInstanceFingerprint.methodOrNull != null
                require(androidProfile.xor(webProfile)) {
                    "Could not uniquely identify Telegram Android vs Web 13.4.6 native Settings/runtime profile"
                }

                patchTelegram1346NativeProfileSettingsMenu(androidProfile)

                requireNotNull(Telegram1346ApplicationOnCreateFingerprint.methodOrNull) {
                    "Missing Telegram 13.4.6 Application.onCreate()V"
                }
                val profileUserIdFieldMethod = requireNotNull(
                    Telegram1346ProfileActivityUserIdFieldFingerprint.methodOrNull
                ) { "Missing Telegram 13.4.6 ProfileActivity.e1 user-id field read" }
                require(profileUserIdFieldMethod.definingClass == current1346Profile.definingClass &&
                    profileUserIdFieldMethod.name == current1346Profile.name &&
                    profileUserIdFieldMethod.parameterTypes.map { it.toString() } == current1346Profile.parameterTypes.map { it.toString() } &&
                    profileUserIdFieldMethod.returnType == current1346Profile.returnType) {
                    "Telegram 13.4.6 ProfileActivity.e1 field fingerprint resolved outside createView(Context)"
                }
                val userConfigFieldFingerprint = if (androidProfile) {
                    Telegram1346ProfileActivityCreateViewAndroidFingerprint
                } else Telegram1346ProfileActivityCreateViewWebFingerprint
                val userConfigFieldMethod = requireNotNull(userConfigFieldFingerprint.methodOrNull) {
                    "Missing Telegram 13.4.6 UserConfig.n client-id field read"
                }
                require(userConfigFieldMethod.definingClass == current1346Profile.definingClass &&
                    userConfigFieldMethod.name == current1346Profile.name &&
                    userConfigFieldMethod.parameterTypes.map { it.toString() } == current1346Profile.parameterTypes.map { it.toString() } &&
                    userConfigFieldMethod.returnType == current1346Profile.returnType) {
                    "Telegram 13.4.6 UserConfig.n field fingerprint resolved outside ProfileActivity.createView(Context)"
                }

                val runtimeMethods = if (androidProfile) listOfNotNull(
                    Telegram1346ProfileActivityCreateViewAndroidFingerprint.methodOrNull,
                    Telegram1346NotificationCenterAndroidGetInstanceFingerprint.methodOrNull,
                    Telegram1346NotificationCenterAndroidAddObserverFingerprint.methodOrNull,
                    Telegram1346NotificationCenterAndroidDelegateFingerprint.methodOrNull,
                    Telegram1346NotificationCenterAndroidPostFingerprint.methodOrNull,
                    Telegram1346MessageObjectAndroidCanForwardFingerprint.methodOrNull,
                    Telegram1346AccountInstanceAndroidFactoryFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidInstanceFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidForwardFingerprint.methodOrNull,
                    Telegram1346ForwardOptionsAndroidDefaultFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidCopyFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidCopySendFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidTextCopyFingerprint.methodOrNull,
                ) else listOfNotNull(
                    Telegram1346ProfileActivityCreateViewWebFingerprint.methodOrNull,
                    Telegram1346NotificationCenterWebGetInstanceFingerprint.methodOrNull,
                    Telegram1346NotificationCenterWebAddObserverFingerprint.methodOrNull,
                    Telegram1346NotificationCenterWebDelegateFingerprint.methodOrNull,
                    Telegram1346NotificationCenterWebPostFingerprint.methodOrNull,
                    Telegram1346MessageObjectWebCanForwardFingerprint.methodOrNull,
                    Telegram1346AccountInstanceWebFactoryFingerprint.methodOrNull,
                    Telegram1346SendHelperWebInstanceFingerprint.methodOrNull,
                    Telegram1346SendHelperWebForwardFingerprint.methodOrNull,
                    Telegram1346ForwardOptionsWebDefaultFingerprint.methodOrNull,
                    Telegram1346SendHelperWebCopyFingerprint.methodOrNull,
                    Telegram1346SendHelperWebCopySendFingerprint.methodOrNull,
                    Telegram1346SendHelperWebTextCopyFingerprint.methodOrNull,
                )
                require(runtimeMethods.size == 13) {
                    "A Telegram 13.4.6 Morphe runtime fingerprint did not resolve: ${runtimeMethods.size}/13"
                }

                val staticRuntimeMethods = if (androidProfile) listOfNotNull(
                    Telegram1346NotificationCenterAndroidGetInstanceFingerprint.methodOrNull,
                    Telegram1346AccountInstanceAndroidFactoryFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidInstanceFingerprint.methodOrNull,
                    Telegram1346ForwardOptionsAndroidDefaultFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidTextCopyFingerprint.methodOrNull,
                ) else listOfNotNull(
                    Telegram1346NotificationCenterWebGetInstanceFingerprint.methodOrNull,
                    Telegram1346AccountInstanceWebFactoryFingerprint.methodOrNull,
                    Telegram1346SendHelperWebInstanceFingerprint.methodOrNull,
                    Telegram1346ForwardOptionsWebDefaultFingerprint.methodOrNull,
                    Telegram1346SendHelperWebTextCopyFingerprint.methodOrNull,
                )
                require(staticRuntimeMethods.size == 5) {
                    "A Telegram 13.4.6 static runtime fingerprint did not resolve"
                }
                staticRuntimeMethods.forEach { method ->
                    require(method.accessFlags and 0x8 != 0) {
                        "Telegram 13.4.6 runtime factory ${method.definingClass}->${method.name} is not static"
                    }
                }

                val instanceRuntimeMethods = if (androidProfile) listOfNotNull(
                    Telegram1346NotificationCenterAndroidAddObserverFingerprint.methodOrNull,
                    Telegram1346NotificationCenterAndroidPostFingerprint.methodOrNull,
                    Telegram1346MessageObjectAndroidCanForwardFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidForwardFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidCopyFingerprint.methodOrNull,
                    Telegram1346SendHelperAndroidCopySendFingerprint.methodOrNull,
                ) else listOfNotNull(
                    Telegram1346NotificationCenterWebAddObserverFingerprint.methodOrNull,
                    Telegram1346NotificationCenterWebPostFingerprint.methodOrNull,
                    Telegram1346MessageObjectWebCanForwardFingerprint.methodOrNull,
                    Telegram1346SendHelperWebForwardFingerprint.methodOrNull,
                    Telegram1346SendHelperWebCopyFingerprint.methodOrNull,
                    Telegram1346SendHelperWebCopySendFingerprint.methodOrNull,
                )
                require(instanceRuntimeMethods.size == 6) {
                    "A Telegram 13.4.6 instance runtime fingerprint did not resolve"
                }
                instanceRuntimeMethods.forEach { method ->
                    require(method.accessFlags and 0x8 == 0) {
                        "Telegram 13.4.6 runtime method ${method.definingClass}->${method.name} unexpectedly static"
                    }
                }

                injectStartup("Lorg/telegram/messenger/a;", "onCreate", """
                    const/16 v0, 0x${if (androidProfile) "c" else "d"}
                    move-object/from16 v1, p0
                    invoke-static {v0, v1}, Lapp/template/extension/telegram/MorpheForwardingRuntime;->install(ILjava/lang/Object;)V
                """.trimIndent(), 2, if (androidProfile) 12 else 13)
            
    }
}
