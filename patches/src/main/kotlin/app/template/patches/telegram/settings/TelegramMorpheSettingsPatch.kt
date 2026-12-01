package app.template.patches.telegram.settings

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.Telegram1340ApplicationOnCreateFingerprint
import app.template.patches.telegram.Telegram1340MorpheSettingsRowsNormalFingerprint
import app.template.patches.telegram.Telegram1340MorpheSettingsRowsWebFingerprint
import app.template.patches.telegram.TelegramR8ApplicationOnCreateNormalFingerprint
import app.template.patches.telegram.TelegramR8ApplicationOnCreateWebFingerprint
import app.template.patches.telegram.TelegramR8MorpheSettingsRowsNormalFingerprint
import app.template.patches.telegram.TelegramR8MorpheSettingsRowsWebFingerprint
import app.template.patches.telegram.Telegram1340AccountInstanceAndroidFactoryFingerprint
import app.template.patches.telegram.Telegram1340AccountInstanceWebFactoryFingerprint
import app.template.patches.telegram.Telegram1340MessageNotificationAndroidFingerprint
import app.template.patches.telegram.Telegram1340MessageNotificationWebFingerprint
import app.template.patches.telegram.Telegram1340MessageObjectAndroidCanForwardFingerprint
import app.template.patches.telegram.Telegram1340MessageObjectWebCanForwardFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterAndroidAddObserverFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterAndroidDelegateFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterAndroidGetInstanceFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterAndroidPostFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterWebAddObserverFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterWebDelegateFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterWebGetInstanceFingerprint
import app.template.patches.telegram.Telegram1340NotificationCenterWebPostFingerprint
import app.template.patches.telegram.Telegram1340ForwardOptionsAndroidDefaultFingerprint
import app.template.patches.telegram.Telegram1340ForwardOptionsWebDefaultFingerprint
import app.template.patches.telegram.Telegram1340SendHelperAndroidCopyFingerprint
import app.template.patches.telegram.Telegram1340SendHelperAndroidCopySendFingerprint
import app.template.patches.telegram.Telegram1340SendHelperAndroidForwardFingerprint
import app.template.patches.telegram.Telegram1340SendHelperAndroidInstanceFingerprint
import app.template.patches.telegram.Telegram1340SendHelperAndroidTextCopyFingerprint
import app.template.patches.telegram.Telegram1340SendHelperWebCopyFingerprint
import app.template.patches.telegram.Telegram1340SendHelperWebCopySendFingerprint
import app.template.patches.telegram.Telegram1340SendHelperWebForwardFingerprint
import app.template.patches.telegram.Telegram1340SendHelperWebInstanceFingerprint
import app.template.patches.telegram.Telegram1340SendHelperWebTextCopyFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency
import com.android.tools.smali.dexlib2.Opcode
import org.w3c.dom.Element

// Pre-R8 / earlier named ApplicationLoader startup remains a separate fallback.
private val postInitApplicationFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/ApplicationLoader;",
    name = "postInitApplication",
    returnType = "V",
    parameters = emptyList(),
)

// Older named-class row builders retained independently of the 13.3.1 R8 v41/y41
// and 13.4.0 instance-method d0a/b1a fingerprints.
private val telegramSettingsRowsLegacyFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/p91;", name = "b0", returnType = "V",
    parameters = listOf("Lorg/telegram/ui/p91;", "Ljava/util/ArrayList;"),
)
private val telegramWebSettingsRowsLegacyFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/t91;", name = "b0", returnType = "V",
    parameters = listOf("Lorg/telegram/ui/t91;", "Ljava/util/ArrayList;"),
)

