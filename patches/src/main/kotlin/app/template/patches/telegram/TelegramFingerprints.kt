package app.template.patches.telegram

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

// Telegram 13.5.0 Android/Web fingerprints. Shared descriptors use one declaration; APK-specific obfuscated owners or parameter types remain separate.
val TelegramAndroidFileLoadOperationUpdateParamsFingerprint = Fingerprint(
    definingClass = "La94;", name = "r", returnType = "V", parameters = emptyList(),
    filters = listOf(
        methodCall(definingClass = "La94;", name = "u", returnType = "V", parameters = emptyList())
    ),
)
val TelegramWebFileLoadOperationUpdateParamsFingerprint = Fingerprint(
    definingClass = "Lb94;", name = "r", returnType = "V", parameters = emptyList(),
    filters = listOf(
        methodCall(definingClass = "Lb94;", name = "u", returnType = "V", parameters = emptyList())
    ),
)


// Telegram / Telegram Web 13.5.0 Stories read-receipt sender (builds 74941 / 74949).
// X() updates local max_read_id and notification state, then sends stories.readStories.
// Keep Android and Web peer-model descriptors separate.
val TelegramAndroidStoriesReadReceiptFingerprint = Fingerprint(
    definingClass = "Lb2b;", name = "X", returnType = "Z",
    parameters = listOf(
        "Li6c;",
        "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;",
        "Z",
    ),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;"),
        ),
    ),
)
val TelegramWebStoriesReadReceiptFingerprint = Fingerprint(
    definingClass = "Lu2b;", name = "X", returnType = "Z",
    parameters = listOf(
        "Lf7c;",
        "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;",
        "Z",
    ),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;"),
        ),
    ),
)


// Telegram / Telegram Web 13.5.0 MessagesController.sendTyping dispatcher.
// X4 has two TLMethod sendRequest paths; early return preserves the stock false result.
val TelegramSendTypingFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "X4", returnType = "Z",
    parameters = listOf("I", "I", "J", "J", "Ljava/lang/String;"),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;", "I"),
        ),
    ),
)


// Telegram / Telegram Web 13.5.0 auth.sendCode CodeSettings builder.
// The CodeSettings class is R8-obfuscated differently per APK; the field semantics
// and owner are verified from the actual allow_firebase / logout_tokens writes.
val TelegramAndroidLoginCodeSettingsFingerprint = Fingerprint(
    // Android 13.5.0 constructs auth.sendCode directly in LaunchActivity.U(...).
    definingClass = "Lorg/telegram/ui/LaunchActivity;", name = "U", returnType = "Z",
    parameters = listOf("Landroid/content/Intent;", "Z", "Z", "Z", "Lay0;", "Z", "Z"),
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList().orEmpty()
        val firebaseWrites = instructions.count { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.IPUT_BOOLEAN &&
                field?.definingClass == "Lflb;" && field.name == "allow_firebase" && field.type == "Z"
        }
        val authCodeSettings = instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.IPUT_OBJECT &&
                field?.definingClass == "Lbad;" && field.name == "settings" && field.type == "Lflb;"
        }
        firebaseWrites == 1 && authCodeSettings
    },
)
val TelegramWebLoginCodeSettingsFingerprint = Fingerprint(
    // Web 13.5.0 retains a dedicated builder and a separate CodeSettings owner.
    definingClass = "Lbg6;", name = "h", parameters = listOf("Ljava/lang/String;"), returnType = "V",
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList().orEmpty()
        val firebaseWrites = instructions.count { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.IPUT_BOOLEAN &&
                field?.definingClass == "Lcmb;" && field.name == "allow_firebase" && field.type == "Z"
        }
        firebaseWrites == 2 && instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            field?.definingClass == "Lcmb;" && field.name == "logout_tokens" &&
                field.type == "Ljava/util/ArrayList;"
        }
    },
)


// Telegram / Telegram Web 13.5.0 sponsored-message cache loader.
// R1(J) returns the cache wrapper and sends messages.getSponsoredMessages only
// when cache refresh is required. The request is suppressed in the patch, not
// the cache wrapper, so existing cached state and callers remain valid.
val TelegramGetSponsoredMessagesFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "R1", returnType = "Loa7;",
    parameters = listOf("J"),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;"),
        ),
    ),
)


// Telegram / Telegram Web 13.5.0 Document.isMusic(Document) classifier.
// W3(Document) returns false for voice-note audio attributes and retains the
// stock MIME/attribute classifier for all other documents.
val TelegramAndroidDocumentIsMusicFingerprint = Fingerprint(
    definingClass = "Lg27;", name = "W3", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Document;"),
    filters = listOf(
        fieldAccess(
            definingClass = "Lorg/telegram/tgnet/TLRPC\$DocumentAttribute;",
            name = "voice", type = "Z", opcode = Opcode.IGET_BOOLEAN,
        ),
    ),
)
val TelegramWebDocumentIsMusicFingerprint = Fingerprint(
    definingClass = "Lh27;", name = "W3", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Document;"),
    filters = listOf(
        fieldAccess(
            definingClass = "Lorg/telegram/tgnet/TLRPC\$DocumentAttribute;",
            name = "voice", type = "Z", opcode = Opcode.IGET_BOOLEAN,
        ),
    ),
)


