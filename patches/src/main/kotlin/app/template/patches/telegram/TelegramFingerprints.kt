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

// Telegram Android and Telegram Web 13.4.6 fingerprints only.
// Telegram / Telegram Web 13.4.6 sensitive-content restriction gates.
// Verified method bodies: E1 parses restriction reasons, I2 checks sensitive reasons,
// i5 returns the account sensitive-content setting, h5 displays the blocked-content alert,
// and MessageObject.p4() is its per-message sensitive gate.
val Telegram1346GetRestrictionReasonAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "E1", returnType = "Ljava/lang/String;",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1346GetRestrictionReasonWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "E1", returnType = "Ljava/lang/String;",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1346IsSensitiveAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "I2", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1346IsSensitiveWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "I2", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1346ShowSensitiveContentAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "i5", returnType = "Z", parameters = emptyList(),
)
val Telegram1346ShowSensitiveContentWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "i5", returnType = "Z", parameters = emptyList(),
)
val Telegram1346MessageObjectSensitiveAndroidFingerprint = Fingerprint(
    definingClass = "Ls07;", name = "p4", returnType = "Z", parameters = emptyList(),
)
val Telegram1346MessageObjectSensitiveWebFingerprint = Fingerprint(
    definingClass = "Lw07;", name = "p4", returnType = "Z", parameters = emptyList(),
)
val Telegram1346ShowCantOpenAlertAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "h5", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lorg/telegram/ui/ActionBar/e;"),
)
val Telegram1346ShowCantOpenAlertWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "h5", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lorg/telegram/ui/ActionBar/e;"),
)

// Telegram / Telegram Web 13.4.6 restricted-chat predicate. Both methods
// preserve the null/migrated-chat logic and return the Chat.noforwards bit.
val Telegram1346ChatNoForwardsAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "m2", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Chat;"),
)
val Telegram1346ChatNoForwardsWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "m2", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Chat;"),
)

val Telegram1346UserFullNoForwardsAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "Q2", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$UserFull;"),
)
val Telegram1346UserFullNoForwardsWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "Q2", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$UserFull;"),
)

// Telegram / Telegram Web 13.4.6 Anti-Delete DEX profile (74211 / 74219).
// These are declaration/body-verified 13.4.6 cloud-delete and push-delete routes.
// Patch-time guards validate the two delete-list append sites, map/key register pairs,
// push notification and storage callbacks, and the secret-chat pending-delete queue.
val Telegram1346ProcessUpdateArrayAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "Y3", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Z", "I"),
)
val Telegram1346ProcessUpdateArrayWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "Y3", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Z", "I"),
)
val Telegram1346DeleteMapGetAndroidFingerprint = Fingerprint(
    definingClass = "Lud6;", name = "f", returnType = "Ljava/lang/Object;", parameters = listOf("J"),
)
val Telegram1346DeleteMapRemoveAndroidFingerprint = Fingerprint(
    definingClass = "Lud6;", name = "l", returnType = "V", parameters = listOf("J"),
)
val Telegram1346DeleteMapGetWebFingerprint = Fingerprint(
    definingClass = "Lzd6;", name = "f", returnType = "Ljava/lang/Object;", parameters = listOf("J"),
)
val Telegram1346DeleteMapRemoveWebFingerprint = Fingerprint(
    definingClass = "Lzd6;", name = "l", returnType = "V", parameters = listOf("J"),
)
val Telegram1346PushRemoteMessageDeleteCallbackAndroidFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/PushListenerController;",
    name = "lambda\$processRemoteMessage\$5", returnType = "V",
    parameters = listOf("I", "J", "I"),
    filters = listOf(methodCall(definingClass = "Lx87;", name = "z4", returnType = "V", parameters = listOf("I", "J", "Z"))),
)
val Telegram1346PushRemoteMessageDeleteCallbackWebFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/PushListenerController;",
    name = "lambda\$processRemoteMessage\$5", returnType = "V",
    parameters = listOf("I", "J", "I"),
    filters = listOf(methodCall(definingClass = "Ld97;", name = "z4", returnType = "V", parameters = listOf("I", "J", "Z"))),
)


// The push payload's actual MESSAGE_DELETED parser is lambda$processRemoteMessage$6,
// not the lambda$processRemoteMessage$5 callback above (which only dispatches z4).
// The parser queues NotificationController.M(deleteMap, mode) and then calls
// MessagesController.a0(dialogId, date, messageIds). Both calls are present in
// Android and Web 13.4.6 and are validated by the current Anti-Delete patch.
val Telegram1346PushRemoteMessageDeleteParserAndroidFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/PushListenerController;",
    name = "lambda\$processRemoteMessage\$6", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "J"),
    filters = listOf(
        string("MESSAGE_DELETED"),
        methodCall(
            definingClass = "Lsm7;", name = "M", returnType = "V",
            parameters = listOf("Lud6;", "Z"),
        ),
        methodCall(
            definingClass = "Lx87;", name = "a0", returnType = "V",
            parameters = listOf("J", "J", "Ljava/util/ArrayList;"),
        ),
    ),
)
val Telegram1346PushRemoteMessageDeleteParserWebFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/PushListenerController;",
    name = "lambda\$processRemoteMessage\$6", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "J"),
    filters = listOf(
        string("MESSAGE_DELETED"),
        methodCall(
            definingClass = "Lxm7;", name = "M", returnType = "V",
            parameters = listOf("Lzd6;", "Z"),
        ),
        methodCall(
            definingClass = "Ld97;", name = "a0", returnType = "V",
            parameters = listOf("J", "J", "Ljava/util/ArrayList;"),
        ),
    ),
)