private val morpheSettingsActivityManifestPatch = resourcePatch(
    name = "Register Morphe Settings Activity",
    description = "Registers the in-app Morphe settings Activity in the target Telegram manifest.",
) {
    execute {
        document("AndroidManifest.xml").use { doc ->
            val applications = doc.getElementsByTagName("application")
            require(applications.length > 0) { "AndroidManifest.xml has no application element" }
            val application = applications.item(0) as Element
            val androidNs = "http://schemas.android.com/apk/res/android"
            val activityName = "app.template.extension.telegram.MorpheSettingsActivity"
            var found = false
            val children = application.childNodes
            for (i in 0 until children.length) {
                val element = children.item(i) as? Element ?: continue
                if (element.tagName == "activity" &&
                    element.getAttributeNS(androidNs, "name") == activityName) {
                    element.setAttributeNS(androidNs, "android:exported", "false")
                    element.setAttributeNS(androidNs, "android:launchMode", "singleTop")
                    found = true
                    break
                }
            }
            if (!found) {
                val activity = doc.createElement("activity")
                activity.setAttributeNS(androidNs, "android:name", activityName)
                activity.setAttributeNS(androidNs, "android:exported", "false")
                activity.setAttributeNS(androidNs, "android:launchMode", "singleTop")
                application.appendChild(activity)
            }
        }
    }
}

private fun settingsRowInstructions(
    componentDescriptor: String,
    factoryMethod: String,
    contextField: String?,
): String {
    val contextLoad = if (contextField == null) {
        "const/4 v4, 0x0"
    } else {
        "sget-object v4, $contextField:Landroid/content/Context;"
    }
    return """
        # p0 is the Fragment (or the explicit Fragment parameter in legacy static helpers).
        # p1 is the existing row ArrayList. Never reuse the builder's stale v0 as context.
        move-object/from16 v0, p0
        move-object/from16 v1, p1
        $contextLoad
        invoke-static {v0, v4}, Lapp/template/extension/telegram/MorpheSettingsEntry;->createSettingsRow(Ljava/lang/Object;Landroid/content/Context;)Landroid/view/View;
        move-result-object v0
        invoke-static {v0}, $componentDescriptor->$factoryMethod(Landroid/view/View;)$componentDescriptor
        move-result-object v2
        invoke-virtual {v1, v2}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    """.trimIndent()
}

/**
 * Patch every exit because each early/normal branch returns its own row list.
 * Current 13.4.0 instance builders have three exits; the retained legacy builders
 * have two. Insert in reverse index order so earlier instruction indices stay stable.
 */
