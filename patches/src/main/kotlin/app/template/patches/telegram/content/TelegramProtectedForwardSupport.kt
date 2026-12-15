/*
 * Copyright 2026 HushTelegram contributors
 * https://github.com/SysAdminDoc/HushTelegram
 */
package app.template.patches.telegram.content

import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.util.namedRegisters
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.util.names.addInstructionsWithLabels
import app.morphe.util.refusedByVerifier
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import app.morphe.util.names.origDefiningClass
import app.morphe.util.names.origDescriptor
import app.morphe.util.names.origName
import app.morphe.util.names.origParameterTypes
import app.morphe.util.names.origRef
import app.morphe.util.names.origReturnType
import app.morphe.util.names.origType
import app.morphe.util.names.tgClassDefByOrNull
import app.morphe.util.names.tgMutableClassDefBy
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method

internal const val PROTECTED_FORWARD = "Lapp/template/extension/telegram/MorpheProtectedForward;"
internal const val HELD = "$PROTECTED_FORWARD->held(Ljava/util/ArrayList;J)Ljava/util/ArrayList;"

private const val SEND_HELPER = "Lorg/telegram/messenger/SendMessagesHelper;"
private const val MESSAGE = "Lorg/telegram/messenger/MessageObject;"
private const val MESSAGE_TYPE = "$MESSAGE->type:I"
private const val TL_MESSAGE = "Lorg/telegram/tgnet/TLRPC\$Message;"
private const val DOCUMENT = "Lorg/telegram/tgnet/TLRPC\$Document;"
private const val FILE_LOADER = "Lorg/telegram/messenger/FileLoader;"
private const val CONTROLLER = "Lorg/telegram/messenger/MessagesController;"
private const val DIALOG_OBJECT = "Lorg/telegram/messenger/DialogObject;"
private const val NO_FORWARDS = "$TL_MESSAGE->noforwards:Z"
private const val PEER_NO_FORWARDS = "$CONTROLLER->isPeerNoForwards(J)Z"
private const val CONTROLLER_INSTANCE = "$CONTROLLER->getInstance(I)$CONTROLLER"
private const val IS_ENCRYPTED = "$DIALOG_OBJECT->isEncryptedDialog(J)Z"
private const val ACCOUNT = "Lorg/telegram/messenger/AccountInstance;"
private const val STRING = "Ljava/lang/String;"
private const val FILE = "Ljava/io/File;"
private const val PHOTO = "Lorg/telegram/tgnet/TLRPC\$Photo;"
private const val PHOTO_SIZE = "Lorg/telegram/tgnet/TLRPC\$PhotoSize;"
private const val TL_OBJECT = "Lorg/telegram/tgnet/TLObject;"
private const val IMAGE_LOCATION = "Lorg/telegram/messenger/ImageLocation;"
private const val ANDROID_UTILITIES = "Lorg/telegram/messenger/AndroidUtilities;"
private const val LIST = "Ljava/util/ArrayList;"
private const val LOAD_DOCUMENT = "loadFile(${DOCUMENT}Ljava/lang/Object;II)V"
private const val LOAD_PHOTO = "loadFile(${IMAGE_LOCATION}Ljava/lang/Object;${STRING}II)V"
private const val PATH_TO_MESSAGE = "getPathToMessage($TL_MESSAGE)$FILE"
private const val MESSAGE_PHOTO = "getPhoto($TL_MESSAGE)$PHOTO"
private const val PHOTO_SIDE = "getPhotoSize(Z)I"
private const val CLOSEST_SIZE = "getClosestPhotoSizeWithSize(${LIST}IZ${PHOTO_SIZE}Z)$PHOTO_SIZE"
private const val FOR_PHOTO = "getForPhoto($PHOTO_SIZE$PHOTO)$IMAGE_LOCATION"
private const val ATTACH_NAME = "getAttachFileName($TL_OBJECT)$STRING"
private const val IS_LOADING = "isLoadingFile($STRING)Z"
private const val TLRPC = "Lorg/telegram/tgnet/TLRPC\$"
private const val INPUT_PEER = "${TLRPC}InputPeer;"
private const val UPDATES = "${TLRPC}Updates;"
private const val MESSAGE_MEDIA = "${TLRPC}MessageMedia;"
private const val INPUT_MEDIA = "${TLRPC}InputMedia;"
private const val CONNECTIONS = "Lorg/telegram/tgnet/ConnectionsManager;"
private const val REQUEST_DELEGATE = "Lorg/telegram/tgnet/RequestDelegate;"
private const val GET_INPUT_PEER = "getInputPeer(J)$INPUT_PEER"
private const val PROCESS_UPDATES = "processUpdates(${UPDATES}Z)V"
private const val INIT = "<init>()V"
private val FILE_POINTER = listOf("id:J", "access_hash:J", "file_reference:[B")