val Telegram1346SecretChatDeleteQueueAndroidFingerprint = Fingerprint(
    definingClass = "Llu9;", name = "m", returnType = "V", parameters = emptyList(),
    filters = listOf(
        fieldAccess(definingClass = "Llu9;", name = "h", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
        methodCall(definingClass = "Ljava/util/ArrayList;", name = "clear", returnType = "V", parameters = emptyList()),
    ),
)
val Telegram1346SecretChatDeleteQueueWebFingerprint = Fingerprint(
    definingClass = "Lkv9;", name = "m", returnType = "V", parameters = emptyList(),
    filters = listOf(
        fieldAccess(definingClass = "Lkv9;", name = "h", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
        methodCall(definingClass = "Ljava/util/ArrayList;", name = "clear", returnType = "V", parameters = emptyList()),
    ),
)

// Telegram / Telegram Web 13.4.6 document audio classifier. K3(Document)Z
// checks TL_documentAttributeAudio.voice and then the original MIME/attribute rules.
val Telegram1346DocumentIsMusicAndroidFingerprint = Fingerprint(
    definingClass = "Ls07;", name = "K3", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Document;"),
)
val Telegram1346DocumentIsMusicWebFingerprint = Fingerprint(
    definingClass = "Lw07;", name = "K3", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Document;"),
)

// Telegram / Telegram Web 13.4.6 (builds 74211 / 74219): ApplicationLoader's
// R8 startPushService entry points were verified in both clean APK DEX files.
// Android uses a.s()V; Web uses a.w()V. Keep them distinct from 13.4.4 names.
val Telegram1346StartPushServiceAndroidFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;",
    name = "s",
    returnType = "V",
    parameters = emptyList(),
    filters = listOf(methodCall(
        definingClass = "Landroid/content/Context;",
        name = "startService",
        returnType = "Landroid/content/ComponentName;",
    )),
)

val Telegram1346StartPushServiceWebFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;",
    name = "w",
    returnType = "V",
    parameters = emptyList(),
    filters = listOf(methodCall(
        definingClass = "Landroid/content/Context;",
        name = "startService",
        returnType = "Landroid/content/ComponentName;",
    )),
)

// ─── Premium ──────────────────────────────────────────────────────────────────
// StoriesControllerIsPremiumFingerprint is a legacy named-class candidate: controller return
// descriptors differ across Telegram and Web.




// Instruction audit: both methods return translations_*_enabled != "disabled".
// Their values are populated from app config; these hooks force the client-side
// feature gates open. Server-side eligibility / translation service responses are
// not changed by this patch.


// ─── Integrity bypass ─────────────────────────────────────────────────────────



// ─── Ads ──────────────────────────────────────────────────────────────────────
// UI ad fingerprints are retained candidates; named-method matches need body/caller validation.




// ─── Auto-update ──────────────────────────────────────────────────────────────
// Legacy UI/update names must not be redirected to obfuscated methods without body-level proof.


// Web: setNewAppVersionAvailable(TL_help_appUpdate)Z static


// ─── No-forwards controller/message targets ───────────────────────────────────





// ─── Channel restriction controller/message targets ───────────────────────────













// Telegram/Web channel-restriction targets. Identical historical/current descriptors are consolidated.














// The older 13.0.2 descriptor Ldj/e$c; is retained separately below.


// Telegram 13.0.3 build 71831 changed the standard UI fragment from ActionBar/s2 to ActionBar/r2.
// Telegram Web 13.0.3 build 71839 retains ActionBar/s2 but changed its final callback type from ie/e to je/e.







// ─── Anti-delete ──────────────────────────────────────────────────────────────

// Current 13.2.2 Telegram/Web storage deletion worker. The method reads the persisted
// `out` column while resolving IDs and later deletes from messages_v2/messages_topics.
// This is the correct storage-side ownership source for a future update-origin-scoped
// anti-delete filter; it is deliberately not patched globally because this worker is also
// reused by user-initiated/local deletion paths.


// It resolves the same `out` column and performs the corresponding message/topic deletes.




// deleteMessagesByPush(J, ArrayList, J)V method. The equivalent push-deletion
// worker is the verified synthetic method below: its body schedules a UI runnable,
// calls MessagesStorage.deletePushMessages(J, ArrayList), then
// MessagesStorage.markMessagesAsDeleted(J, ArrayList, Z, Z, I, I). Keep the
// named target above for Telegram/Web and any legacy build where its local body exists; use this exact


// Telegram and Telegram Web 13.0.2 declare this method locally with Lz/f;.