// Telegram / Telegram Web 13.5.0 Chat no-forwards predicate.
// Both R8 profiles use MessagesController.q2(Chat)Z; only the Chat descriptor differs.
val TelegramAndroidChatNoForwardsFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "q2", returnType = "Z",
    parameters = listOf("Lnib;"),
    filters = listOf(fieldAccess(definingClass = "Lnib;", name = "noforwards", type = "Z", opcode = Opcode.IGET_BOOLEAN)),
)
val TelegramWebChatNoForwardsFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "q2", returnType = "Z",
    parameters = listOf("Lkjb;"),
    filters = listOf(fieldAccess(definingClass = "Lkjb;", name = "noforwards", type = "Z", opcode = Opcode.IGET_BOOLEAN)),
)


// Telegram / Telegram Web 13.5.0 app-update request dispatchers.
// Android uses Lpid; and Web uses Lpjd; for help.getAppUpdate.
val TelegramAndroidAppUpdateRequestFingerprint = Fingerprint(
    definingClass = "Lpa4;", name = "u", returnType = "V",
    parameters = listOf("[Ljava/lang/Object;", "Ljava/lang/Object;"),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;"),
        ),
    ),
)
val TelegramWebAppUpdateRequestFingerprint = Fingerprint(
    definingClass = "Lqa4;", name = "u", returnType = "V",
    parameters = listOf("[Ljava/lang/Object;", "Ljava/lang/Object;"),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLMethod;", "Lorg/telegram/tgnet/RequestDelegate;"),
        ),
    ),
)
val TelegramCheckPromoInfoInternalFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "L", returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(string("nextPromoInfoCheckTime")),
)


// Telegram / Telegram Web 13.5.0 screenshot-notification sender.
// j0 creates messages.sendScreenshotNotification and passes it to the per-profile
// send helper. The helper invocation is isolated by its exact typed signature.
val TelegramAndroidScreenshotFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "j0", returnType = "Z",
    parameters = listOf("J", "Lg27;", "Z"),
    filters = listOf(
        methodCall(
            definingClass = "Li5a;", name = "M", returnType = "V",
            parameters = listOf(
                "Lorg/telegram/tgnet/TLMethod;", "Lg27;", "Ljava/lang/String;",
                "Lv4a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
            ),
        ),
    ),
)
val TelegramWebScreenshotFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "j0", returnType = "Z",
    parameters = listOf("J", "Lh27;", "Z"),
    filters = listOf(
        methodCall(
            definingClass = "Lh6a;", name = "M", returnType = "V",
            parameters = listOf(
                "Lorg/telegram/tgnet/TLMethod;", "Lh27;", "Ljava/lang/String;",
                "Ls5a;", "Ljava/lang/Object;", "Ljava/util/HashMap;", "Z",
            ),
        ),
    ),
)


// Telegram / Telegram Web 13.5.0 pull-to-switch completion handler.
// M4() builds the navigation Bundle with "pulled", dialog_filter_id and
// dialog_folder_id; its callers are the pull gesture completion paths.
val TelegramAndroidChannelSwitchCompletionFingerprint = Fingerprint(
    definingClass = "Lor1;", name = "M4", returnType = "V", parameters = emptyList(),
    filters = listOf(
        string("pulled"),
        string("dialog_filter_id"),
        string("dialog_folder_id"),
        methodCall(
            definingClass = "Landroid/os/BaseBundle;", name = "putBoolean", returnType = "V",
            parameters = listOf("Ljava/lang/String;", "Z"),
        ),
    ),
)
val TelegramWebChannelSwitchCompletionFingerprint = Fingerprint(
    definingClass = "Lpr1;", name = "M4", returnType = "V", parameters = emptyList(),
    filters = listOf(
        string("pulled"),
        string("dialog_filter_id"),
        string("dialog_folder_id"),
        methodCall(
            definingClass = "Landroid/os/BaseBundle;", name = "putBoolean", returnType = "V",
            parameters = listOf("Ljava/lang/String;", "Z"),
        ),
    ),
)