/**
 * What the extension reaches by reflection to send protected media by reference (#84), on tgnet's
 * classes, which keep their names: the message's photo or document, the request that names it again
 * and the connection that sends it. A stale file reference is fetched again with channels.getMessages
 * or messages.getMessages, as Telegram's FileRefController does, so those and the message's chat go too.
 */
private val REFERENCE_MEMBERS = mapOf(
    TL_MESSAGE to listOf("id:I", "peer_id:${TLRPC}Peer;", "message:$STRING", "entities:$LIST", "media:$MESSAGE_MEDIA", "grouped_id:J"),
    "${TLRPC}Peer;" to listOf("user_id:J", "chat_id:J", "channel_id:J"),
    INPUT_PEER to listOf("channel_id:J", "access_hash:J"),
    "${TLRPC}InputChannel;" to listOf("channel_id:J", "access_hash:J"),
    "${TLRPC}TL_inputChannel;" to listOf(INIT),
    "${TLRPC}TL_channels_getMessages;" to listOf(INIT, "channel:${TLRPC}InputChannel;", "id:$LIST"),
    "${TLRPC}TL_messages_getMessages;" to listOf(INIT, "id:$LIST"),
    "${TLRPC}messages_Messages;" to listOf("messages:$LIST"),
    MESSAGE_MEDIA to listOf("photo:$PHOTO", "document:$DOCUMENT", "spoiler:Z"),
    PHOTO to FILE_POINTER,
    DOCUMENT to FILE_POINTER,
    "${TLRPC}TL_photo;" to emptyList(),
    "${TLRPC}TL_document;" to emptyList(),
    INPUT_MEDIA to listOf("spoiler:Z"),
    "${TLRPC}TL_inputMediaPhoto;" to listOf(INIT, "id:${TLRPC}InputPhoto;"),
    "${TLRPC}TL_inputMediaDocument;" to listOf(INIT, "id:${TLRPC}InputDocument;"),
    "${TLRPC}InputPhoto;" to FILE_POINTER,
    "${TLRPC}InputDocument;" to FILE_POINTER,
    "${TLRPC}TL_inputPhoto;" to listOf(INIT),
    "${TLRPC}TL_inputDocument;" to listOf(INIT),
    "${TLRPC}TL_messages_sendMedia;" to listOf(INIT, "peer:$INPUT_PEER", "media:$INPUT_MEDIA", "message:$STRING",
        "random_id:J", "entities:$LIST", "flags:I"),
    "${TLRPC}TL_messages_sendMultiMedia;" to listOf(INIT, "peer:$INPUT_PEER", "multi_media:$LIST"),
    "${TLRPC}TL_inputSingleMedia;" to listOf(INIT, "media:$INPUT_MEDIA", "random_id:J", "message:$STRING",
        "entities:$LIST", "flags:I"),
    UPDATES to emptyList(),
    "${TLRPC}TL_error;" to listOf("text:$STRING"),
    CONNECTIONS to listOf("static getInstance(I)$CONNECTIONS", "sendRequest($TL_OBJECT$REQUEST_DELEGATE)I"),
)

/** Every class a send by reference needs, for a fixture test that patches a slice of a build. */
internal val REFERENCE_HOSTS = REFERENCE_MEMBERS.keys + setOf(INPUT_PEER, REQUEST_DELEGATE, TL_OBJECT)

/**
 * The size of the message's photo that getPathToMessage looks for, by the same call, so what's
 * downloaded is what's then found: the size in v1 and the photo in v2, using v1 to v5, and on to
 * :hush_none when there isn't one. getFileName picks by other arguments, so it can name another size.
 */
private const val PHOTO_FILE_SIZE = """
    iget-object v1, p0, $MESSAGE->messageOwner:$TL_MESSAGE
    if-eqz v1, :hush_none
    invoke-static {v1}, $MESSAGE->$MESSAGE_PHOTO
    move-result-object v2
    if-eqz v2, :hush_none
    iget-object v1, v2, $PHOTO->sizes:$LIST
    const/4 v3, 0x1
    invoke-static {v3}, $ANDROID_UTILITIES->$PHOTO_SIDE
    move-result v4
    const/4 v5, 0x0
    invoke-static {v1, v4, v5, v5, v3}, $FILE_LOADER->$CLOSEST_SIZE
    move-result-object v1
    if-eqz v1, :hush_none
"""

/**
 * prepareSendingVideo, which R8 leaves unnamed and sorts by type in an order that moves between
 * builds (13.3 puts three ints first, 13.4 two ints, then the longs, the account and the quote).
 * So it's found by what it takes: one each of the caption, entities, account, suggestion, chat
 * arguments, edit info, cover photo and story, four longs (the chat first), three messages (reply,
 * topic, editing), two strings (the video's path first, then the cover's), three booleans (send
 * with sound first), one other object (the quote) and ints for the rest. Its body checks the path
 * before anything.
 */