// ─── Anti-disappearing media ──────────────────────────────────────────────────




// Paresh uses this overload. The instance ()Z delegates to this,
// but targeting the static ensures we hit the actual implementation.





// ─── Download boost ───────────────────────────────────────────────────────────


// ─── Stories / translate / misc premium UI ────────────────────────────────────









// ─── VoiceToMusic ─────────────────────────────────────────────────────────────



// ─── Anti-disappearing media (additional) ────────────────────────────────────

// MessageObject.needDrawBluredPreview()Z — current method body verified in Telegram,

// ─── Anti-screenshot notification ─────────────────────────────────────────────

// SendMessagesHelper.sendScreenshotMessage(User,I,Message)V
// Notifies the other user when you screenshot a conversation.

// SecretChatHelper.sendScreenshotMessage(EncryptedChat,ArrayList,Message)V

// Telegram / Telegram Web 13.4.6 pull-down channel-switch completion handler.
// DEX audit: vr1.G4()V consumes the selected unread dialog and creates the replacement
// ChatActivity with Bundle key "pulled". Its only call sites are rn1.onTouchEvent()
// and the matching rn1 Runnable completion callback; both are pull-down gesture paths.
val Telegram1346ChannelSwitchCompletionAndroidFingerprint = Fingerprint(
    definingClass = "Lvr1;", name = "G4", returnType = "V", parameters = emptyList(),
    filters = listOf(
        string("pulled"),
        string("dialog_filter_id"),
        string("dialog_folder_id"),
        methodCall(
            definingClass = "Landroid/os/BaseBundle;",
            name = "putBoolean", returnType = "V",
            parameters = listOf("Ljava/lang/String;", "Z"),
        ),
    ),
)
// Android and Web 13.4.6 use the same R8 owner, descriptor and method body.
val Telegram1346ChannelSwitchCompletionWebFingerprint =
    Telegram1346ChannelSwitchCompletionAndroidFingerprint

// Telegram / Telegram Web 13.4.6 Stories read-receipt sender (builds 74211 / 74219).
// The sender also updates local max_read_id and story notification state. The patch
// suppresses only the ConnectionsManager.sendRequest call, preserving those local updates.
val Telegram1346StoriesReadReceiptAndroidFingerprint = Fingerprint(
    definingClass = "Lp1b;", name = "X", returnType = "Z",
    parameters = listOf(
        "Lorg/telegram/tgnet/tl/TL_stories\$PeerStories;",
        "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;",
        "Z",
    ),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/tl/TL_stories\$TL_stories_readStories;",
            name = "<init>", returnType = "V", parameters = emptyList(),
        ),
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLObject;", "Lorg/telegram/tgnet/RequestDelegate;"),
        ),
    ),
)
val Telegram1346StoriesReadReceiptWebFingerprint = Fingerprint(
    definingClass = "Lp2b;", name = "X", returnType = "Z",
    parameters = listOf(
        "Lorg/telegram/tgnet/tl/TL_stories\$PeerStories;",
        "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;",
        "Z",
    ),
    filters = listOf(
        methodCall(
            definingClass = "Lorg/telegram/tgnet/tl/TL_stories\$TL_stories_readStories;",
            name = "<init>", returnType = "V", parameters = emptyList(),
        ),
        methodCall(
            definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
            name = "sendRequest", returnType = "I",
            parameters = listOf("Lorg/telegram/tgnet/TLObject;", "Lorg/telegram/tgnet/RequestDelegate;"),
        ),
    ),
)

// ─── Stories hide-read receipt flow: current targets ─────────────────────────
// Instruction sequence verified in Telegram 13.1.1 build 72371, Web 13.1.1 build 72379,
// Each method accepts (PeerStories, StoryItem, boolean), returns boolean, then calls
// processReadStories(JI)V, constructs TL_stories_readStories, and sends it via sendRequest.

// Legacy Stories owners are kept as a separate fingerprint and are not part of the current
// compatibility targets. This avoids silently treating an older obfuscated owner as current.

// ─── User no-forwards (missing from original set) ─────────────────────────────



// ─── Premium account count / device class (Killergram) ───────────────────────




// retained below as a legacy fallback; do not confuse the two method descriptors.



// MessagesController.getSponsoredMessages(J) — fetches sponsored msg cache entry

// ─── Copyright / restriction message bypass ───────────────────────────────────

// MessageObject.updateMessageText() — called at construction and on refresh.
// When getRestrictionReason returns non-null, this sets isRestrictedMessage=true
// and replaces messageText with the copyright string.
// Patching getRestrictionReason→null already prevents this, but patching
// updateMessageText directly gives belt-and-suspenders protection.

// DialogCell.buildLayout()V — calls getRestrictionReason twice; we use matchAll on the
// getRestrictionReason methodCall filter to find and neutralise both result registers.

// DialogCell.updateMessageThumbs()V — also calls getRestrictionReason

// MessagesController is present in the 13.0.2.0 APK. Keep this declaration separate from
// active paid-entitlement behavior; signature presence alone does not authorize patching it.


