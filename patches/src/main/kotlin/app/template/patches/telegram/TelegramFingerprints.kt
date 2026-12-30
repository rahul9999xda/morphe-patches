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
// descriptors differ across Telegram and Web.

// Instruction audit: both methods return translations_*_enabled != "disabled".
// Their values are populated from app config; these hooks force the client-side
// feature gates open. Server-side eligibility / translation service responses are
// not changed by this patch.

// ─── Integrity bypass ─────────────────────────────────────────────────────────

// ─── Ads ──────────────────────────────────────────────────────────────────────
// UI ad fingerprints are retained candidates; named-method matches need body/caller validation.

// ─── Auto-update ──────────────────────────────────────────────────────────────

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

// compatibility targets. This avoids silently treating an older obfuscated owner as current.

// ─── User no-forwards (missing from original set) ─────────────────────────────

// ─── Premium account count / device class (Killergram) ───────────────────────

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

// Kept to avoid breaking downstream imports. The instruction-level audit found that these old
// Do not wire them into active patches until a body-level replacement is confirmed.

// Privacy / telemetry fingerprints (merged from the 2026-10-04 instruction audit)

/**
 * Instruction-audited privacy/telemetry fingerprints for Telegram/Web 13.1.1.
 *
 * Telegram/Web do not bundle Firebase Analytics or Crashlytics in their standard
 * DEX files. Their ApplicationLoader App Center entry points are no-op stubs in
 * the audited builds.
 */

// remain available as fallbacks for earlier Telegram/Web builds.

// MessageObject: Telegram Android = mj; Telegram Web = hj.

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

// delete-update list appends are handled separately from scheduled/ephemeral deletes.

// Telegram Web 13.2.2 build 73039: storage-side normal/private deletion worker.
// Restored verbatim from the earlier telegram-web-antidelete-repair.zip which
// the user confirmed fixed private-chat deletion.

// signature are stable across the three supplied APKs; the notification-controller
// call inside it is variant-specific and is validated by AntiDeletePatch.

// This is separate from onTextContextMenuItem: AndroidX can deliver rich ClipData
// directly through this method without invoking the context-menu override.

// DEX: androidx.appcompat.widget.l implements Ls0/b0 and receives Ls0/d;.

// Exact document-level music classifiers for the supplied three APKs.
// These are deliberately separate from MessageObject.isMusic(): the latter is a
// different API and does not accept a TLRPC.Document argument.

// The update-array dispatchers are fork/build-specific; do not reuse Android/Web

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

// instance methods: p0 is the Fragment and p1 is the row ArrayList.

// These update-dispatch methods post didReceivedNewMessages (event ID 1) with
// the dialog id and per-dialog MessageObject list in the first two payload slots.
// the native COPY composer b0 dereference the options object via c(); null is unsafe.

// fallbacks. Class names below were confirmed from the seven supplied DEX files.

// Independently extracted from the supplied APK DEX files. These are current
// remain separate and are not repurposed.

// construct TL_stories_readStories and preserve the boolean handled contract.

// its DEX and is intentionally not aliased to this Android fingerprint.

// single outbound sendRequest call inside this method, not an early return:
// the same method processes other secret-chat actions and local state.

// classifier is bw6.k4(), and the SecretMediaViewer close callback remains
// o1 but its close method is now c(ZZ)Z. These are separate from Web.

// Android and Web. Both fields are static TL_help_appUpdate references;
// matching only SPUT_OBJECT to these exact fields avoids touching unrelated
// request dispatch or update-related preferences.

// In both APKs o and p are byte fields (not ints).

// checked against its own local DEX class_data and complete method descriptor.

// Update dispatchers and their per-dialog delete maps.

// MESSAGE_DELETED push route: the false-flag and true-flag callbacks both remain

// dispatcher and is only used by the Web-specific storage guard.

// Main message/update notification dispatchers used by Morphe's observer.

// NotificationCenter profiles (Android and Web have independent owner/delegate types).