private val VIDEO_ONCE = listOf("Ljava/lang/CharSequence;", LIST, ACCOUNT, "Lorg/telegram/messenger/MessageSuggestionParams;",
    "Lorg/telegram/messenger/SendMessageChatArguments;", "Lorg/telegram/messenger/VideoEditedInfo;", PHOTO,
    "Lorg/telegram/tgnet/tl/TL_stories\$StoryItem;")
private val VIDEO_COUNTS = mapOf("J" to 4, MESSAGE to 3, STRING to 2, "Z" to 3)

/** Where the video send reads what the stub fills, by parameter index. */
internal class VideoSlots(val chat: Int, val caption: Int, val path: Int, val account: Int, val sound: Int)

internal fun Method.videoSlots(): VideoSlots? {
    if (!AccessFlags.STATIC.isSet(accessFlags) || !AccessFlags.PUBLIC.isSet(accessFlags) || origReturnType != "V") return null
    val types = origParameterTypes
    if (VIDEO_ONCE.any { once -> types.count { it == once } != 1 }) return null
    if (VIDEO_COUNTS.any { (type, n) -> types.count { it == type } != n }) return null
    val known = VIDEO_ONCE.toSet() + VIDEO_COUNTS.keys + "I"
    val others = types.filter { it !in known }
    if (others.size > 1 || others.any { it.length == 1 }) return null
    val slots = VideoSlots(types.indexOf("J"), types.indexOf("Ljava/lang/CharSequence;"), types.indexOf(STRING),
        types.indexOf(ACCOUNT), types.indexOf("Z"))
    val code = implementation?.instructions?.toList() ?: return null
    val path = parameterRegisterNumber(slots.path)
    val checked = code.size > 2 && code[0].opcode == Opcode.IF_EQZ && code[0].namedRegisters() == listOf(path) &&
        code[1].origRef() == "Ljava/lang/String;->length()I" && code[1].namedRegisters() == listOf(path) &&
        code.any { it.origRef() == "Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V" }
    return if (checked) slots else null
}

/**
 * What the protected forward needs from this Telegram: its forward, every member the stubs reach,
 * and the four sends. Throws a [PatchException] naming what's missing, before anything is changed.
 */
/**
 * [referenceMissing] says what a send by reference lacks on this build, null when it has it all.
 * [videoAccount] is the video send's account parameter, which the stub fills from its own.
 */
internal class ProtectedForwardSite(val forward: MutableMethod, val text: CopySend, val photo: CopySend, val video: CopySend,
    val videoAccount: Int, val document: CopySend, val pathIsStatic: Boolean, val referenceMissing: String?)

internal fun BytecodePatchContext.resolveProtectedForward(forward: MutableMethod): ProtectedForwardSite {
    val helper = tgMutableClassDefBy(SEND_HELPER)
    forward.requireLocals("Bypass channel restrictions", 3)

    val (text, photo, document) = resolveCopySends() ?: throw PatchException("Local controls: the text, photo and file sends are missing (before editing)")
    val video = helper.methods.filter { it.videoSlots() != null }.controlSingle("the video send")
    val slots = video.videoSlots()!!

    val pathIsStatic = tgClassDefByOrNull(FILE_LOADER)?.methods?.any {
        "${it.origName}${it.origDescriptor}" == PATH_TO_MESSAGE && AccessFlags.STATIC.isSet(it.accessFlags)
    } == true
    controlMembers(MESSAGE, "messageOwner:$TL_MESSAGE", "type:I", "currentAccount:I", "getDialogId()J",
        "getDocument()$DOCUMENT", "getDocumentName()$STRING", "static $MESSAGE_PHOTO")
    controlMembers(TL_MESSAGE, "message:$STRING", "noforwards:Z", "attachPath:$STRING")
    controlMembers(FILE_LOADER, "static getInstance(I)$FILE_LOADER", "${if (pathIsStatic) "static " else ""}$PATH_TO_MESSAGE", LOAD_DOCUMENT,
        LOAD_PHOTO, "static $CLOSEST_SIZE", "static $ATTACH_NAME", IS_LOADING)
    controlMembers(PHOTO, "sizes:$LIST")
    controlMembers(ANDROID_UTILITIES, "static $PHOTO_SIDE")
    controlMembers(IMAGE_LOCATION, "static $FOR_PHOTO")
    requireShownDocumentFile()
    controlMembers(CONTROLLER, "isPeerNoForwards(J)Z", "static getInstance(I)$CONTROLLER")
    controlMembers(DIALOG_OBJECT, "static isEncryptedDialog(J)Z")
    controlMembers(ACCOUNT, "static getInstance(I)$ACCOUNT")
    // Chat in the first long, the path in the first string, the caption, and send with sound.
    val videoSend = CopySend(video, mapOf(slots.chat to "p1", slots.caption to "p4", slots.path to "p3"), mapOf(slots.sound to 1))
    return ProtectedForwardSite(forward, text, photo, videoSend, slots.account, document, pathIsStatic, referenceMissing())
}