// ─── Legacy declarations restored from the original catalogue ──────────────────
// Kept to avoid breaking downstream imports. The instruction-level audit found that these old
// Do not wire them into active patches until a body-level replacement is confirmed.





















// ════════════════════════════════════════════════════════════════════════════════
// Privacy / telemetry fingerprints (merged from the 2026-10-04 instruction audit)
// ════════════════════════════════════════════════════════════════════════════════

/**
 * Instruction-audited privacy/telemetry fingerprints for Telegram/Web 13.1.1.
 *
 * Telegram/Web do not bundle Firebase Analytics or Crashlytics in their standard
 * DEX files. Their ApplicationLoader App Center entry points are no-op stubs in
 * the audited builds.
 */




// ════════════════════════════════════════════════════════════════════════════════
// These exact R8 targets are preferred by revised patches; legacy fingerprints above
// remain available as fallbacks for earlier Telegram/Web builds.
// ════════════════════════════════════════════════════════════════════════════════

// MessageObject: Telegram Android = mj; Telegram Web = hj.
private const val MESSAGE_OBJECT_NORMAL = "Lorg/telegram/messenger/mj;"
private const val MESSAGE_OBJECT_WEB = "Lorg/telegram/messenger/hj;"

// Current-build instance classifiers that feed the secret-media expiry/view-once path.

// Current-build MessageObject predicates retained for anti-disappearing media are
// the static TTL-based secret-media classifier m4(Message) and the two separately
// l4/A6 are used to guard the close-time expiry callback; m5/T7 gate viewer eligibility.
// The other
// candidates (n4, S5, h4, T4, n5) were inspected in the supplied 13.2.2 DEX and
// do not represent the labelled predicates: T4 reads voice transcription state;
// S5 reads dialog-bar preferences; n4 checks send/video processing age.

// Screenshot notification dispatchers independently verified in the supplied 13.2.2 APKs.
// Android and Web share the owner/name but their MessageObject descriptors differ.
// TL_messages_sendScreenshotNotification request.


// classes. Each target below is tied to the corresponding request or field semantics.

// static TTL classifier; A6() and T7() are the two instance secret-media/expiry
// gates, structurally matched to Telegram/Web l4() and m5(). C6() is deliberately
// not used: it checks send-state/date/video-processing age rather than media TTL.

// SecretMediaViewer close callbacks: Android/Web run SecretMediaViewer.o1 in

// an explicitly selected story; O1(J)V advances the maximum-read marker and
// sends the receipt when the next unread story is selected.

// Stories read receipt senders: wg/f5 (Android) and zg/d5 (Web). Each is
// verified by the TL_stories_readStories request construction and sendRequest
// call in its own current APK; keep them independent to avoid cross-build aliasing.

// Current controller methods: wp; (Android), sp; (Web).

// Current shared configuration, user configuration and file-load operation methods.
// Its body computes chunk size in q, concurrent request limits in s/t, and CDN part cap in v.


// Telegram Android/Web 13.2.2 current-account Premium predicate. The DEX body
// reads UserConfig.currentUser.premium; this is distinct from the controller's
// per-user predicate below and is required for account-level Premium UI/features.


// The current R8 MessagesController.update-array dispatcher. Its two
// delete-update list appends are handled separately from scheduled/ephemeral deletes.



// Telegram Web 13.2.2 build 73039: storage-side normal/private deletion worker.
// Restored verbatim from the earlier telegram-web-antidelete-repair.zip which
// the user confirmed fixed private-chat deletion.

// signature are stable across the three supplied APKs; the notification-controller
// call inside it is variant-specific and is validated by AntiDeletePatch.

// Android and Web 13.2.2 receive-content path on the same R8 EditText subclass.
// This is separate from onTextContextMenuItem: AndroidX can deliver rich ClipData
// directly through this method without invoking the context-menu override.

// DEX: androidx.appcompat.widget.l implements Ls0/b0 and receives Ls0/d;.


// Exact document-level music classifiers for the supplied three APKs.
// These are deliberately separate from MessageObject.isMusic(): the latter is a
// different API and does not accept a TLRPC.Document argument.

// The update-array dispatchers are fork/build-specific; do not reuse Android/Web

// Current 13.2.1 computes the certificate hash inline in ConnectionsManager.<init>(I).
val Telegram1346ConnectionManagerCertificateFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/tgnet/ConnectionsManager;",
    name = "<init>", returnType = "V", parameters = listOf("I"),
    filters = listOf(
        app.morphe.patcher.methodCall(
            definingClass = "Lorg/telegram/messenger/Utilities;",
            name = "f", returnType = "Ljava/lang/String;",
        ),
    ),
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList() ?: emptyList()
        instructions.indices.any { index ->
            val reference = (instructions[index] as? com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction)
                ?.reference as? com.android.tools.smali.dexlib2.iface.reference.MethodReference
            reference?.definingClass == "Lorg/telegram/messenger/Utilities;" &&
                reference.name == "f" && reference.parameterTypes == listOf("[B") &&
                reference.returnType == "Ljava/lang/String;" &&
                instructions.getOrNull(index + 1)?.opcode == com.android.tools.smali.dexlib2.Opcode.MOVE_RESULT_OBJECT
        }
    },
)