// MessageObject and SendMessagesHelper native methods.

// Current content, privacy and premium helpers.

// Update-object cache static stores; the field types and write opcodes are exact.

// Lh5a.updateColors(), which can reapply Telegram's accent tint.

// the native blue tint after setImageResource(), so Morphe's drawable must be
// reapplied after that exact call. Verified in Web build 74079.

// Builds 74071 / 74079. These descriptors were read from the supplied APK

// delete-map storage, notification dispatch, push handler and Web storage guard.

// Obfuscated owners and pending-list field audited in SysAdminDoc/HushTelegram commit
// ba3635e3194e0e6a794a704884de76b1d05adaf7. The first instruction is validated again
// by the patch before inserting the hook; the fingerprint alone is not treated as proof.

// Owners and descriptors verified against Normal build 74071 and Web build 74079.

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

// Telegram / Telegram Web 13.4.6 sponsored-message cache loaders (74211 / 74219).
// N1(J) returns a cache wrapper; Remove Ads suppresses only its sendRequest call.
val Telegram1346GetSponsoredMessagesAndroidFingerprint = Fingerprint(
    definingClass = "Lx87;", name = "N1", returnType = "Lu87;", parameters = listOf("J"),
)
val Telegram1346GetSponsoredMessagesWebFingerprint = Fingerprint(
    definingClass = "Ld97;", name = "N1", returnType = "La97;", parameters = listOf("J"),
)

// Both methods construct TL_stories_readStories and call ConnectionsManager.sendRequest.