/**
 * What a send by reference lacks on this build (#84), null when it has it all: the stubs reach
 * MessagesController for the chat and the server's answer, and the extension builds and sends the
 * request itself.
 */
private fun BytecodePatchContext.referenceMissing(): String? = try {
    controlMembers(MESSAGE, "messageOwner:$TL_MESSAGE")
    controlMembers(CONTROLLER, "static getInstance(I)$CONTROLLER", GET_INPUT_PEER, PROCESS_UPDATES)
    for ((type, members) in REFERENCE_MEMBERS) controlMembers(type, *members.toTypedArray())
    // The extension answers with a Proxy that knows only the callback's one method.
    val callback = tgClassDefByOrNull(REQUEST_DELEGATE)
    controlShape(callback != null && AccessFlags.PUBLIC.isSet(callback.accessFlags) && AccessFlags.INTERFACE.isSet(callback.accessFlags) &&
        callback.methods.map { "${it.origName}${it.origDescriptor}" } == listOf("run($TL_OBJECT${TLRPC}TL_error;)V"),
        "Telegram's request callback changed")
    null
} catch (unfit: PatchException) {
    unfit.message
}

/** Writes ProtectedForward's stubs, then sends every forward through it first. */
internal fun BytecodePatchContext.applyProtectedForward(site: ProtectedForwardSite, isAndroid: Boolean) {
    writeStub(PROTECTED_FORWARD, "secret", 3, """
        invoke-static {p0, p1}, $IS_ENCRYPTED
        move-result v0
        return v0
    """)
    // The same check as the message menu's: the message's own flag, then its chat's, never a secret chat's.
    writeStub(PROTECTED_FORWARD, "restricted", 4, """
        check-cast p0, $MESSAGE
        invoke-virtual {p0}, $MESSAGE->getDialogId()J
        move-result-wide v1
        invoke-static {v1, v2}, $IS_ENCRYPTED
        move-result v0
        if-nez v0, :hush_no
        iget-object v0, p0, $MESSAGE->messageOwner:$TL_MESSAGE
        if-eqz v0, :hush_no
        iget-boolean v0, v0, $NO_FORWARDS
        if-nez v0, :hush_yes
        iget v0, p0, $MESSAGE->currentAccount:I
        invoke-static {v0}, $CONTROLLER_INSTANCE
        move-result-object v0
        invoke-virtual {v0, v1, v2}, $PEER_NO_FORWARDS
        move-result v0
        return v0
        :hush_yes
        const/4 v0, 0x1
        return v0
        :hush_no
        const/4 v0, 0x0
        return v0
    """)
    writeStub(PROTECTED_FORWARD, "type", 2, "check-cast p0, $MESSAGE\niget v0, p0, $MESSAGE_TYPE\nreturn v0")
    writeStub(PROTECTED_FORWARD, "account", 2, "check-cast p0, $MESSAGE\niget v0, p0, $MESSAGE->currentAccount:I\nreturn v0")
    for ((name, field) in listOf("text" to "message", "attachPath" to "attachPath")) {
        writeStub(PROTECTED_FORWARD, name, 2, """
            check-cast p0, $MESSAGE
            iget-object v0, p0, $MESSAGE->messageOwner:$TL_MESSAGE
            if-eqz v0, :hush_none
            iget-object v0, v0, $TL_MESSAGE->$field:$STRING
            return-object v0
            :hush_none
            const/4 v0, 0x0
            return-object v0
        """)
    }
    writeStub(PROTECTED_FORWARD, "documentName", 2, """
        check-cast p0, $MESSAGE
        invoke-virtual {p0}, $MESSAGE->getDocumentName()$STRING
        move-result-object v0
        return-object v0
    """)
    val path = if (site.pathIsStatic) "invoke-static {v1}" else """
        iget v0, p0, $MESSAGE->currentAccount:I
        invoke-static {v0}, $FILE_LOADER->getInstance(I)$FILE_LOADER
        move-result-object v0
        invoke-virtual {v0, v1}
    """.trimIndent()
    writeStub(PROTECTED_FORWARD, "messageFile", 4, """
        check-cast p0, $MESSAGE
        ${shownDocumentFile()}
        iget-object v1, p0, $MESSAGE->messageOwner:$TL_MESSAGE
        if-eqz v1, :hush_none
        $path, $FILE_LOADER->$PATH_TO_MESSAGE
        move-result-object v0
        return-object v0
        :hush_none
        const/4 v0, 0x0
        return-object v0
    """)
    // The download a tap on the file starts, at the same priority, kept where Telegram looks for it.
    writeStub(PROTECTED_FORWARD, "load", 7, """
        check-cast p0, $MESSAGE
        iget v0, p0, $MESSAGE->currentAccount:I
        invoke-static {v0}, $FILE_LOADER->getInstance(I)$FILE_LOADER
        move-result-object v0
        invoke-virtual {p0}, $MESSAGE->getDocument()$DOCUMENT
        move-result-object v1
        if-eqz v1, :hush_photo
        const/4 v2, 0x2
        const/4 v3, 0x0
        invoke-virtual {v0, v1, p0, v2, v3}, $FILE_LOADER->$LOAD_DOCUMENT
        const/4 v0, 0x1
        return v0
        :hush_photo
        $PHOTO_FILE_SIZE
        invoke-static {v1, v2}, $IMAGE_LOCATION->$FOR_PHOTO
        move-result-object v1
        if-eqz v1, :hush_none
        move-object v2, p0
        const/4 v3, 0x0
        const/4 v4, 0x2
        const/4 v5, 0x0
        invoke-virtual/range {v0 .. v5}, $FILE_LOADER->$LOAD_PHOTO
        const/4 v0, 0x1
        return v0
        :hush_none
        const/4 v0, 0x0
        return v0
    """)
    // By the name of what load fetches. Telegram's own name for a photo can be another size's.
    writeStub(PROTECTED_FORWARD, "loading", 7, """
        check-cast p0, $MESSAGE
        invoke-virtual {p0}, $MESSAGE->getDocument()$DOCUMENT
        move-result-object v1
        if-nez v1, :hush_name
        $PHOTO_FILE_SIZE
        :hush_name
        check-cast v1, $TL_OBJECT
        invoke-static {v1}, $FILE_LOADER->$ATTACH_NAME
        move-result-object v1
        iget v0, p0, $MESSAGE->currentAccount:I
        invoke-static {v0}, $FILE_LOADER->getInstance(I)$FILE_LOADER
        move-result-object v0
        invoke-virtual {v0, v1}, $FILE_LOADER->$IS_LOADING
        move-result v0
        return v0
        :hush_none
        const/4 v0, 0x0
        return v0
    """)
    // Stub parameter registers: text (I, J, String) takes 4, photo and video 5, document 6.
    writeProtectedTextStub(isAndroid)
    copyCall(site.photo, 5).let { (smali, regs) -> writeStub(PROTECTED_FORWARD, "sendPhoto", regs, smali) }
    copyCall(site.video, 5, site.videoAccount).let { (smali, regs) -> writeStub(PROTECTED_FORWARD, "sendVideo", regs, smali) }
    copyCall(site.document, 6).let { (smali, regs) -> writeStub(PROTECTED_FORWARD, "sendFile", regs, smali) }

    applyReferenceRoute(site.referenceMissing)

    // The extension answers the messages left for Telegram to forward, or null when it sent them all.
    site.forward.addInstructions(0, """
        move-object/from16 v0, p1
        move-wide/from16 v1, p2
        invoke-static {v0, v1, v2}, $HELD
        move-result-object v0
        if-nez v0, :hush_keep
        const/4 v1, 0x0
        return v1
        :hush_keep
        move-object/16 p1, v0
    """)
}