// in Utilities-adjacent helper m0.g2(). f2() is SHA-1 and must not be patched.
// ConnectionsManager invokes g2() directly while constructing its protocol config.

// Retained Telegram 13.3.1 R8 Settings row builders. These are static
// Fragment/list helpers and remain independent legacy fallbacks.

// Telegram Android/Web 13.4.0 current Settings row builders. These are
// instance methods: p0 is the Fragment and p1 is the row ArrayList.
// Retain the pre-13.4 R8 Application startup fingerprints as legacy fallbacks.
// These are not the current 13.4.0 Application class (which is a in both APKs).

// Telegram 13.4.0 uses the same Application descriptor in Android and Web APKs.

// Telegram 13.4.0 Morphe Settings runtime anchors. These are deliberately split by
// Android/Web: both APKs use the same Application class but have different R8 owners.
// These update-dispatch methods post didReceivedNewMessages (event ID 1) with
// the dialog id and per-dialog MessageObject list in the first two payload slots.
// Telegram 13.4.0 native send options default factories. Both forward p0 and
// the native COPY composer b0 dereference the options object via c(); null is unsafe.


// The 13.2.1.0 declarations above are intentionally retained unchanged as legacy
// fallbacks. Class names below were confirmed from the seven supplied DEX files.

// ─── Telegram / Telegram Web 13.3.1 (builds 73461 / 73469) ─────────────────────
// Independently extracted from the supplied APK DEX files. These are current
// target fingerprints; the pre-13.3.1 R8 and named legacy fingerprints above
// remain separate and are not repurposed.












// Telegram 13.4.0 story read receipt dispatchers. The implementation bodies
// construct TL_stories_readStories and preserve the boolean handled contract.


// Telegram Android 13.4.0 (build 73711). The update-array dispatcher was
// renamed and moved to e47.W3; Web 13.4.0 does not expose this handler in
// its DEX and is intentionally not aliased to this Android fingerprint.

// Telegram Android 13.4.0 screenshot action processor. The safe hook is the
// single outbound sendRequest call inside this method, not an early return:
// the same method processes other secret-chat actions and local state.


// Telegram Android 13.4.0 (build 73711): MessageObject's active instance
// classifier is bw6.k4(), and the SecretMediaViewer close callback remains
// o1 but its close method is now c(ZZ)Z. These are separate from Web.


// Telegram Android 13.4.0 (build 73711) classifiers/dispatchers.




// Telegram Android 13.4.0 (build 73711) content-restriction gates.




// Telegram 13.4.0 update cache: the R8 SharedConfig owner differs between
// Android and Web. Both fields are static TL_help_appUpdate references;
// matching only SPUT_OBJECT to these exact fields avoids touching unrelated
// request dispatch or update-related preferences.

// Telegram 13.4.0 FileLoadOperation.updateParams equivalents. The method
// names remain r()V, but Android and Web have distinct R8 class owners.
// In both APKs o and p are byte fields (not ints).


// checked against its own local DEX class_data and complete method descriptor.

// Update dispatchers and their per-dialog delete maps.

// MESSAGE_DELETED push route: the false-flag and true-flag callbacks both remain

// 13.4.1 Web local delete worker. It is kept separate from the update-array
// dispatcher and is only used by the Web-specific storage guard.

// Main message/update notification dispatchers used by Morphe's observer.

// NotificationCenter profiles (Android and Web have independent owner/delegate types).

// MessageObject and SendMessagesHelper native methods.

// Current content, privacy and premium helpers.

// Update-object cache static stores; the field types and write opcodes are exact.