// Telegram / Telegram Web 13.5.0 remote-delete update-array processors.
val TelegramProcessUpdateArrayFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "e4", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Z", "I"),
)
val TelegramAndroidDeleteMapGetFingerprint = Fingerprint(definingClass = "Lfg6;", name = "f", returnType = "Ljava/lang/Object;", parameters = listOf("J"))
val TelegramAndroidDeleteMapRemoveFingerprint = Fingerprint(definingClass = "Lfg6;", name = "l", returnType = "V", parameters = listOf("J"))
val TelegramWebDeleteMapGetFingerprint = Fingerprint(definingClass = "Ljg6;", name = "f", returnType = "Ljava/lang/Object;", parameters = listOf("J"))
val TelegramWebDeleteMapRemoveFingerprint = Fingerprint(definingClass = "Ljg6;", name = "l", returnType = "V", parameters = listOf("J"))
val TelegramPushRemoteMessageDeleteParserFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/PushListenerController;",
    name = "lambda\$processRemoteMessage\$6", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "J"),
    filters = listOf(string("MESSAGE_DELETED")),
)
val TelegramAndroidSecretChatDeleteQueueFingerprint = Fingerprint(
    definingClass = "Lov9;", name = "m", returnType = "V", parameters = emptyList(),
    filters = listOf(fieldAccess(definingClass = "Lov9;", name = "h", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT)),
)
val TelegramWebSecretChatDeleteQueueFingerprint = Fingerprint(
    definingClass = "Ljw9;", name = "m", returnType = "V", parameters = emptyList(),
    filters = listOf(fieldAccess(definingClass = "Ljw9;", name = "h", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT)),
)


// Telegram / Telegram Web 13.5.0 BuildVars API credential storage.
val TelegramAndroidBuildVarsStaticInitializerFingerprint = Fingerprint(
    definingClass = "Lvy0;", name = "<clinit>", returnType = "V", parameters = emptyList(),
    custom = { method, _ ->
        val ins = method.implementation?.instructions?.toList().orEmpty()
        ins.any { i ->
            val f = (i as? ReferenceInstruction)?.reference as? FieldReference
            i.opcode == Opcode.SPUT_BYTE && f?.definingClass == "Lvy0;" && f.name == "d" && f.type == "B"
        } && ins.any { i ->
            val f = (i as? ReferenceInstruction)?.reference as? FieldReference
            i.opcode == Opcode.SPUT_OBJECT && f?.definingClass == "Lvy0;" && f.name == "e" && f.type == "Ljava/lang/String;"
        } && ins.any { i ->
            (i as? ReferenceInstruction)?.reference.let { (it as? com.android.tools.smali.dexlib2.iface.reference.StringReference)?.string == "13.5.0" }
        }
    },
)
val TelegramWebBuildVarsStaticInitializerFingerprint = Fingerprint(
    definingClass = "Luy0;", name = "<clinit>", returnType = "V", parameters = emptyList(),
    custom = { method, _ ->
        val ins = method.implementation?.instructions?.toList().orEmpty()
        ins.any { i ->
            val f = (i as? ReferenceInstruction)?.reference as? FieldReference
            i.opcode == Opcode.SPUT_BYTE && f?.definingClass == "Luy0;" && f.name == "d" && f.type == "B"
        } && ins.any { i ->
            val f = (i as? ReferenceInstruction)?.reference as? FieldReference
            i.opcode == Opcode.SPUT_OBJECT && f?.definingClass == "Luy0;" && f.name == "e" && f.type == "Ljava/lang/String;"
        } && ins.any { i ->
            (i as? ReferenceInstruction)?.reference.let { (it as? com.android.tools.smali.dexlib2.iface.reference.StringReference)?.string == "13.5.0" }
        }
    },
)
val TelegramAndroidBuildVarsApiIdReadFingerprint = Fingerprint(
    filters = listOf(fieldAccess(definingClass = "Lvy0;", name = "d", type = "B", opcode = Opcode.SGET_BYTE)),
)
val TelegramWebBuildVarsApiIdReadFingerprint = Fingerprint(
    filters = listOf(fieldAccess(definingClass = "Luy0;", name = "d", type = "B", opcode = Opcode.SGET_BYTE)),
)


// Telegram / Telegram Web 13.5.0 certificate hash source in ConnectionsManager.
val TelegramConnectionManagerCertificateFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
    name = "<init>", returnType = "V", parameters = listOf("I"),
    filters = listOf(methodCall(
        definingClass = "Lorg/telegram/messenger/Utilities;",
        name = "f", returnType = "Ljava/lang/String;",
        parameters = listOf("[B"),
    )),
    custom = { method, _ ->
        method.implementation?.instructions?.count { instruction ->
            val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            reference?.definingClass == "Lorg/telegram/messenger/Utilities;" &&
                reference.name == "f" && reference.parameterTypes == listOf("[B") &&
                reference.returnType == "Ljava/lang/String;"
        } == 1
    },
)
val TelegramAndroidSafetyNetCheckFingerprint = Fingerprint(
    definingClass = "Lyf6;", name = "K1", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lmtc;", "Landroid/os/Bundle;", "Z", "Lnq9;"),
    filters = listOf(string("basicIntegrity"), string("ctsProfileMatch")),
)
val TelegramWebSafetyNetCheckFingerprint = Fingerprint(
    definingClass = "Lcg6;", name = "H1", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lkuc;", "Landroid/os/Bundle;", "Z", "Lir9;"),
    filters = listOf(string("basicIntegrity"), string("ctsProfileMatch")),
)