/**
 * Lets photos, videos and files go out by reference first (#84). A build that lacks part of it, or a
 * stub Android's verifier would refuse, keeps byReference false, so every file is downloaded first.
 */
private fun BytecodePatchContext.applyReferenceRoute(missing: String?) {
    val stubs = listOf(
        Triple("owner", 2, """
            check-cast p0, $MESSAGE
            iget-object v0, p0, $MESSAGE->messageOwner:$TL_MESSAGE
            return-object v0
        """),
        Triple("inputPeer", 4, """
            invoke-static {p0}, $CONTROLLER_INSTANCE
            move-result-object v0
            invoke-virtual {v0, p1, p2}, $CONTROLLER->$GET_INPUT_PEER
            move-result-object v0
            return-object v0
        """),
        // As Telegram's own send hands its answer over, so the new message shows in the chat.
        Triple("processUpdates", 4, """
            invoke-static {p0}, $CONTROLLER_INSTANCE
            move-result-object v0
            check-cast p1, $UPDATES
            const/4 v1, 0x0
            invoke-virtual {v0, p1, v1}, $CONTROLLER->$PROCESS_UPDATES
            return-void
        """),
        Triple("byReference", 1, "const/4 v0, 0x1\nreturn v0"),
    )
    val unfit = missing ?: try {
        for ((name, registers, smali) in stubs) writeStub(PROTECTED_FORWARD, name, registers, smali, install = false)
        null
    } catch (refused: PatchException) {
        refused.message
    }
    if (unfit != null) {
        patchLog.warning("Bypass channel restrictions: $unfit. Protected photos, videos and files are downloaded before they're sent again.")
        return
    }
    for ((name, registers, smali) in stubs) writeStub(PROTECTED_FORWARD, name, registers, smali)

}