val Telegram1341MessageObjectAndroidOwnerFieldFingerprint = fieldAccess(
    definingClass = "Lmy6;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1341MessageObjectAndroidTextFieldFingerprint = fieldAccess(
    definingClass = "Lmy6;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1341MessageObjectWebOwnerFieldFingerprint = fieldAccess(
    definingClass = "Lny6;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1341MessageObjectWebTextFieldFingerprint = fieldAccess(
    definingClass = "Lny6;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)


// Telegram / Telegram Web 13.4.2 exact DEX profiles (builds 73941 / 73949).
// Kept separate from 13.4.1 so older targets retain their independently audited maps.
val Telegram1342MessageObjectAndroidOwnerFieldFingerprint = fieldAccess(
    definingClass = "Ljz6;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1342MessageObjectAndroidTextFieldFingerprint = fieldAccess(
    definingClass = "Ljz6;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1342MessageObjectWebOwnerFieldFingerprint = fieldAccess(
    definingClass = "Llz6;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1342MessageObjectWebTextFieldFingerprint = fieldAccess(
    definingClass = "Llz6;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)


// Remaining 13.4.2 patch targets verified from the two supplied DEX sets.




// Telegram / Telegram Web 13.4.3 exact DEX profiles (builds 74031 / 74039).
// These remain separate from 13.4.2 because R8 owner classes changed again.
val Telegram1343MessageObjectAndroidOwnerFieldFingerprint = fieldAccess(
    definingClass = "Lyz6;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1343MessageObjectAndroidTextFieldFingerprint = fieldAccess(
    definingClass = "Lyz6;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1343MessageObjectWebOwnerFieldFingerprint = fieldAccess(
    definingClass = "Ld07;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1343MessageObjectWebTextFieldFingerprint = fieldAccess(
    definingClass = "Ld07;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)

// Telegram 13.4.3 build 74031 / Web 74039: controller hooks re-mapped by R8.
// Keep these distinct from the 13.4.2 fingerprints above; the method semantics
// were checked against both supplied 13.4.3 DEX files.


// Telegram 13.4.3 Settings-list row models, verified against both clean APK DEX files.




// Telegram Android 13.4.4 native Settings row binder. The image is set before
// Lh5a.updateColors(), which can reapply Telegram's accent tint.

// Telegram Web 13.4.4 Settings row binder. Its updateColors() call reapplies
// the native blue tint after setImageResource(), so Morphe's drawable must be
// reapplied after that exact call. Verified in Web build 74079.

// Telegram / Telegram Web 13.4.4 exact send-helper DEX profiles
// Builds 74071 / 74079. These descriptors were read from the supplied APK
// method tables; they are separate from 13.4.3 so legacy maps remain intact.

// Telegram / Telegram Web 13.4.4 (Normal build 74071 / Web build 74079).
// Verified against the supplied 13.4.4 DEX: update-array delete-ID aggregation,
// delete-map storage, notification dispatch, push handler and Web storage guard.

// 13.4.4 SecretChatHelper.processPendingEncMessages()V, Android 74071 and Web 74079.
// Obfuscated owners and pending-list field audited in SysAdminDoc/HushTelegram commit
// ba3635e3194e0e6a794a704884de76b1d05adaf7. The first instruction is validated again
// by the patch before inserting the hook; the fingerprint alone is not treated as proof.

// Telegram / Telegram Web 13.4.4 channel/content restriction predicates.
// Owners and descriptors verified against Normal build 74071 and Web build 74079.

// Telegram / Telegram Web 13.4.4 no-forwards predicates.

// Telegram / Telegram Web 13.4.4 sendTyping dispatchers.
// Telegram / Telegram Web 13.4.6 sendTyping dispatcher (builds 74211 / 74219).
// Both APKs declare the same parameter/return signature but use different owners.
val Telegram1346SendTypingAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "R4", returnType = "Z",
    parameters = listOf("I", "I", "J", "J", "Ljava/lang/String;"),
)
val Telegram1346SendTypingWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "R4", returnType = "Z",
    parameters = listOf("I", "I", "J", "J", "Ljava/lang/String;"),
)

// Telegram / Telegram Web 13.4.6 screenshot action dispatchers (74211 / 74219).
// These are action-processing methods; only the network request invoke is removed.

// Telegram / Telegram Web 13.4.6 story-read receipt dispatcher (74211 / 74219).
// X(PeerStories, StoryItem, Z)Z performs local read-state mutation and sends
// TL_stories_readStories; the existing patch's true early return bypasses both.


// Telegram / Telegram Web 13.4.4 sponsored-message cache loaders.
// Telegram / Telegram Web 13.4.6 sponsored-message cache loaders (74211 / 74219).
// N1(J) returns a cache wrapper; Remove Ads suppresses only its sendRequest call.
val Telegram1346GetSponsoredMessagesAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "N1", returnType = "Lu87;", parameters = listOf("J"),
)
val Telegram1346GetSponsoredMessagesWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "N1", returnType = "La97;", parameters = listOf("J"),
)


// Telegram / Telegram Web 13.4.4 premium predicates and UserConfig state.

// Telegram / Telegram Web 13.4.4 Stories read-receipt dispatchers.
// Both methods construct TL_stories_readStories and call ConnectionsManager.sendRequest.

// Telegram / Telegram Web 13.4.4 SecretMediaViewer close handlers.
// The close callback remains c(ZZ)Z; DEX inspection verified active g0 and callback o1 fields.