// Telegram / Telegram Web 13.5.0 local Premium entitlement gates.
val TelegramAndroidPremiumUserFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "J2", returnType = "Z", parameters = listOf("Lknc;"),
)
val TelegramWebPremiumUserFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "J2", returnType = "Z", parameters = listOf("Lioc;"),
)
val TelegramAndroidUserConfigPremiumFingerprint = Fingerprint(
    definingClass = "Llte;", name = "p", returnType = "Z", parameters = emptyList(),
)
val TelegramWebUserConfigPremiumFingerprint = Fingerprint(
    definingClass = "Lsue;", name = "p", returnType = "Z", parameters = emptyList(),
)
val TelegramAndroidUserConfigHasPremiumOnAccountsFingerprint = Fingerprint(
    definingClass = "Llte;", name = "n", returnType = "Z", parameters = emptyList(),
)
val TelegramWebUserConfigHasPremiumOnAccountsFingerprint = Fingerprint(
    definingClass = "Lsue;", name = "n", returnType = "Z", parameters = emptyList(),
)


// Telegram 13.5.0 SecretMediaViewer close callback (reference only).
// q0 is the close/animation completion Runnable in c(ZZ)Z, not the media read/expiry request.
val TelegramSecretMediaViewerCloseFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/SecretMediaViewer;",
    name = "c", returnType = "Z", parameters = listOf("Z", "Z"),
    filters = listOf(
        fieldAccess(
            definingClass = "Lorg/telegram/ui/SecretMediaViewer;",
            name = "q0", type = "Ljava/lang/Runnable;", opcode = Opcode.IGET_OBJECT,
        ),
        methodCall(
            definingClass = "Ljava/lang/Runnable;", name = "run",
            returnType = "V", parameters = emptyList(),
        ),
    ),
)


// Telegram 13.5.0 MessagesController read-message-content path.
// E3(MessageObject) updates local read state and sends messages.readMessageContents
// or channels.readMessageContents. This is the operation that starts media TTL.
val TelegramAndroidTimedMediaReadFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "E3", returnType = "V", parameters = listOf("Lg27;"),
)
val TelegramWebTimedMediaReadFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "E3", returnType = "V", parameters = listOf("Lh27;"),
)


// Telegram 13.5.0 timed-media storage cleanup runnable.
// Android Lnc7 and Web Loc7 both hold dialog id in d:J and message IDs in c:ArrayList.
val TelegramAndroidTimedMediaStorageFingerprint = Fingerprint(
    definingClass = "Lnc7;", name = "run", returnType = "V", parameters = emptyList(),
    filters = listOf(
        string("SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN ("),
    ),
)
val TelegramWebTimedMediaStorageFingerprint = Fingerprint(
    definingClass = "Loc7;", name = "run", returnType = "V", parameters = emptyList(),
    filters = listOf(
        string("SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN ("),
    ),
)