private const val COPY_SEND_HELPER = "Lorg/telegram/messenger/SendMessagesHelper;"
private const val COPY_STRING = "Ljava/lang/String;"
private const val COPY_TEXT_TYPE = "Ljava/lang/CharSequence;"
private const val PATH_TO_ATTACH = "getPathToAttach(Lorg/telegram/tgnet/TLObject;Z)Ljava/io/File;"
private const val WEB_PAGE = "Lorg/telegram/tgnet/TLRPC\\$WebPage;"
private const val MESSAGE_MEDIA_WEB_PAGE = "Lorg/telegram/tgnet/TLRPC\\$TL_messageMediaWebPage;"

private object patchLog { fun warning(message: String) {} }

private fun controlShape(ok: Boolean, why: String) {
    if (!ok) throw PatchException("$why (before editing)")
}
private fun <T> List<T>.controlSingle(why: String): T {
    controlShape(size == 1, "$why is missing or ambiguous")
    return single()
}
private fun BytecodePatchContext.controlMembers(type: String, vararg wanted: String) {
    val owner = tgClassDefByOrNull(type)
    controlShape(owner != null && AccessFlags.PUBLIC.isSet(owner.accessFlags), "$type is missing or inaccessible")
    for (member in wanted) {
        val static = member.startsWith("static ")
        val name = member.removePrefix("static ")
        val found = if ('(' in name) owner!!.methods.any {
            "${it.origName}${it.origDescriptor}" == name && AccessFlags.PUBLIC.isSet(it.accessFlags) &&
                AccessFlags.STATIC.isSet(it.accessFlags) == static && !AccessFlags.ABSTRACT.isSet(it.accessFlags)
        } else owner!!.fields.any {
            "${it.origName}:${it.origType}" == name && AccessFlags.PUBLIC.isSet(it.accessFlags) &&
                AccessFlags.STATIC.isSet(it.accessFlags) == static
        }
        controlShape(found, "$type no longer has $member")
    }
}
private fun Method.localCount(): Int = implementation!!.registerCount -
    (if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1) - parameterTypes.sumOf { if (it.toString() == "J" || it.toString() == "D") 2 else 1 }
private fun Method.parameterRegisterNumber(index: Int): Int {
    val self = if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1
    return localCount() + self + parameterTypes.take(index).sumOf { if (it.toString() == "J" || it.toString() == "D") 2 else 1 }
}
private fun MutableMethod.requireLocals(what: String, count: Int) {
    val locals = localCount()
    if (locals < count) throw PatchException("$what: $definingClass->$name has $locals local registers, needs $count")
}
private fun BytecodePatchContext.writeStub(type: String, name: String, registers: Int, smali: String, install: Boolean = true) {
    val owner = tgMutableClassDefBy(type)
    val stub = owner.methods.singleOrNull { it.origName == name && AccessFlags.STATIC.isSet(it.accessFlags) }
        ?: throw PatchException("$type has no single static stub named $name")
    val needed = stub.parameterTypes.sumOf { if (it.toString() == "J" || it.toString() == "D") 2 else 1 }
    if (registers < needed) throw PatchException("$type->$name takes $needed parameter registers, more than $registers")
    val body = ImmutableMethod(
        stub.definingClass, stub.name, stub.parameters, stub.returnType, stub.accessFlags,
        stub.annotations, stub.hiddenApiRestrictions, MutableMethodImplementation(registers),
    ).toMutable().apply { addInstructionsWithLabels(0, smali) }
    val refusals = refusedByVerifier(body, { tgClassDefByOrNull(it)?.superclass },
        { tgClassDefByOrNull(it)?.let { cls -> AccessFlags.INTERFACE.isSet(cls.accessFlags) } })
    if (refusals.isNotEmpty()) throw PatchException("$type->$name would fail ART verification: ${refusals.joinToString("; ")}")
    if (install) { owner.methods.remove(stub); owner.methods.add(body) }
}
private fun BytecodePatchContext.pathToAttach() = tgClassDefByOrNull(FILE_LOADER)?.methods?.singleOrNull {
    "${it.origName}${it.origDescriptor}" == PATH_TO_ATTACH && AccessFlags.PUBLIC.isSet(it.accessFlags) &&
        !AccessFlags.ABSTRACT.isSet(it.accessFlags)
}
private fun BytecodePatchContext.requireShownDocumentFile() {
    controlMembers(MESSAGE, "currentAccount:I", "getDocument()$DOCUMENT")
    controlMembers(FILE_LOADER, "static getInstance(I)$FILE_LOADER")
    controlShape(pathToAttach() != null, "$FILE_LOADER no longer has $PATH_TO_ATTACH")
}
private fun BytecodePatchContext.shownDocumentFile(): String {
    val call = if (AccessFlags.STATIC.isSet(pathToAttach()!!.accessFlags)) "invoke-static {v1, v2}" else """
        iget v0, p0, $MESSAGE->currentAccount:I
        invoke-static {v0}, $FILE_LOADER->getInstance(I)$FILE_LOADER
        move-result-object v0
        invoke-virtual {v0, v1, v2}
    """.trimIndent()
    return """
        invoke-virtual {p0}, $MESSAGE->getDocument()$DOCUMENT
        move-result-object v1
        if-eqz v1, :hush_message
        const/4 v2, 0x0
        $call, $FILE_LOADER->$PATH_TO_ATTACH
        move-result-object v0
        if-eqz v0, :hush_message
        invoke-virtual {v0}, Ljava/io/File;->isFile()Z
        move-result v1
        if-eqz v1, :hush_message
        return-object v0
        :hush_message
    """.trimIndent()
}

