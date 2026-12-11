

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