// The close callback remains c(ZZ)Z; DEX inspection verified active g0 and callback o1 fields.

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
// Telegram 13.4.6 native Settings home list. The row builder creates the
// SettingsAccount/Chat/Privacy entries; the click dispatcher consumes the native
// Lh3c/Lg4c row model. ProfileActivity is a separate profile surface.
val Telegram1346NativeSettingsBuilderAndroidFingerprint = Fingerprint(
    definingClass = "Lh7a;", name = "b0", returnType = "V",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1346NativeSettingsBuilderWebFingerprint = Fingerprint(
    definingClass = "Lg8a;", name = "b0", returnType = "V",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1346NativeSettingsClickAndroidFingerprint = Fingerprint(
    definingClass = "Lh7a;", name = "i0", returnType = "V",
    parameters = listOf("Lh3c;"),
)
val Telegram1346NativeSettingsClickWebFingerprint = Fingerprint(
    definingClass = "Lg8a;", name = "i0", returnType = "V",
    parameters = listOf("Lg4c;"),
)
val Telegram1346NativeSettingsRowFactoryAndroidFingerprint = Fingerprint(
    definingClass = "Ld7a;", name = "i", returnType = "Lh3c;",
    parameters = listOf("I", "I", "I", "I", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;"),
)
val Telegram1346NativeSettingsRowFactoryWebFingerprint = Fingerprint(
    definingClass = "Lc8a;", name = "i", returnType = "Lg4c;",
    parameters = listOf("I", "I", "I", "I", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;"),
)
val Telegram1346NativeSettingsRowBinderAndroidFingerprint = Fingerprint(
    definingClass = "Ld7a;", name = "b", returnType = "V",
    parameters = listOf("Landroid/view/View;", "Lh3c;", "Z", "Lq4c;", "Lv4c;"),
)
val Telegram1346NativeSettingsRowBinderWebFingerprint = Fingerprint(
    definingClass = "Lc8a;", name = "b", returnType = "V",
    parameters = listOf("Landroid/view/View;", "Lg4c;", "Z", "Lp5c;", "Lu5c;"),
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

// These are distinct from Lln8/Lun8's settings-search row catalogue.

// registered at my.telegram.org is a 32-bit integer. These fingerprints cover
// every byte-field read that feeds auth requests, Firebase/passkey login, native
// ConnectionsManager initialization, and diagnostic strings. The credentials
// patch replaces all six reads per APK with full-width constants.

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


// Telegram / Telegram Web 13.5.0 build 74941 / 74949.
// FileLoadOperation.r() recalculates the active chunk and part limits after u().
// The independent Android/Web owners are retained to avoid R8 cross-profile aliasing.
val Telegram1350FileLoadOperationUpdateParamsAndroidFingerprint = Fingerprint(
    definingClass = "La94;", name = "r", returnType = "V", parameters = emptyList(),
    filters = listOf(
        methodCall(definingClass = "La94;", name = "u", returnType = "V", parameters = emptyList()),
        fieldAccess(definingClass = "La94;", name = "o", type = "I", opcode = Opcode.IGET),
        fieldAccess(definingClass = "La94;", name = "p", type = "B", opcode = Opcode.IGET_BYTE),
        fieldAccess(definingClass = "La94;", name = "q", type = "B", opcode = Opcode.IGET_BYTE),
        fieldAccess(definingClass = "La94;", name = "i0", type = "I", opcode = Opcode.IPUT),
        fieldAccess(definingClass = "La94;", name = "j0", type = "I", opcode = Opcode.IPUT),
    ),
)
val Telegram1350FileLoadOperationUpdateParamsWebFingerprint = Fingerprint(
    definingClass = "Lb94;", name = "r", returnType = "V", parameters = emptyList(),
    filters = listOf(
        methodCall(definingClass = "Lb94;", name = "u", returnType = "V", parameters = emptyList()),
        fieldAccess(definingClass = "Lb94;", name = "o", type = "I", opcode = Opcode.IGET),
        fieldAccess(definingClass = "Lb94;", name = "p", type = "B", opcode = Opcode.IGET_BYTE),
        fieldAccess(definingClass = "Lb94;", name = "q", type = "B", opcode = Opcode.IGET_BYTE),
        fieldAccess(definingClass = "Lb94;", name = "i0", type = "I", opcode = Opcode.IPUT),
        fieldAccess(definingClass = "Lb94;", name = "j0", type = "I", opcode = Opcode.IPUT),
    ),
)


// Telegram / Telegram Web 13.5.0 Stories read-receipt sender (builds 74941 / 74949).
// X() updates local max_read_id and notification state, then sends stories.readStories.
// Keep Android and Web peer-model descriptors separate.
val Telegram1350StoriesReadReceiptAndroidFingerprint = Fingerprint(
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
val Telegram1350StoriesReadReceiptWebFingerprint = Fingerprint(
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
val Telegram1350SendTypingFingerprint = Fingerprint(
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
val Telegram1350LoginCodeSettingsAndroidFingerprint = Fingerprint(
    definingClass = "Lxf6;", name = "h", parameters = listOf("Ljava/lang/String;"), returnType = "V",
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList().orEmpty()
        val firebaseWrites = instructions.count { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.IPUT_BOOLEAN &&
                field?.name == "allow_firebase" && field.type == "Z"
        }
        firebaseWrites == 2 && instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            field?.name == "logout_tokens" && field.type == "Ljava/util/ArrayList;"
        }
    },
)
val Telegram1350LoginCodeSettingsWebFingerprint = Fingerprint(
    definingClass = "Lbg6;", name = "h", parameters = listOf("Ljava/lang/String;"), returnType = "V",
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList().orEmpty()
        val firebaseWrites = instructions.count { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            instruction.opcode == Opcode.IPUT_BOOLEAN &&
                field?.name == "allow_firebase" && field.type == "Z"
        }
        firebaseWrites == 2 && instructions.any { instruction ->
            val field = (instruction as? ReferenceInstruction)?.reference as? FieldReference
            field?.name == "logout_tokens" && field.type == "Ljava/util/ArrayList;"
        }
    },
)


// Telegram / Telegram Web 13.5.0 sponsored-message cache loader.
// R1(J) returns the cache wrapper and sends messages.getSponsoredMessages only
// when cache refresh is required. The request is suppressed in the patch, not
// the cache wrapper, so existing cached state and callers remain valid.
val Telegram1350GetSponsoredMessagesFingerprint = Fingerprint(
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
val Telegram1350DocumentIsMusicAndroidFingerprint = Fingerprint(
    definingClass = "Lg27;", name = "W3", returnType = "Z",
    parameters = listOf("Lorg/telegram/tgnet/TLRPC\$Document;"),
    filters = listOf(
        fieldAccess(
            definingClass = "Lorg/telegram/tgnet/TLRPC\$DocumentAttribute;",
            name = "voice", type = "Z", opcode = Opcode.IGET_BOOLEAN,
        ),
    ),
)
val Telegram1350DocumentIsMusicWebFingerprint = Fingerprint(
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
val Telegram1350ChatNoForwardsAndroidFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "q2", returnType = "Z",
    parameters = listOf("Lnib;"),
    filters = listOf(fieldAccess(definingClass = "Lnib;", name = "noforwards", type = "Z", opcode = Opcode.IGET_BOOLEAN)),
)
val Telegram1350ChatNoForwardsWebFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "q2", returnType = "Z",
    parameters = listOf("Lkjb;"),
    filters = listOf(fieldAccess(definingClass = "Lkjb;", name = "noforwards", type = "Z", opcode = Opcode.IGET_BOOLEAN)),
)


// Telegram / Telegram Web 13.5.0 app-update request dispatchers.
// Android uses Lpid; and Web uses Lpjd; for help.getAppUpdate.
val Telegram1350AppUpdateRequestAndroidFingerprint = Fingerprint(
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
val Telegram1350AppUpdateRequestWebFingerprint = Fingerprint(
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
val Telegram1350CheckPromoInfoInternalFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "L", returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(string("nextPromoInfoCheckTime")),
)


// Telegram / Telegram Web 13.5.0 screenshot-notification sender.
// j0 creates messages.sendScreenshotNotification and passes it to the per-profile
// send helper. The helper invocation is isolated by its exact typed signature.
val Telegram1350ScreenshotAndroidFingerprint = Fingerprint(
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
val Telegram1350ScreenshotWebFingerprint = Fingerprint(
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
val Telegram1350ChannelSwitchCompletionAndroidFingerprint = Fingerprint(
    definingClass = "Lori1;", name = "M4", returnType = "V", parameters = emptyList(),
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
val Telegram1350ChannelSwitchCompletionWebFingerprint = Fingerprint(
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
val Telegram1350ProcessUpdateArrayAndroidFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "e4", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Z", "I"),
    filters = listOf(
        fieldAccess(definingClass = "Ldic;", name = "messages", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
        fieldAccess(definingClass = "Laic;", name = "messages", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
    ),
)
val Telegram1350ProcessUpdateArrayWebFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "e4", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Ljava/util/ArrayList;", "Z", "I"),
    filters = listOf(
        fieldAccess(definingClass = "Lbjc;", name = "messages", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
        fieldAccess(definingClass = "Lyic;", name = "messages", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
    ),
)
val Telegram1350DeleteMapGetAndroidFingerprint = Fingerprint(definingClass = "Lfg6;", name = "f", returnType = "Ljava/lang/Object;", parameters = listOf("J"))
val Telegram1350DeleteMapRemoveAndroidFingerprint = Fingerprint(definingClass = "Lfg6;", name = "l", returnType = "V", parameters = listOf("J"))
val Telegram1350DeleteMapGetWebFingerprint = Fingerprint(definingClass = "Ljg6;", name = "f", returnType = "Ljava/lang/Object;", parameters = listOf("J"))
val Telegram1350DeleteMapRemoveWebFingerprint = Fingerprint(definingClass = "Ljg6;", name = "l", returnType = "V", parameters = listOf("J"))
val Telegram1350PushRemoteMessageDeleteParserAndroidFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/PushListenerController;",
    name = "lambda\$processRemoteMessage\$6", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "J"),
    filters = listOf(
        string("MESSAGE_DELETED"),
        methodCall("Luo7;", "M", "V", listOf("Lfg6;", "Z")),
        methodCall("Lra7;", "a0", "V", listOf("J", "J", "Ljava/util/ArrayList;")),
    ),
)
val Telegram1350PushRemoteMessageDeleteParserWebFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/PushListenerController;",
    name = "lambda\$processRemoteMessage\$6", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "J"),
    filters = listOf(
        string("MESSAGE_DELETED"),
        methodCall("Lwo7;", "M", "V", listOf("Ljg6;", "Z")),
        methodCall("Lra7;", "a0", "V", listOf("J", "J", "Ljava/util/ArrayList;")),
    ),
)
val Telegram1350SecretChatDeleteQueueAndroidFingerprint = Fingerprint(
    definingClass = "Lov9;", name = "m", returnType = "V", parameters = emptyList(),
    filters = listOf(fieldAccess(definingClass = "Lov9;", name = "h", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT)),
)
val Telegram1350SecretChatDeleteQueueWebFingerprint = Fingerprint(
    definingClass = "Ljw9;", name = "m", returnType = "V", parameters = emptyList(),
    filters = listOf(fieldAccess(definingClass = "Ljw9;", name = "h", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT)),
)


// Telegram / Telegram Web 13.5.0 BuildVars API credential storage.
val Telegram1350BuildVarsAndroidStaticInitializerFingerprint = Fingerprint(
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
val Telegram1350BuildVarsWebStaticInitializerFingerprint = Fingerprint(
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
val Telegram1350BuildVarsApiIdReadAndroidFingerprint = Fingerprint(
    filters = listOf(fieldAccess(definingClass = "Lvy0;", name = "d", type = "B", opcode = Opcode.SGET_BYTE)),
)
val Telegram1350BuildVarsApiIdReadWebFingerprint = Fingerprint(
    filters = listOf(fieldAccess(definingClass = "Luy0;", name = "d", type = "B", opcode = Opcode.SGET_BYTE)),
)


// Telegram / Telegram Web 13.5.0 certificate hash source in ConnectionsManager.
val Telegram1350ConnectionManagerCertificateFingerprint = Fingerprint(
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
val Telegram1350SafetyNetCheckAndroidFingerprint = Fingerprint(
    definingClass = "Lyf6;", name = "K1", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lmtc;", "Landroid/os/Bundle;", "Z", "Lnq9;"),
    filters = listOf(string("basicIntegrity"), string("ctsProfileMatch")),
)
val Telegram1350SafetyNetCheckWebFingerprint = Fingerprint(
    definingClass = "Lcg6;", name = "H1", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lkuc;", "Landroid/os/Bundle;", "Z", "Lir9;"),
    filters = listOf(string("basicIntegrity"), string("ctsProfileMatch")),
)


// Telegram / Telegram Web 13.5.0 local Premium entitlement gates.
val Telegram1350PremiumUserAndroidFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "J2", returnType = "Z", parameters = listOf("Lknc;"),
)
val Telegram1350PremiumUserWebFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "J2", returnType = "Z", parameters = listOf("Lioc;"),
)
val Telegram1350UserConfigPremiumAndroidFingerprint = Fingerprint(
    definingClass = "Llte;", name = "p", returnType = "Z", parameters = emptyList(),
)
val Telegram1350UserConfigPremiumWebFingerprint = Fingerprint(
    definingClass = "Lsue;", name = "p", returnType = "Z", parameters = emptyList(),
)
val Telegram1350UserConfigHasPremiumOnAccountsAndroidFingerprint = Fingerprint(
    definingClass = "Llte;", name = "n", returnType = "Z", parameters = emptyList(),
)
val Telegram1350UserConfigHasPremiumOnAccountsWebFingerprint = Fingerprint(
    definingClass = "Lsue;", name = "n", returnType = "Z", parameters = emptyList(),
)


// Telegram 13.5.0 SecretMediaViewer close callback.
// q0 is the expiry/mark-read Runnable in c(ZZ)Z; r1 is a separate callback and is not patched.
val Telegram1350SecretMediaViewerCloseFingerprint = Fingerprint(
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


// Telegram 13.5.0 timed-media storage cleanup runnable.
// Android Lnc7 and Web Loc7 both hold dialog id in d:J and message IDs in c:ArrayList.
val Telegram1350TimedMediaStorageAndroidFingerprint = Fingerprint(
    definingClass = "Lnc7;", name = "run", returnType = "V", parameters = emptyList(),
    filters = listOf(
        string("SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN ("),
        fieldAccess(definingClass = "Lnc7;", name = "d", type = "J", opcode = Opcode.IGET_WIDE),
        fieldAccess(definingClass = "Lnc7;", name = "c", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
    ),
)
val Telegram1350TimedMediaStorageWebFingerprint = Fingerprint(
    definingClass = "Loc7;", name = "run", returnType = "V", parameters = emptyList(),
    filters = listOf(
        string("SELECT data, mid, date, uid, custom_params FROM messages_v2 WHERE mid IN ("),
        fieldAccess(definingClass = "Loc7;", name = "d", type = "J", opcode = Opcode.IGET_WIDE),
        fieldAccess(definingClass = "Loc7;", name = "c", type = "Ljava/util/ArrayList;", opcode = Opcode.IGET_OBJECT),
    ),
)


// Telegram 13.5.0 shared restriction gates.
val Telegram1350GetRestrictionReasonFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "I1", returnType = "Ljava/lang/String;",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1350IsSensitiveFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "M2", returnType = "Z",
    parameters = listOf("Ljava/util/ArrayList;"),
)
val Telegram1350ShowSensitiveContentFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "o5", returnType = "Z", parameters = emptyList(),
)
val Telegram1350MessageObjectSensitiveAndroidFingerprint = Fingerprint(
    definingClass = "Lg27;", name = "p4", returnType = "Z", parameters = emptyList(),
)
val Telegram1350MessageObjectSensitiveWebFingerprint = Fingerprint(
    definingClass = "Lh27;", name = "p4", returnType = "Z", parameters = emptyList(),
)
val Telegram1350ShowCantOpenAlertFingerprint = Fingerprint(
    definingClass = "Lra7;", name = "n5", returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lorg/telegram/ui/ActionBar/e;"),
)
val Telegram1350SendHelperAndroidForwardFingerprint = Fingerprint(
    definingClass = "Li5a;", name = "p0", returnType = "I",
    parameters = listOf("Ljava/util/ArrayList;", "J", "Z", "Z", "Z", "I", "I", "Lg27;", "I", "J", "J", "Lr47;"),
)
val Telegram1350SendHelperWebForwardFingerprint = Fingerprint(
    definingClass = "Lh6a;", name = "p0", returnType = "I",
    parameters = listOf("Ljava/util/ArrayList;", "J", "Z", "Z", "Z", "I", "I", "Lh27;", "I", "J", "J", "Lr47;"),
)
val Telegram1350ApplicationOnCreateFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;", name = "onCreate", returnType = "V", parameters = emptyList(),
)


// Telegram 13.5.0 Android/Web ApplicationLoader push-service starters.
val Telegram1350StartPushServiceAndroidFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;", name = "s", returnType = "V", parameters = emptyList(),
    filters = listOf(methodCall(
        definingClass = "Landroid/content/Context;",
        name = "startService", returnType = "Landroid/content/ComponentName;",
        parameters = listOf("Landroid/content/Intent;"),
    )),
)
val Telegram1350StartPushServiceWebFingerprint = Fingerprint(
    definingClass = "Lorg/telegram/messenger/a;", name = "w", returnType = "V", parameters = emptyList(),
    filters = listOf(methodCall(
        definingClass = "Landroid/content/Context;",
        name = "startService", returnType = "Landroid/content/ComponentName;",
        parameters = listOf("Landroid/content/Intent;"),
    )),
)