private class CopyShape(val size: Int, val types: Map<Int, String>, val sources: Map<Int, String>, val literals: Map<Int, Int>)
internal class CopySend(val method: Method, val sources: Map<Int, String>, val literals: Map<Int, Int>)
private fun Method.types() = origParameterTypes
private fun Method.callable() = AccessFlags.PUBLIC.isSet(accessFlags) && AccessFlags.STATIC.isSet(accessFlags)
private val TEXT_SHAPES = listOf(
    CopyShape(7, mapOf(1 to COPY_TEXT_TYPE, 2 to "J", 3 to "Z", 4 to "I", 5 to "I", 6 to "J"), mapOf(1 to "p3", 2 to "p1"), mapOf(3 to 1)),
    CopyShape(7, mapOf(1 to COPY_TEXT_TYPE, 2 to "J", 3 to "J", 4 to "Z", 5 to "I", 6 to "I"), mapOf(1 to "p3", 2 to "p1"), mapOf(4 to 1)),
)
private val PHOTO_SHAPES = listOf(
    CopyShape(17, mapOf(1 to COPY_STRING, 3 to "J", 7 to COPY_TEXT_TYPE, 11 to "I", 13 to "Z", 14 to "I", 15 to "I"),
        mapOf(1 to "p3", 3 to "p1", 7 to "p4"), mapOf(13 to 1)),
    CopyShape(23, mapOf(1 to COPY_STRING, 2 to COPY_STRING, 4 to "J", 11 to "I", 14 to "Z", 15 to "I", 16 to "Z", 17 to COPY_TEXT_TYPE),
        mapOf(1 to "p3", 4 to "p1", 17 to "p4"), mapOf(14 to 1)),
)
private val DOCUMENT_SHAPES = listOf(
    CopyShape(17, mapOf(1 to COPY_STRING, 2 to COPY_STRING, 4 to COPY_STRING, 5 to COPY_STRING, 6 to "J", 12 to "Z", 13 to "I"),
        mapOf(1 to "p3", 2 to "p3", 4 to "p5", 5 to "p4", 6 to "p1"), mapOf(12 to 1)),
    CopyShape(14, mapOf(1 to COPY_STRING, 2 to COPY_STRING, 4 to COPY_STRING, 5 to COPY_STRING, 6 to "J", 11 to "Z"),
        mapOf(1 to "p3", 2 to "p3", 4 to "p5", 5 to "p4", 6 to "p1"), mapOf(11 to 1)),
)
private fun BytecodePatchContext.resolveCopySends(): Triple<CopySend, CopySend, CopySend>? {
    val methods = tgClassDefByOrNull(COPY_SEND_HELPER)?.methods?.toList() ?: return null
    fun find(name: String, shapes: List<CopyShape>) = methods.flatMap { method ->
        shapes.filter { shape -> method.origName == name && method.callable() && method.types().size == shape.size &&
            shape.types.all { (index, type) -> method.types()[index] == type } }
            .map { shape -> CopySend(method, shape.sources, shape.literals) }
    }.singleOrNull()
    val text = find("prepareSendingText", TEXT_SHAPES)
    val photo = find("prepareSendingPhoto", PHOTO_SHAPES)
    val document = find("prepareSendingDocument", DOCUMENT_SHAPES)
    if (text == null || photo == null || document == null) return null
    val holder = listOf(text, photo, document).map { it.method.types()[0] }.toSet().singleOrNull() ?: return null
    val made = tgClassDefByOrNull(holder)?.methods?.any {
        it.origName == "getInstance" && AccessFlags.STATIC.isSet(it.accessFlags) && it.types() == listOf("I") && it.origReturnType == holder
    } ?: false
    return if (made) Triple(text, photo, document) else null
}
private fun copyCall(send: CopySend, stubParams: Int, holderAt: Int = 0): Pair<String, Int> {
    val types = send.method.types()
    val widths = types.map { if (it == "J") 2 else 1 }
    val locals = widths.sum()
    val lines = StringBuilder()
    var reg = 0
    for ((index, type) in types.withIndex()) {
        val source = send.sources[index]
        if (index == holderAt) {
            lines.append("invoke-static/range {p0 .. p0}, $type->getInstance(I)$type\nmove-result-object v$reg\n")
        } else if (source != null) {
            val move = when (type) { "J" -> "move-wide/from16"; "I", "Z" -> "move/from16"; else -> "move-object/from16" }
            lines.append("$move v$reg, $source\n")
        } else if (send.literals.containsKey(index)) {
            lines.append("const/16 v$reg, 0x${send.literals[index]!!.toString(16)}\n")
        } else if (type == "J") lines.append("const-wide/16 v$reg, 0x0\n")
        else lines.append("const/16 v$reg, 0x0\n")
        reg += widths[index]
    }
    val method = send.method
    lines.append("invoke-static/range {v0 .. v${locals - 1}}, ${method.origDefiningClass}->${method.origName}(${types.joinToString("")})${method.origReturnType}\n")
    lines.append("const/4 v0, 0x1\nreturn v0")
    return lines.toString() to locals + stubParams
}