// Telegram 13.5.0 shared restriction gates.
val TelegramGetRestrictionReasonFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "I1", returnType = "Ljava/lang/String;",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val TelegramIsSensitiveFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "M2", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val TelegramShowSensitiveContentFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "o5", returnType = "Z", parameters = emptyList(),
)
val TelegramAndroidMessageObjectSensitiveFingerprint = Fingerprint(
    definingClass = "Lg27;", name = "p4", returnType = "Z", parameters = emptyList(),
)
val TelegramWebMessageObjectSensitiveFingerprint = Fingerprint(
    definingClass = "Lh27;", name = "p4", returnType = "Z", parameters = emptyList(),
)
val TelegramShowCantOpenAlertFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "n5", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lorg/telegram/ui/ActionBar/e;"),
)
// Telegram 13.5.0 Morphe Settings native menu and forwarding runtime.
val TelegramAndroidProfileActivityCreateViewFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "createView",
    returnType = "Landroid/view/View;", parameters = listOf("Landroid/content/Context;"),
    filters = listOf(
        methodCall(definingClass = "Lorg/telegram/ui/ActionBar/e;", name = "getUserConfig", returnType = "Llte;"),
        fieldAccess(definingClass = "Llte;", name = "n", type = "J", opcode = Opcode.IGET_WIDE),
    ),
)
val TelegramWebProfileActivityCreateViewFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "createView",
    returnType = "Landroid/view/View;", parameters = listOf("Landroid/content/Context;"),
    filters = listOf(
        methodCall(definingClass = "Lorg/telegram/ui/ActionBar/e;", name = "getUserConfig", returnType = "Lsue;"),
        fieldAccess(definingClass = "Lsue;", name = "n", type = "J", opcode = Opcode.IGET_WIDE),
    ),
)
val TelegramAndroidNativeSettingsBuilderFingerprint = Fingerprint(
    definingClass = "Lj8a;", name = "j0", returnType = "V", parameters = listOf("Ljava/util/ArrayList;"),
)
val TelegramWebNativeSettingsBuilderFingerprint = Fingerprint(
    definingClass = "Lg9a;", name = "i0", returnType = "V", parameters = listOf("Ljava/util/ArrayList;"),
)
val TelegramAndroidNativeSettingsClickFingerprint = Fingerprint(
    definingClass = "Lj8a;", name = "q0", returnType = "V", parameters = listOf("Lpqe;"),
)
val TelegramWebNativeSettingsClickFingerprint = Fingerprint(
    definingClass = "Lg9a;", name = "q0", returnType = "V", parameters = listOf("Ltre;"),
)
val TelegramAndroidNativeSettingsRowFactoryFingerprint = Fingerprint(
    definingClass = "Lf8a;", name = "i", returnType = "Lpqe;",
    parameters = listOf("I", "I", "I", "I", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;"),
)
val TelegramWebNativeSettingsRowFactoryFingerprint = Fingerprint(
    definingClass = "Lc9a;", name = "i", returnType = "Ltre;",
    parameters = listOf("I", "I", "I", "I", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;"),
)
val TelegramAndroidNativeSettingsRowBinderFingerprint = Fingerprint(
    definingClass = "Lf8a;", name = "b", returnType = "V",
    parameters = listOf("Landroid/view/View;", "Lpqe;", "Z", "Lase;", "Lfse;"),
)
val TelegramWebNativeSettingsRowBinderFingerprint = Fingerprint(
    definingClass = "Lc9a;", name = "b", returnType = "V",
    parameters = listOf("Landroid/view/View;", "Ltre;", "Z", "Ldte;", "Lite;"),
)
val TelegramAndroidNotificationCenterGetInstanceFingerprint = Fingerprint(
    definingClass = "Lvm7;", name = "f", returnType = "Lvm7;", parameters = listOf("I"),
)
val TelegramAndroidNotificationCenterAddObserverFingerprint = Fingerprint(
    definingClass = "Lvm7;", name = "a", returnType = "V", parameters = listOf("Lrm7;", "I"),
)
val TelegramAndroidNotificationCenterDelegateFingerprint = Fingerprint(
    definingClass = "Lrm7;", name = "didReceivedNotification", returnType = "V",
    parameters = listOf("I", "I", "[Ljava/lang/Object;"),
)
val TelegramAndroidNotificationCenterPostFingerprint = Fingerprint(
    definingClass = "Lvm7;", name = "k", returnType = "V", parameters = listOf("I", "[Ljava/lang/Object;"),
)
val TelegramWebNotificationCenterGetInstanceFingerprint = Fingerprint(
    definingClass = "Lxm7;", name = "f", returnType = "Lxm7;", parameters = listOf("I"),
)
val TelegramWebNotificationCenterAddObserverFingerprint = Fingerprint(
    definingClass = "Lxm7;", name = "a", returnType = "V", parameters = listOf("Ltm7;", "I"),
)
val TelegramWebNotificationCenterDelegateFingerprint = Fingerprint(
    definingClass = "Ltm7;", name = "didReceivedNotification", returnType = "V",
    parameters = listOf("I", "I", "[Ljava/lang/Object;"),
)
val TelegramWebNotificationCenterPostFingerprint = Fingerprint(
    definingClass = "Lxm7;", name = "k", returnType = "V", parameters = listOf("I", "[Ljava/lang/Object;"),
)
val TelegramAndroidMessageObjectCanForwardFingerprint = Fingerprint(
    definingClass = "Lg27;", name = "w", returnType = "Z", parameters = emptyList(),
)
val TelegramWebMessageObjectCanForwardFingerprint = Fingerprint(
    definingClass = "Lh27;", name = "w", returnType = "Z", parameters = emptyList(),
)
val TelegramAndroidAccountInstanceFactoryFingerprint = Fingerprint(
    definingClass = "Lg5;", name = "a", returnType = "Lg5;", parameters = listOf("I"),
)
val TelegramWebAccountInstanceFactoryFingerprint = Fingerprint(
    definingClass = "Lh5;", name = "a", returnType = "Lh5;", parameters = listOf("I"),
)
val TelegramAndroidSendHelperInstanceFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "B", returnType = "Li5a;", parameters = listOf("I"),
)
val TelegramWebSendHelperInstanceFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "B", returnType = "Lh6a;", parameters = listOf("I"),
)
val TelegramAndroidSendHelperForwardFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "p0", returnType = "I",
    parameters = listOf("Ljava/util/ArrayList;", "J", "Z", "Z", "Z", "I", "I", "Lg27;", "I", "J", "J", "Lr47;"),
)
val TelegramWebSendHelperForwardFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "p0", returnType = "I",
    parameters = listOf("Ljava/util/ArrayList;", "J", "Z", "Z", "Z", "I", "I", "Lh27;", "I", "J", "J", "Lr47;"),
)
val TelegramForwardOptionsDefaultFingerprint = Fingerprint(
    definingClass = "Lr47;", name = "a", returnType = "Lr47;", parameters = emptyList(),
)
val TelegramAndroidSendHelperCopyFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "b0", returnType = "V",
    parameters = listOf("Lg27;", "J", "J", "J", "Lr47;"),
)
val TelegramWebSendHelperCopyFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "b0", returnType = "V",
    parameters = listOf("Lh27;", "J", "J", "J", "Lr47;"),
)
val TelegramAndroidSendHelperCopySendFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "q0", returnType = "V", parameters = listOf("Lg5a;"),
)
val TelegramWebSendHelperCopySendFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "q0", returnType = "V", parameters = listOf("Lf6a;"),
)
val TelegramAndroidSendHelperTextCopyFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "Z", returnType = "V",
    parameters = listOf("Lg5;", "Ljava/lang/CharSequence;", "J", "J", "Z", "I", "I"),
)
val TelegramWebSendHelperTextCopyFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "Z", returnType = "V",
    parameters = listOf("Lh5;", "Ljava/lang/CharSequence;", "J", "J", "Z", "I", "I"),
)

val TelegramApplicationOnCreateFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;", name = "onCreate", returnType = "V", parameters = emptyList(),
)

val TelegramAndroidStartPushServiceFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;", name = "s", returnType = "V", parameters = emptyList(),
    filters = listOf(methodCall(
        definingClass = "Landroid/content/Context;", name = "startService",
        returnType = "Landroid/content/ComponentName;", parameters = listOf("Landroid/content/Intent;"),
    )),
)
val TelegramWebStartPushServiceFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;", name = "w", returnType = "V", parameters = emptyList(),
    filters = listOf(methodCall(
        definingClass = "Landroid/content/Context;", name = "startService",
        returnType = "Landroid/content/ComponentName;", parameters = listOf("Landroid/content/Intent;"),
    )),
)

 
// Telegram 13.5.0 timed-media retention runtime mappings.
val TelegramAndroidMessageObjectTimedMediaClassifierFingerprint = Fingerprint(
    definingClass = "Lg27;", name = "g6", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)
val TelegramWebMessageObjectTimedMediaClassifierFingerprint = Fingerprint(
    definingClass = "Lh27;", name = "g6", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)
val TelegramAndroidMessageObjectDialogIdFingerprint = Fingerprint(
    definingClass = "Lg27;", name = "E0", returnType = "J",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)
val TelegramWebMessageObjectDialogIdFingerprint = Fingerprint(
    definingClass = "Lh27;", name = "E0", returnType = "J",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)

 