// Telegram / Telegram Web 13.4.4 Morphe Settings entry and runtime selectors.
// The Android profile uses UserConfig La4c; the Web profile uses Le5c.
// Normal Settings rows are produced by Lln8.I(ActionBar)[Lkn8;; Web rows by Lj6a.a0(ArrayList).
// Telegram 13.4.6 Android/Web exact DEX fingerprints (74211 / 74219).
// ProfileActivity is the Settings home screen in these builds: p4 builds its row
// positions, I2 dispatches row clicks, and the platform-specific adapters bind rows.
val Telegram1346ProfileActivityCreateViewAndroidFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "createView",
    returnType = "Landroid/view/View;", parameters = listOf("Landroid/content/Context;"),
    filters = listOf(fieldAccess(definingClass = "La6c;", name = "n", type = "J", opcode = Opcode.IGET_WIDE)),
)
val Telegram1346ProfileActivityCreateViewWebFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "createView",
    returnType = "Landroid/view/View;", parameters = listOf("Landroid/content/Context;"),
    filters = listOf(fieldAccess(definingClass = "Le7c;", name = "n", type = "J", opcode = Opcode.IGET_WIDE)),
)
val Telegram1346ProfileActivityUserIdFieldFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "createView",
    returnType = "Landroid/view/View;", parameters = listOf("Landroid/content/Context;"),
    filters = listOf(fieldAccess(definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "e1", type = "J", opcode = Opcode.IGET_WIDE)),
)
val Telegram1346ProfileActivitySettingsBuilderFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "p4",
    returnType = "V", parameters = emptyList(),
)
val Telegram1346ProfileActivitySettingsClickFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/ui/ProfileActivity;", name = "I2",
    returnType = "V",
    parameters = listOf("Landroid/content/Context;", "J", "Landroid/view/View;", "I", "F", "F"),
)
val Telegram1346ProfileSettingsRowTypeAndroidFingerprint = Fingerprint(
    definingClass = "Lxo8;", name = "d", returnType = "I", parameters = listOf("I"),
)
val Telegram1346ProfileSettingsRowTypeWebFingerprint = Fingerprint(
    definingClass = "Lip8;", name = "d", returnType = "I", parameters = listOf("I"),
)
val Telegram1346ProfileSettingsRowBindAndroidFingerprint = Fingerprint(
    definingClass = "Lxo8;", name = "t", returnType = "V", parameters = listOf("La59;", "I"),
)
val Telegram1346ProfileSettingsRowBindWebFingerprint = Fingerprint(
    definingClass = "Lip8;", name = "t", returnType = "V", parameters = listOf("Lj59;", "I"),
)
val Telegram1346ApplicationOnCreateFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;", name = "onCreate",
    returnType = "V", parameters = emptyList(),
)
val Telegram1346NotificationCenterAndroidGetInstanceFingerprint = Fingerprint(
    definingClass = "Ltk7;", name = "f", returnType = "Ltk7;", parameters = listOf("I"),
)
val Telegram1346NotificationCenterAndroidAddObserverFingerprint = Fingerprint(
    definingClass = "Ltk7;", name = "a", returnType = "V", parameters = listOf("Lpk7;", "I"),
)
val Telegram1346NotificationCenterAndroidDelegateFingerprint = Fingerprint(
    definingClass = "Lpk7;", name = "didReceivedNotification", returnType = "V",
    parameters = listOf("I", "I", "[Ljava/lang/Object;"),
)
val Telegram1346NotificationCenterAndroidPostFingerprint = Fingerprint(
    definingClass = "Ltk7;", name = "k", returnType = "V", parameters = listOf("I", "[Ljava/lang/Object;"),
)
val Telegram1346NotificationCenterWebGetInstanceFingerprint = Fingerprint(
    definingClass = "Lzk7;", name = "f", returnType = "Lzk7;", parameters = listOf("I"),
)
val Telegram1346NotificationCenterWebAddObserverFingerprint = Fingerprint(
    definingClass = "Lzk7;", name = "a", returnType = "V", parameters = listOf("Lvk7;", "I"),
)
val Telegram1346NotificationCenterWebDelegateFingerprint = Fingerprint(
    definingClass = "Lvk7;", name = "didReceivedNotification", returnType = "V",
    parameters = listOf("I", "I", "[Ljava/lang/Object;"),
)
val Telegram1346NotificationCenterWebPostFingerprint = Fingerprint(
    definingClass = "Lzk7;", name = "k", returnType = "V", parameters = listOf("I", "[Ljava/lang/Object;"),
)
val Telegram1346MessageObjectAndroidOwnerFieldFingerprint = fieldAccess(
    definingClass = "Ls07;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1346MessageObjectAndroidTextFieldFingerprint = fieldAccess(
    definingClass = "Ls07;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1346MessageObjectWebOwnerFieldFingerprint = fieldAccess(
    definingClass = "Lw07;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1346MessageObjectWebTextFieldFingerprint = fieldAccess(
    definingClass = "Lw07;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1346MessageObjectAndroidCanForwardFingerprint = Fingerprint(
    definingClass = "Ls07;", name = "w", returnType = "Z", parameters = emptyList(),
)
val Telegram1346MessageObjectWebCanForwardFingerprint = Fingerprint(
    definingClass = "Lw07;", name = "w", returnType = "Z", parameters = emptyList(),
)
val Telegram1346AccountInstanceAndroidFactoryFingerprint = Fingerprint(
    definingClass = "Lh5;", name = "a", returnType = "Lh5;", parameters = listOf("I"),
)
val Telegram1346AccountInstanceWebFactoryFingerprint = Fingerprint(
    definingClass = "Li5;", name = "a", returnType = "Li5;", parameters = listOf("I"),
)
val Telegram1346SendHelperAndroidInstanceFingerprint = Fingerprint(
    definingClass = "Lh4a;", name = "B", returnType = "Lh4a;", parameters = listOf("I"),
)
val Telegram1346SendHelperWebInstanceFingerprint = Fingerprint(
    definingClass = "Lh5a;", name = "B", returnType = "Lh5a;", parameters = listOf("I"),
)
val Telegram1346SendHelperAndroidForwardFingerprint = Fingerprint(
    definingClass = "Lh4a;", name = "p0", returnType = "I",
    parameters = listOf("Ljava/util/ArrayList;", "J", "Z", "Z", "Z", "I", "I", "Ls07;", "I", "J", "J", "Ld37;"),
)
val Telegram1346SendHelperWebForwardFingerprint = Fingerprint(
    definingClass = "Lh5a;", name = "p0", returnType = "I",
    parameters = listOf("Ljava/util/ArrayList;", "J", "Z", "Z", "Z", "I", "I", "Lw07;", "I", "J", "J", "Li37;"),
)
val Telegram1346ForwardOptionsAndroidDefaultFingerprint = Fingerprint(
    definingClass = "Ld37;", name = "a", returnType = "Ld37;", parameters = emptyList(),
)
val Telegram1346ForwardOptionsWebDefaultFingerprint = Fingerprint(
    definingClass = "Li37;", name = "a", returnType = "Li37;", parameters = emptyList(),
)
val Telegram1346SendHelperAndroidCopyFingerprint = Fingerprint(
    definingClass = "Lh4a;", name = "b0", returnType = "V",
    parameters = listOf("Ls07;", "J", "J", "J", "Ld37;"),
)
val Telegram1346SendHelperWebCopyFingerprint = Fingerprint(
    definingClass = "Lh5a;", name = "b0", returnType = "V",
    parameters = listOf("Lw07;", "J", "J", "J", "Li37;"),
)
val Telegram1346SendHelperAndroidCopySendFingerprint = Fingerprint(
    definingClass = "Lh4a;", name = "q0", returnType = "V", parameters = listOf("Lf4a;"),
)
val Telegram1346SendHelperWebCopySendFingerprint = Fingerprint(
    definingClass = "Lh5a;", name = "q0", returnType = "V", parameters = listOf("Lf5a;"),
)
val Telegram1346SendHelperAndroidTextCopyFingerprint = Fingerprint(
    definingClass = "Lh4a;", name = "Z", returnType = "V",
    parameters = listOf("Lh5;", "Ljava/lang/CharSequence;", "J", "J", "Z", "I", "I"),
)
val Telegram1346SendHelperWebTextCopyFingerprint = Fingerprint(
    definingClass = "Lh5a;", name = "Z", returnType = "V",
    parameters = listOf("Li5;", "Ljava/lang/CharSequence;", "J", "J", "Z", "I", "I"),
)