@Suppress("unused")
val telegramMorpheSettingsPatch = bytecodePatch(
    name = "Morphe Settings",
    description = "Adds the Morphe Settings entry while preserving the legacy startup hooks.",
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    // Morphe COPY uses Telegram's native copy/drop-author send path. It must receive
    // the same narrow noforwards bypass implementation as the standalone patch.
    dependsOn(telegramSpoofDependency(), morpheSettingsActivityManifestPatch)

    execute {
        /** Resolve the editable method through the patcher's mutable class API. */
        fun patchSettingsBuilder(
            targetClass: String,
            targetMethod: String,
            expectedParameters: List<String>,
            componentDescriptor: String,
            factoryMethod: String,
            contextField: String?,
            minRegisters: Int,
            expectedReturnCount: Int,
        ) {
            var targetFound = false
            classDefForEach { classDef ->
                if (classDef.type != targetClass) return@classDefForEach
                targetFound = true
                val mutableMethod = mutableClassDefBy(classDef).methods.firstOrNull { method ->
                    method.name == targetMethod &&
                        method.parameterTypes.map { it.toString() } == expectedParameters &&
                        method.returnType == "V"
                } ?: error("Could not resolve editable settings builder $targetClass->$targetMethod")

                val implementation = requireNotNull(mutableMethod.instructionsOrNull) {
                    "Settings builder $targetClass->$targetMethod has no implementation"
                }
                val returnIndexes = implementation.mapIndexedNotNull { index, instruction ->
                    index.takeIf { instruction.opcode == Opcode.RETURN_VOID }
                }
                if (expectedReturnCount > 0) {
                    require(returnIndexes.size == expectedReturnCount) {
                        "Unexpected $targetClass->$targetMethod control flow: expected $expectedReturnCount RETURN_VOID sites, found ${returnIndexes.size}"
                    }
                } else {
                    require(returnIndexes.isNotEmpty()) {
                        "Settings builder $targetClass->$targetMethod has no RETURN_VOID exit"
                    }
                }
                require(mutableMethod.implementation!!.registerCount >= minRegisters) {
                    "Unexpected $targetClass->$targetMethod register layout: expected at least $minRegisters registers, found ${mutableMethod.implementation!!.registerCount}"
                }
                val instructions = settingsRowInstructions(componentDescriptor, factoryMethod, contextField)
                returnIndexes.asReversed().forEach { index -> mutableMethod.addInstructions(index, instructions) }
            }
            require(targetFound) { "Could not find Settings builder class $targetClass in the target APK" }
        }

        val currentAndroid = Telegram1340MorpheSettingsRowsNormalFingerprint.methodOrNull
        val currentWeb = Telegram1340MorpheSettingsRowsWebFingerprint.methodOrNull
        val legacyR8Android = TelegramR8MorpheSettingsRowsNormalFingerprint.methodOrNull
        val legacyR8Web = TelegramR8MorpheSettingsRowsWebFingerprint.methodOrNull
        val legacyAndroid = telegramSettingsRowsLegacyFingerprint.methodOrNull
        val legacyWeb = telegramWebSettingsRowsLegacyFingerprint.methodOrNull

        require(listOf(currentAndroid, currentWeb, legacyR8Android, legacyR8Web, legacyAndroid, legacyWeb).count { it != null } == 1) {
            "Could not uniquely resolve the Telegram Android/Web Morphe Settings row builder"
        }

        when {
            currentAndroid != null -> patchSettingsBuilder(
                "Ld0a;", "a0", listOf("Ljava/util/ArrayList;"), "Lnvb;", "m", null, 24, 0,
            )
            currentWeb != null -> patchSettingsBuilder(
                "Lb1a;", "b0", listOf("Ljava/util/ArrayList;"), "Lkwb;", "m", null, 24, 0,
            )
            legacyR8Android != null -> patchSettingsBuilder(
                "Lorg/telegram/ui/v41;", "f0",
                listOf("Lorg/telegram/ui/v41;", "Ljava/util/ArrayList;"),
                "Lorg/telegram/ui/Components/k51;", "m", "Lorg/telegram/messenger/t0;->b", 24, 2,
            )
            legacyR8Web != null -> patchSettingsBuilder(
                "Lorg/telegram/ui/y41;", "f0",
                listOf("Lorg/telegram/ui/y41;", "Ljava/util/ArrayList;"),
                "Lorg/telegram/ui/Components/j51;", "m", "Lorg/telegram/messenger/s0;->b", 24, 2,
            )
            legacyAndroid != null -> patchSettingsBuilder(
                "Lorg/telegram/ui/p91;", "b0",
                listOf("Lorg/telegram/ui/p91;", "Ljava/util/ArrayList;"),
                "Lorg/telegram/ui/Components/r71;", "l", "Lorg/telegram/messenger/ApplicationLoader;->applicationContext", 22, 2,
            )
            legacyWeb != null -> patchSettingsBuilder(
                "Lorg/telegram/ui/t91;", "b0",
                listOf("Lorg/telegram/ui/t91;", "Ljava/util/ArrayList;"),
                "Lorg/telegram/ui/Components/g71;", "l", "Lorg/telegram/messenger/ApplicationLoader;->applicationContext", 22, 2,
            )
            else -> error("Could not uniquely resolve the Telegram Android or Telegram Web Morphe Settings row builder")
        }

        fun injectStartup(
            startupClass: String,
            startupName: String,
            runtimeInstallInstructions: String,
            expectedReturnCount: Int,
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
                // Telegram 13.4.0 and the retained legacy R8 Application.onCreate methods
                // have a widget-process early return followed by the main-app startup path.
                // Install only before the final/main-process return. ApplicationLoader has
                // one return and remains a separate legacy fallback.
                startupMethod.addInstructions(returnIndexes.last(), runtimeInstallInstructions)
            }
            require(startupFound) { "Could not find Telegram Application startup class $startupClass" }
        }

        when {
            currentAndroid != null -> {
                requireNotNull(Telegram1340ApplicationOnCreateFingerprint.methodOrNull) {
                    "Missing Telegram 13.4.0 Application.onCreate()V"
                }
                listOf(
                    Telegram1340NotificationCenterAndroidGetInstanceFingerprint,
                    Telegram1340NotificationCenterAndroidAddObserverFingerprint,
                    Telegram1340NotificationCenterAndroidDelegateFingerprint,
                    Telegram1340NotificationCenterAndroidPostFingerprint,
                    Telegram1340MessageNotificationAndroidFingerprint,
                    Telegram1340MessageObjectAndroidCanForwardFingerprint,
                    Telegram1340AccountInstanceAndroidFactoryFingerprint,
                    Telegram1340SendHelperAndroidInstanceFingerprint,
                    Telegram1340SendHelperAndroidForwardFingerprint,
                    Telegram1340ForwardOptionsAndroidDefaultFingerprint,
                    Telegram1340SendHelperAndroidCopyFingerprint,
                    Telegram1340SendHelperAndroidCopySendFingerprint,
                    Telegram1340SendHelperAndroidTextCopyFingerprint,
                ).forEach { fingerprint -> requireNotNull(fingerprint.methodOrNull) {
                    "Missing a verified Telegram 13.4.0 Android Morphe runtime fingerprint"
                } }
                injectStartup("Lorg/telegram/messenger/a;", "onCreate", """
                    const/4 v0, 0x2
                    invoke-static {v0}, Lapp/template/extension/telegram/MorpheForwardingRuntime;->install(I)V
                """.trimIndent(), 0)
            }
            currentWeb != null -> {
                requireNotNull(Telegram1340ApplicationOnCreateFingerprint.methodOrNull) {
                    "Missing Telegram 13.4.0 Application.onCreate()V"
                }
                listOf(
                    Telegram1340NotificationCenterWebGetInstanceFingerprint,
                    Telegram1340NotificationCenterWebAddObserverFingerprint,
                    Telegram1340NotificationCenterWebDelegateFingerprint,
                    Telegram1340NotificationCenterWebPostFingerprint,
                    Telegram1340MessageNotificationWebFingerprint,
                    Telegram1340MessageObjectWebCanForwardFingerprint,
                    Telegram1340AccountInstanceWebFactoryFingerprint,
                    Telegram1340SendHelperWebInstanceFingerprint,
                    Telegram1340SendHelperWebForwardFingerprint,
                    Telegram1340ForwardOptionsWebDefaultFingerprint,
                    Telegram1340SendHelperWebCopyFingerprint,
                    Telegram1340SendHelperWebCopySendFingerprint,
                    Telegram1340SendHelperWebTextCopyFingerprint,
                ).forEach { fingerprint -> requireNotNull(fingerprint.methodOrNull) {
                    "Missing a verified Telegram 13.4.0 Web Morphe runtime fingerprint"
                } }
                injectStartup("Lorg/telegram/messenger/a;", "onCreate", """
                    const/4 v0, 0x3
                    invoke-static {v0}, Lapp/template/extension/telegram/MorpheForwardingRuntime;->install(I)V
                """.trimIndent(), 0)
            }
            legacyR8Android != null -> {
                requireNotNull(TelegramR8ApplicationOnCreateNormalFingerprint.methodOrNull) {
                    "Missing Telegram Android legacy R8 Application.onCreate()V"
                }
                val startupClass = "Lorg/telegram/messenger/t0;"
                injectStartup(startupClass, "onCreate", """
                    const/4 v0, 0x0
                    invoke-static {v0}, Lapp/template/extension/telegram/MorpheForwardingRuntime;->install(I)V
                """.trimIndent(), 2)
            }
            legacyR8Web != null -> {
                requireNotNull(TelegramR8ApplicationOnCreateWebFingerprint.methodOrNull) {
                    "Missing Telegram Web legacy R8 Application.onCreate()V"
                }
                val startupClass = "Lorg/telegram/messenger/s0;"
                injectStartup(startupClass, "onCreate", """
                    const/4 v0, 0x1
                    invoke-static {v0}, Lapp/template/extension/telegram/MorpheForwardingRuntime;->install(I)V
                """.trimIndent(), 2)
            }
            else -> {
                requireNotNull(postInitApplicationFingerprint.methodOrNull) {
                    "Missing legacy ApplicationLoader.postInitApplication()V"
                }
                injectStartup(
                    "Lorg/telegram/messenger/ApplicationLoader;", "postInitApplication",
                    "invoke-static {}, Lapp/template/extension/telegram/MorpheForwardingRuntime;->install()V", 1,
                )
            }
        }
    }
}