// Telegram 13.5.0 protected-forward runtime API surface.
val TelegramMessagesControllerGetInstanceFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "w1", returnType = "Lra7;", parameters = listOf("I"),
)
val TelegramAndroidMessagesControllerGetChatFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "y1", returnType = "Lnib;", parameters = listOf("J"),
)
val TelegramWebMessagesControllerGetChatFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "y1", returnType = "Lkjb;", parameters = listOf("J"),
)
val TelegramAndroidMessagesControllerGetChatDirectFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "O0", returnType = "Lnib;",
    parameters = listOf("Ljava/lang/Long;"),
)
val TelegramWebMessagesControllerGetChatDirectFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "O0", returnType = "Lkjb;",
    parameters = listOf("Ljava/lang/Long;"),
)
val TelegramAndroidMessagesControllerGetUserFullFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "c2", returnType = "Llnc;", parameters = listOf("J"),
)
val TelegramWebMessagesControllerGetUserFullFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "c2", returnType = "Ljoc;", parameters = listOf("J"),
)
val TelegramAndroidMessagesControllerProcessUpdatesFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "f4", returnType = "V", parameters = listOf("Lymc;", "Z"),
)
val TelegramWebMessagesControllerProcessUpdatesFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "f4", returnType = "V", parameters = listOf("Lwnc;", "Z"),
)
val TelegramAndroidFileLoaderGetInstanceFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "I", returnType = "Lp94;", parameters = listOf("I"),
)
val TelegramWebFileLoaderGetInstanceFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "I", returnType = "Lq94;", parameters = listOf("I"),
)
val TelegramAndroidFileLoaderGetMessagePathFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "O", returnType = "Ljava/io/File;",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)
val TelegramWebFileLoaderGetMessagePathFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "O", returnType = "Ljava/io/File;",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Message;"),
)
val TelegramAndroidFileLoaderGetAttachPathFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "N", returnType = "Ljava/io/File;",
    parameters = listOf("Lorg/telegram/tgnet/TLObject;", "Z"),
)
val TelegramWebFileLoaderGetAttachPathFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "N", returnType = "Ljava/io/File;",
    parameters = listOf("Lorg/telegram/tgnet/TLObject;", "Z"),
)
val TelegramAndroidFileLoaderGetAttachFileNameFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "u", returnType = "Ljava/lang/String;",
    parameters = listOf("Lorg/telegram/tgnet/TLObject;"),
)
val TelegramWebFileLoaderGetAttachFileNameFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "u", returnType = "Ljava/lang/String;",
    parameters = listOf("Lorg/telegram/tgnet/TLObject;"),
)
val TelegramAndroidFileLoaderIsLoadingFileFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "V", returnType = "Z", parameters = listOf("Ljava/lang/String;"),
)
val TelegramWebFileLoaderIsLoadingFileFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "V", returnType = "Z", parameters = listOf("Ljava/lang/String;"),
)
val TelegramAndroidFileLoaderCancelFileFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "b", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Z"),
)
val TelegramWebFileLoaderCancelFileFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "b", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Z"),
)
val TelegramAndroidFileLoaderLoadDocumentFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "a0", returnType = "V",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Document;", "Ljava/lang/Object;", "I", "I"),
)
val TelegramWebFileLoaderLoadDocumentFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "a0", returnType = "V",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Document;", "Ljava/lang/Object;", "I", "I"),
)
val TelegramAndroidFileLoaderLoadPhotoFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "Y", returnType = "V",
    parameters = listOf("Lcm5;", "Ljava/lang/Object;", "Ljava/lang/String;", "I", "I"),
)
val TelegramWebFileLoaderLoadPhotoFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "Y", returnType = "V",
    parameters = listOf("Lfm5;", "Ljava/lang/Object;", "Ljava/lang/String;", "I", "I"),
)
// Native FileLoadOperation network-error callbacks; TL_error.text identifies stale file references.
val TelegramAndroidFileLoadOperationErrorFingerprint = Fingerprint(
    definingClass = "La94;", name = "n", returnType = "Z",
    parameters = listOf("Lz84;", "Lorg/telegram/tgnet/TLRPC\$TL_error;"),
)
val TelegramWebFileLoadOperationErrorFingerprint = Fingerprint(
    definingClass = "Lb94;", name = "n", returnType = "Z",
    parameters = listOf("La94;", "Lorg/telegram/tgnet/TLRPC\$TL_error;"),
)
// Telegram's dedicated FileLoadOperation file-reference-expired callback.
val TelegramAndroidFileLoadOperationFileReferenceExpiredFingerprint = Fingerprint(
    definingClass = "La94;", name = "p", returnType = "V", parameters = listOf("Lz84;"),
)
val TelegramWebFileLoadOperationFileReferenceExpiredFingerprint = Fingerprint(
    definingClass = "Lb94;", name = "p", returnType = "V", parameters = listOf("La94;"),
)
// FileRefController resumes the same FileLoadOperation through s(int) after refreshing its input location.
val TelegramAndroidFileLoadOperationReferenceRefreshCompletedFingerprint = Fingerprint(
    definingClass = "La94;", name = "s", returnType = "V", parameters = listOf("I"),
)
val TelegramWebFileLoadOperationReferenceRefreshCompletedFingerprint = Fingerprint(
    definingClass = "Lb94;", name = "s", returnType = "V", parameters = listOf("I"),
)

