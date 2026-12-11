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
import app.template.patches.telegram.Telegram1346NativeSettingsBuilderAndroidFingerprint
import app.template.patches.telegram.Telegram1346NativeSettingsBuilderWebFingerprint
import app.template.patches.telegram.Telegram1346NativeSettingsClickAndroidFingerprint
import app.template.patches.telegram.Telegram1346NativeSettingsClickWebFingerprint
import app.template.patches.telegram.Telegram1346NativeSettingsRowFactoryAndroidFingerprint
import app.template.patches.telegram.Telegram1346NativeSettingsRowFactoryWebFingerprint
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
 * Adds Morphe Settings to Telegram 13.4.6's native Settings list using Telegram's own row factory and click dispatcher.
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
        fun patchTelegram1346NativeSettingsMenu(androidProfile: Boolean) {
            val ownerType = if (androidProfile) "Lh7a;" else "Lg8a;"
            val itemType = if (androidProfile) "Lh3c;" else "Lg4c;"
            val factoryType = if (androidProfile) "Ld7a;" else "Lc8a;"
            val builderFingerprint = requireNotNull(
                (if (androidProfile) Telegram1346NativeSettingsBuilderAndroidFingerprint
                else Telegram1346NativeSettingsBuilderWebFingerprint).methodOrNull
            ) { "Missing Telegram 13.4.6 native Settings row builder $ownerType->b0(ArrayList;)V" }
            val clickFingerprint = requireNotNull(
                (if (androidProfile) Telegram1346NativeSettingsClickAndroidFingerprint
                else Telegram1346NativeSettingsClickWebFingerprint).methodOrNull
            ) { "Missing Telegram 13.4.6 native Settings click dispatcher $ownerType->i0($itemType)V" }
            val factoryFingerprint = requireNotNull(
                (if (androidProfile) Telegram1346NativeSettingsRowFactoryAndroidFingerprint
                else Telegram1346NativeSettingsRowFactoryWebFingerprint).methodOrNull
            ) { "Missing Telegram 13.4.6 native Settings row factory $factoryType->i(...)" }

            val factoryParameters = listOf(
                "I", "I", "I", "I",
                "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;"
            )
            require(builderFingerprint.definingClass == ownerType &&
                builderFingerprint.name == "b0" &&
                builderFingerprint.parameterTypes.map { it.toString() } == listOf("Ljava/util/ArrayList;") &&
                builderFingerprint.returnType == "V") {
                "Telegram 13.4.6 native Settings builder signature changed"
            }
            require(clickFingerprint.definingClass == ownerType &&
                clickFingerprint.name == "i0" &&
                clickFingerprint.parameterTypes.map { it.toString() } == listOf(itemType) &&
                clickFingerprint.returnType == "V") {
                "Telegram 13.4.6 native Settings click signature changed"
            }
            require(factoryFingerprint.definingClass == factoryType &&
                factoryFingerprint.name == "i" &&
                factoryFingerprint.parameterTypes.map { it.toString() } == factoryParameters &&
                factoryFingerprint.returnType == itemType) {
                "Telegram 13.4.6 native Settings row factory signature changed"
            }

            fun invokeRegisters(instruction: com.android.tools.smali.dexlib2.iface.instruction.Instruction): List<Int> =
                when (instruction) {
                    is FiveRegisterInstruction -> when (instruction.registerCount) {
                        1 -> listOf(instruction.registerC)
                        2 -> listOf(instruction.registerC, instruction.registerD)
                        3 -> listOf(instruction.registerC, instruction.registerD, instruction.registerE)
                        4 -> listOf(instruction.registerC, instruction.registerD, instruction.registerE, instruction.registerF)
                        5 -> listOf(instruction.registerC, instruction.registerD, instruction.registerE, instruction.registerF, instruction.registerG)
                        else -> emptyList()
                    }
                    is RegisterRangeInstruction -> (0 until instruction.registerCount)
                        .map { instruction.startRegister + it }
                    else -> emptyList()
                }

            var nativeSettingsPatched = false
            classDefForEach { classDef ->
                if (classDef.type != ownerType) return@classDefForEach
                require(classDef.superclass == "Lorg/telegram/ui/ActionBar/e;") {
                    "Telegram 13.4.6 native Settings owner $ownerType no longer extends BaseFragment"
                }
                val owner = mutableClassDefBy(classDef)
                val builder = owner.methods.singleOrNull {
                    it.name == "b0" &&
                        it.parameterTypes.map { parameter -> parameter.toString() } == listOf("Ljava/util/ArrayList;") &&
                        it.returnType == "V"
                } ?: error("Could not mutate Telegram 13.4.6 $ownerType.b0(ArrayList;)V")
                val click = owner.methods.singleOrNull {
                    it.name == "i0" &&
                        it.parameterTypes.map { parameter -> parameter.toString() } == listOf(itemType) &&
                        it.returnType == "V"
                } ?: error("Could not mutate Telegram 13.4.6 $ownerType.i0($itemType)V")
                val builderInstructions = requireNotNull(builder.instructionsOrNull) {
                    "Telegram 13.4.6 $ownerType.b0(ArrayList;)V has no implementation"
                }
                val clickInstructions = requireNotNull(click.instructionsOrNull) {
                    "Telegram 13.4.6 $ownerType.i0($itemType)V has no implementation"
                }
                require(builder.accessFlags and AccessFlags.STATIC.value == 0 &&
                    builder.implementation!!.registerCount >= 2 &&
                    click.accessFlags and AccessFlags.STATIC.value == 0 &&
                    click.implementation!!.registerCount >= 2) {
                    "Telegram 13.4.6 native Settings builder/click instance register layout changed"
                }

                val factoryCalls = builderInstructions.mapIndexedNotNull { index, instruction ->
                    val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                    val registers = invokeRegisters(instruction)
                    index.takeIf {
                        instruction.opcode in setOf(Opcode.INVOKE_STATIC, Opcode.INVOKE_STATIC_RANGE) &&
                            reference?.definingClass == factoryType &&
                            reference.name == "i" &&
                            reference.parameterTypes.map { it.toString() } == factoryParameters &&
                            reference.returnType == itemType &&
                            registers.size == 7
                    }?.let { it to registers }
                }
                require(factoryCalls.size == 23) {
                    "Telegram 13.4.6 $ownerType native Settings row-factory layout changed: expected 23 rows, found ${factoryCalls.size}"
                }

                // Identify Account (native row ID 1) from the first factory argument's
                // reaching constant, then append Morphe immediately before that row.
                val accountCalls = factoryCalls.filter { (callIndex, registers) ->
                    val idRegister = registers.first()
                    builderInstructions.take(callIndex).mapIndexedNotNull { index, instruction ->
                        val target = instruction as? OneRegisterInstruction
                        val literal = instruction as? NarrowLiteralInstruction
                        index.takeIf {
                            instruction.opcode in setOf(Opcode.CONST_4, Opcode.CONST_16, Opcode.CONST) &&
                                target?.registerA == idRegister &&
                                literal?.narrowLiteral == 1
                        }
                    }.lastOrNull() != null
                }
                require(accountCalls.size == 1) {
                    "Telegram 13.4.6 $ownerType Account row (native ID 1) is ambiguous: ${accountCalls.size} candidates"
                }
                val accountCallIndex = accountCalls.single().first
                val listRegister = builder.implementation!!.registerCount - 1
                require(builder.parameterTypes.size == 1 &&
                    builder.parameterTypes.single().toString() == "Ljava/util/ArrayList;") {
                    "Telegram 13.4.6 $ownerType native Settings list parameter changed"
                }
                // /range is required because the ArrayList parameter is in p1/v23.
                // A normal 35c invoke cannot encode this high register.
                builder.addInstructions(accountCallIndex, """
                    invoke-static/range {v$listRegister .. v$listRegister}, Lapp/template/extension/telegram/MorpheSettingsEntry;->appendNativeSettingsRow(Ljava/util/ArrayList;)V
                """.trimIndent())

                val factoryInstructions = requireNotNull(factoryFingerprint.instructionsOrNull) {
                    "Telegram 13.4.6 $factoryType native row factory has no implementation"
                }
                val idField = factoryInstructions.firstNotNullOfOrNull { instruction ->
                    val reference = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                    reference?.takeIf {
                        instruction.opcode == Opcode.IPUT &&
                            it.definingClass == itemType && it.type == "I"
                    }
                } ?: error("Telegram 13.4.6 $factoryType row factory no longer writes the native item ID")
                require(idField.name == "d") {
                    "Telegram 13.4.6 native Settings item ID field changed from d:I to ${idField.name}:${idField.type}"
                }

                val clickParameterRegister = click.implementation!!.registerCount - 1
                val clickThisRegister = click.implementation!!.registerCount - 2
                val idReads = clickInstructions.mapIndexedNotNull { index, instruction ->
                    val reference = (instruction as? ReferenceInstruction)?.reference as? FieldReference
                    val registers = instruction as? TwoRegisterInstruction
                    index.takeIf {
                        instruction.opcode == Opcode.IGET &&
                            reference?.definingClass == itemType &&
                            reference.name == idField.name &&
                            reference.type == "I" &&
                            registers?.registerA == clickParameterRegister &&
                            registers.registerB == clickParameterRegister
                    }
                }
                require(idReads.size == 1) {
                    "Telegram 13.4.6 $ownerType click handler must read the native row ID once from p1; found ${idReads.size}"
                }
                val parentGetterExists = clickInstructions.any { instruction ->
                    val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                    reference?.name == "getParentActivity" &&
                        reference.returnType == "Landroid/app/Activity;" &&
                        reference.parameterTypes.isEmpty()
                }
                require(parentGetterExists) {
                    "Telegram 13.4.6 $ownerType click handler no longer exposes the host Activity"
                }
                click.addInstructions(idReads.single() + 1, """
                    const v0, 0x4d505253
                    if-ne v$clickParameterRegister, v0, :morphe_native_settings_click_continue_1346
                    invoke-virtual {v$clickThisRegister}, Lorg/telegram/ui/ActionBar/e;->getParentActivity()Landroid/app/Activity;
                    move-result-object v0
                    invoke-static {v0}, Lapp/template/extension/telegram/MorpheSettingsEntry;->openFromNative(Landroid/app/Activity;)V
                    return-void
                    :morphe_native_settings_click_continue_1346
                """.trimIndent())
                nativeSettingsPatched = true
            }
            require(nativeSettingsPatched) {
                "Telegram 13.4.6 native Settings list builder/click dispatcher was not patched"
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

                patchTelegram1346NativeSettingsMenu(androidProfile)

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