// Native main Settings-page row builder and click dispatcher (13.4.4).
// These are distinct from Lln8/Lun8's settings-search row catalogue.

val Telegram1344MessageObjectAndroidOwnerFieldFingerprint = fieldAccess(
    definingClass = "Lzz6;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1344MessageObjectAndroidTextFieldFingerprint = fieldAccess(
    definingClass = "Lzz6;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1344MessageObjectWebOwnerFieldFingerprint = fieldAccess(
    definingClass = "Le07;", name = "k", type = "Lorg/telegram/tgnet/TLRPC\$Message;", opcode = Opcode.IGET_OBJECT,
)
val Telegram1344MessageObjectWebTextFieldFingerprint = fieldAccess(
    definingClass = "Le07;", name = "v", type = "Ljava/lang/CharSequence;", opcode = Opcode.IGET_OBJECT,
)

// Telegram Android 13.4.4 (74071) persists the update object in Lj8a.e1.
// This exact DEX field write is retained separately from the 13.4.3 profile.

// Telegram Web 13.4.4 update banner and progress views.

// Telegram / Telegram Web 13.4.4 integrity callback and certificate constructor.

// Telegram / Telegram Web 13.4.4 initial auth.sendCode CodeSettings builders.

// Telegram / Telegram Web 13.4.4 BuildVars: APP_ID is byte-sized, APP_HASH is a String.

// Telegram 13.4.4 APP_ID is stored in BuildVars as a byte, but the API ID
// registered at my.telegram.org is a 32-bit integer. These fingerprints cover
// every byte-field read that feeds auth requests, Firebase/passkey login, native
// ConnectionsManager initialization, and diagnostic strings. The credentials
// patch replaces all six reads per APK with full-width constants.

// Telegram 13.4.4 Android/Web FileLoadOperation updateParams()V.


val Telegram1346TranslationsManualAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "N2", returnType = "Z", parameters = emptyList(),
)
val Telegram1346TranslationsManualWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "N2", returnType = "Z", parameters = emptyList(),
)
val Telegram1346TranslationsAutoAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "M2", returnType = "Z", parameters = emptyList(),
)
val Telegram1346TranslationsAutoWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "M2", returnType = "Z", parameters = emptyList(),
)
val Telegram1346DevicePerformanceClassAndroidFingerprint = Fingerprint(
    definingClass = "Lgaa;", name = "o", returnType = "I", parameters = emptyList(),
)
val Telegram1346DevicePerformanceClassWebFingerprint = Fingerprint(
    definingClass = "Lgba;", name = "o", returnType = "I", parameters = emptyList(),
)