val TelegramAndroidFileLoaderSelectPhotoSizeFingerprint = Fingerprint(
    definingClass = "Lp94;", name = "y", returnType = "Lorg/telegram/tgnet/TLRPC\$PhotoSize;",
    parameters = listOf("Ljava/util/ArrayList;", "I", "Z", "Lorg/telegram/tgnet/TLRPC\$PhotoSize;", "Z"),
)
val TelegramWebFileLoaderSelectPhotoSizeFingerprint = Fingerprint(
    definingClass = "Lq94;", name = "y", returnType = "Lorg/telegram/tgnet/TLRPC\$PhotoSize;",
    parameters = listOf("Ljava/util/ArrayList;", "I", "Z", "Lorg/telegram/tgnet/TLRPC\$PhotoSize;", "Z"),
)
val TelegramAndroidImageLocationPhotoFingerprint = Fingerprint(
    definingClass = "Lcm5;", name = "i", returnType = "Lcm5;",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$PhotoSize;", "Lorg/telegram/tgnet/TLRPC\$Photo;"),
)
val TelegramWebImageLocationPhotoFingerprint = Fingerprint(
    definingClass = "Lfm5;", name = "i", returnType = "Lfm5;",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$PhotoSize;", "Lorg/telegram/tgnet/TLRPC\$Photo;"),
)
val TelegramAndroidSendMessageParamsTextFactoryFingerprint = Fingerprint(
    definingClass = "Lg5a;", name = "c", returnType = "Lg5a;",
    parameters = listOf("Ljava/lang/String;", "J", "Lg27;", "Lg27;", "Ldqc;", "Z", "Ljava/util/ArrayList;", "Lorg/telegram/tgnet/TLRPC\$ReplyMarkup;", "Ljava/util/HashMap;", "Z", "I", "I", "Lc27;", "Z"),
)
val TelegramWebSendMessageParamsTextFactoryFingerprint = Fingerprint(
    definingClass = "Lf6a;", name = "c", returnType = "Lf6a;",
    parameters = listOf("Ljava/lang/String;", "J", "Lh27;", "Lh27;", "Lbrc;", "Z", "Ljava/util/ArrayList;", "Lorg/telegram/tgnet/TLRPC\$ReplyMarkup;", "Ljava/util/HashMap;", "Z", "I", "I", "Ld27;", "Z"),
)

val TelegramAndroidSendHelperPhotoFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "Y", returnType = "V",
    parameters = listOf("Lg5;", "Ljava/lang/String;", "Ljava/lang/String;", "Landroid/net/Uri;", "J", "Lg27;", "Lg27;", "Lfr1;", "Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Lk04;", "I", "Lg27;", "Lmxe;", "Z", "I", "Z", "Ljava/lang/CharSequence;", "Lu2a;", "J", "J", "J", "Lr47;"),
)
val TelegramWebSendHelperPhotoFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "Y", returnType = "V",
    parameters = listOf("Lh5;", "Ljava/lang/String;", "Ljava/lang/String;", "Landroid/net/Uri;", "J", "Lh27;", "Lh27;", "Lgr1;", "Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Ldn4;", "I", "Lh27;", "Lrye;", "Z", "I", "Z", "Ljava/lang/CharSequence;", "Lr3a;", "J", "J", "J", "Lr47;"),
)
val TelegramAndroidSendHelperDocumentFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "a0", returnType = "V",
    parameters = listOf("I", "I", "J", "J", "J", "J", "Lg5;", "Lfr1;", "Lg27;", "Lg27;", "Lg27;", "Lr47;", "Lu2a;", "Lmxe;", "Ljava/lang/CharSequence;", "Ljava/lang/String;", "Ljava/lang/String;", "Ljava/util/ArrayList;", "Lorg/telegram/tgnet/TLRPC\$Photo;", "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;", "Z", "Z", "Z"),
)
val TelegramWebSendHelperDocumentFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "a0", returnType = "V",
    parameters = listOf("I", "I", "J", "J", "J", "J", "Lh5;", "Lgr1;", "Lh27;", "Lh27;", "Lh27;", "Lr47;", "Lr3a;", "Lrye;", "Ljava/lang/CharSequence;", "Ljava/lang/String;", "Ljava/lang/String;", "Ljava/util/ArrayList;", "Lorg/telegram/tgnet/TLRPC\$Photo;", "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;", "Z", "Z", "Z"),
)
val TelegramAndroidSendHelperStoryFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "S", returnType = "V",
    parameters = listOf("Lg5;", "Ljava/lang/String;", "Ljava/lang/String;", "Landroid/net/Uri;", "Ljava/lang/String;", "Ljava/lang/String;", "J", "Lg27;", "Lg27;", "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;", "Lfr1;", "Z", "Lk04;", "Lu2a;"),
)
val TelegramWebSendHelperStoryFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "S", returnType = "V",
    parameters = listOf("Lh5;", "Ljava/lang/String;", "Ljava/lang/String;", "Landroid/net/Uri;", "Ljava/lang/String;", "Ljava/lang/String;", "J", "Lh27;", "Lh27;", "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;", "Lgr1;", "Z", "Ldn4;", "Lr3a;"),
)

 
// Telegram 13.5.0 automatic-translation entitlement gate.
// Android and Web share the exact owner, method name, parameters and return type.
val TelegramTranslationsAutoFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "Q2", returnType = "Z", parameters = emptyList(),
)

// Telegram 13.5.0 device-performance-class accessor.
// The implementations are semantically identical but live in distinct obfuscated owners.
val TelegramAndroidDevicePerformanceClassFingerprint = Fingerprint(
    definingClass = "Liba;", name = "o", returnType = "I", parameters = emptyList(),
)
val TelegramWebDevicePerformanceClassFingerprint = Fingerprint(
    definingClass = "Lgca;", name = "o", returnType = "I", parameters = emptyList(),
)