private fun BytecodePatchContext.writeProtectedTextStub(isAndroid: Boolean) {
    val messageObject = if (isAndroid) "Ls07;" else "Lw07;"
    val helper = if (isAndroid) "Lh4a;" else "Lh5a;"
    val params = if (isAndroid) "Lf4a;" else "Lf5a;"
    val options = if (isAndroid) "Ld37;" else "Li37;"
    val factory = if (isAndroid)
        "b(Ljava/lang/String;JLs07;Ls07;Lorg/telegram/tgnet/TLRPC\$WebPage;ZLjava/util/ArrayList;Lorg/telegram/tgnet/TLRPC\$ReplyMarkup;Ljava/util/HashMap;ZIILo07;Z)Lf4a;"
    else
        "b(Ljava/lang/String;JLw07;Lw07;Lorg/telegram/tgnet/TLRPC\$WebPage;ZLjava/util/ArrayList;Lorg/telegram/tgnet/TLRPC\$ReplyMarkup;Ljava/util/HashMap;ZIILs07;Z)Lf5a;"
    val smali = """
        check-cast p3, $messageObject
        move-object/from16 v8, p3
        iget-object v14, v8, $messageObject->k:$TL_MESSAGE
        if-eqz v14, :hush_text_fail
        iget-object v13, v14, $TL_MESSAGE->message:$STRING
        if-eqz v13, :hush_text_fail
        iget-object v12, v14, $TL_MESSAGE->entities:$LIST
        iget-object v11, v14, $TL_MESSAGE->media:$MESSAGE_MEDIA
        const/4 v10, 0x0
        if-eqz v11, :hush_no_webpage
        instance-of v9, v11, $MESSAGE_MEDIA_WEB_PAGE
        if-eqz v9, :hush_no_webpage
        iget-object v10, v11, $MESSAGE_MEDIA->webpage:$WEB_PAGE
        :hush_no_webpage
        move-object v0, v13
        move-wide/from16 v1, p1
        const/4 v3, 0x0
        const/4 v4, 0x0
        move-object v5, v10
        const/4 v6, 0x1
        move-object v7, v12
        const/4 v8, 0x0
        const/4 v9, 0x0
        const/4 v10, 0x1
        const/4 v11, 0x0
        const/4 v12, 0x0
        const/4 v13, 0x0
        const/4 v14, 0x0
        invoke-static/range {v0 .. v14}, $params->$factory
        move-result-object v0
        if-eqz v0, :hush_text_fail
        const-wide/16 v10, 0x0
        iput-wide v10, v0, $params->Q:J
        iput-wide v10, v0, $params->R:J
        invoke-static {}, $options->a()$options
        move-result-object v12
        iput-object v12, v0, $params->T:$options
        invoke-static/range {p0 .. p0}, $helper->B(I)$helper
        move-result-object v15
        invoke-virtual {v15, v0}, $helper->q0($params)V
        const/4 v1, 0x1
        return v1
        :hush_text_fail
        const/4 v0, 0x0
        return v0
    """.trimIndent()
    writeStub(PROTECTED_FORWARD, "sendText", 28, smali)
}

