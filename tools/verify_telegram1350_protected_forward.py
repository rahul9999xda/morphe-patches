#!/usr/bin/env python3
from pathlib import Path
import sys

root=Path(sys.argv[1])
profiles={
 "android":{"helper":"i5a","message":"Lg27;","account":"Lg5;","params":"Lg5a;","loader":"p94","image":"Lcm5;","chat":"Lnib;","updates":"Lymc;","helper_file":"i5a.smali","account_file":"g5.smali","params_file":"g5a.smali","loader_file":"p94.smali","image_file":"cm5.smali","message_file":"g27.smali","chat_file":"nib.smali","text_runnable":"z2a","file_operation":"a94","file_request":"Lz84;"},
 "web":{"helper":"h6a","message":"Lh27;","account":"Lh5;","params":"Lf6a;","loader":"q94","image":"Lfm5;","chat":"Lkjb;","updates":"Lwnc;","helper_file":"h6a.smali","account_file":"h5.smali","params_file":"f6a.smali","loader_file":"q94.smali","image_file":"fm5.smali","message_file":"h27.smali","chat_file":"kjb.smali","text_runnable":"w3a","file_operation":"b94","file_request":"La94;"},
}
for app,p in profiles.items():
 alias = "a" if app == "android" else "w"
 candidates = [
  (root/app/"classes", root/app/"classes2"),
  (root/f"{alias}_classes1", root/f"{alias}_classes2"),
 ]
 dex_dirs = next(((one,two) for one,two in candidates if one.is_dir() and two.is_dir()),None)
 assert dex_dirs is not None, f"Missing {app} classes.dex/classes2.dex disassembly under {root}"
 classes,classes2 = dex_dirs
 helper=(classes/p["helper_file"]).read_text()
 assert f".method public static B(I)L{p['helper']};" in helper
 assert f"p0(Ljava/util/ArrayList;JZZZII{p['message']}IJJLr47;)I" in helper
 assert f"q0({p['params']})V" in helper
 assert f"Z({p['account']}Ljava/lang/CharSequence;JJZII)V" in helper
 # Verify the actual Z composer treats the first long as topicId and the second as dialogId.
 text_runnable=(classes/p["text_runnable"]+".smali").read_text()
 assert ".field public final synthetic d:J" in text_runnable
 assert ".field public final synthetic e:J" in text_runnable
 assert "iget-wide" in text_runnable and "->d:J" in text_runnable and "->e:J" in text_runnable
 assert f"Y({p['account']}Ljava/lang/String;Ljava/lang/String;Landroid/net/Uri;J{p['message']}{p['message']}" in helper
 assert f"a0(IIJJJJ{p['account']}" in helper
 assert f"S({p['account']}Ljava/lang/String;Ljava/lang/String;Landroid/net/Uri;Ljava/lang/String;Ljava/lang/String;J{p['message']}{p['message']}" in helper

 # Native 13.5.0 SendMessagesHelper photo path passes cache/priority arguments 3,0.
 native_photo_start = helper.index(".method public final L(")
 native_photo_body = helper[native_photo_start:helper.index(".end method", native_photo_start)]
 assert "const/4 v5, 0x3" in native_photo_body
 assert "const/4 v6, 0x0" in native_photo_body
 assert 'const-string v4, "jpg"' in native_photo_body
 assert f"L{p['loader']};->Y(" in native_photo_body
 # Native document download paths also pass 3,0 to FileLoader.a0.
 document_call = f"L{p['loader']};->a0(Lorg/telegram/tgnet/TLRPC$Document;Ljava/lang/Object;II)V"
 document_pos = helper.find(document_call)
 assert document_pos >= 0, (app, "native document loader call")
 assert "const/4 v3, 0x3" in native_photo_body
 assert "const/4 v8, 0x0" in native_photo_body

 # Y's first ArrayList is caption entities (worker.i); its second ArrayList is sticker data (worker.j).
 y_start = helper.index(".method public static Y(")
 y_body = helper[y_start:helper.index(".end method", y_start)]
 worker = "h5a" if app == "android" else "g6a"
 assert f"move-object/from16 v2, p9" in y_body
 assert f"iput-object v2, v1, L{worker};->i:Ljava/util/ArrayList;" in y_body
 assert f"move-object/from16 v0, p10" in y_body
 assert f"iput-object v2, v1, L{worker};->j:Ljava/util/ArrayList;" in y_body

 # Verify the caption-source factory used by the runtime exists in each APK.
 source_class = "fr1" if app == "android" else "gr1"
 source_file = classes2 / f"{source_class}.smali"
 source = source_file.read_text()
 assert f".method public static b(II{p['message']})L{source_class};" in source

 controller=(classes/"ra7.smali").read_text()
 assert ".method public static w1(I)Lra7;" in controller
 assert f".method public final y1(J){p['chat']}" in controller
 assert f".method public final q2({p['chat']})Z" in controller
 assert f".method public final f4({p['updates']}Z)V" in controller

 account=(classes2/p["account_file"]).read_text()
 assert f".method public static a(I){p['account']}" in account
 params=(classes/p["params_file"]).read_text()
 assert f".method public static c(Ljava/lang/String;J{p['message']}{p['message']}" in params

 file_operation=(classes/(p["file_operation"] + ".smali")).read_text()
 assert ".method public final n(" + p["file_request"] + "Lorg/telegram/tgnet/TLRPC$TL_error;)Z" in file_operation
 # Telegram's separate file-reference-expired callback is p(request)V in both APKs.
 assert ".method public final p(" + p["file_request"] + ")V" in file_operation
 # Both Telegram 13.5.0 variants retain FileLoader's exact parent token in FileLoadOperation.o0.
 assert ".field public o0:Ljava/lang/Object;" in file_operation
 assert f"iput-object p2, p0, L{p['file_operation']};->o0:Ljava/lang/Object;" in file_operation
 loader=(classes/p["loader_file"]).read_text()
 for sig in (
  f"I(I)L{p['loader']};",
  "O(Lorg/telegram/tgnet/TLRPC$Message;)Ljava/io/File;",
  "N(Lorg/telegram/tgnet/TLObject;Z)Ljava/io/File;",
  "u(Lorg/telegram/tgnet/TLObject;)Ljava/lang/String;",
  "V(Ljava/lang/String;)Z",
  "b(Ljava/lang/String;Z)V",
  "a0(Lorg/telegram/tgnet/TLRPC$Document;Ljava/lang/Object;II)V",
  f"Y({p['image']}Ljava/lang/Object;Ljava/lang/String;II)V",
  "y(Ljava/util/ArrayList;IZLorg/telegram/tgnet/TLRPC$PhotoSize;Z)Lorg/telegram/tgnet/TLRPC$PhotoSize;",
 ):
  assert sig in loader,(app,"FileLoader",sig)
 image=(classes/p["image_file"]).read_text()
 assert f".method public static i(Lorg/telegram/tgnet/TLRPC$PhotoSize;Lorg/telegram/tgnet/TLRPC$Photo;){p['image']}" in image
 # FileLoader.Y -> Z prefers ImageLocation.f (legacy file location) over ImageLocation.v.
 assert ".field public f:Lorg/telegram/tgnet/TLRPC$TL_fileLocationToBeDeprecated;" in image
 y_loader_start = loader.index(".method public final Y(")
 y_loader_body = loader[y_loader_start:loader.index(".end method", y_loader_start)]
 assert "->f:Lorg/telegram/tgnet/TLRPC$TL_fileLocationToBeDeprecated;" in y_loader_body
 assert "->v:" in y_loader_body
 z_loader_start = loader.index(".method public final Z(")
 z_loader_body = loader[z_loader_start:loader.index(".end method", z_loader_start)]
 assert "invoke-static {v8, v5}" in z_loader_body
 assert "invoke-static {v0, v4}" in z_loader_body
 message=(classes2/p["message_file"]).read_text()
 assert ".field public k:Lorg/telegram/tgnet/TLRPC$Message;" in message
 assert ".field public v:Ljava/lang/CharSequence;" in message
 chat=(classes/p["chat_file"]).read_text()
 assert ".field public noforwards:Z" in chat
 application=(classes/"org/telegram/messenger/a.smali").read_text()
 assert ".method public final onCreate()V" in application
 print(f"PASS {app}: protected-forward, text/params, photo/document/story, controller, FileLoader and Chat/MessageObject mappings")

# Check the runtime uses the verified zero-based Java argument slots.
repo_root = Path(__file__).resolve().parents[1]
runtime = (repo_root / "extensions/extension/src/main/java/app/template/extension/telegram/MorpheProtectedForward.java").read_text()
assert "args[7] = captionSource(sourceMessage, caption);" in runtime
assert "args[8] = captionEntities(sourceMessage);" in runtime
assert "args[17] = captionEntities(sourceMessage);" in runtime
assert "args[10] = captionSource(sourceMessage, caption);" in runtime
assert "composer.invoke(null, accountObject, richText, 0L, dialog, false, 0, 0)" in runtime
assert 'Class.forName("org.telegram.messenger.a")' in runtime
assert 'findField(applicationLoader, "b")' in runtime
assert "Protected-forward hook reached" in runtime
assert 'target = field(location, "f");' in runtime
assert 'if (target == null) target = field(location, "v");' in runtime
# Native Telegram 13.5.0 Android and Web SendMessagesHelper paths both use
# FileLoader.Y(ImageLocation, message, "jpg", 3, 0) and FileLoader.a0(Document, message, 3, 0).
# Keep both cache/priority arguments identical to the inspected APK DEX call sites.
assert 'int.class, int.class).invoke(loader, document, message, 3, 0);' in runtime
assert 'String.class, int.class, int.class).invoke(loader, location, message, "jpg", 3, 0);' in runtime
assert 'invoke(loader, location, message, "jpg", 0, 0);' not in runtime
assert 'invoke(loader, document, message, 0, 0);' not in runtime
# The runtime must not select same-name/same-arity overloads by reflection order.
assert 'findExactMethod(loader.getClass(), "Y", false, location.getClass(), Object.class,' in runtime
assert 'findExactMethod(loader.getClass(), "a0", false,' in runtime
assert 'findExactMethod(Class.forName(fileLoaderClassName()), "u", true,' in runtime
assert 'findExactMethod(loader.getClass(), "V", false, String.class)' in runtime
assert 'findExactMethod(loaderClass, "y", true, ArrayList.class, int.class,' in runtime
assert 'findExactMethod(preferences, "b1", true, boolean.class)' in runtime
assert 'return active || complete;' in runtime
assert 'shouldPreserveProtectedDownload(Object loader, String fileName)' in runtime
assert 'PROTECTED_FILE_DOWNLOADS' in runtime
assert 'public static void recordFileLoaderFailure(Object operation, Object error)' in runtime
assert 'public static void recordFileReferenceExpired(Object operation)' in runtime
assert 'DOWNLOAD_REFERENCE_REFRESHES.putIfAbsent(key, candidate)' in runtime
assert 'Reference.refresh(account, java.util.Collections.singletonList(message))' in runtime
assert 'recordFileReferenceExpired(Ljava/lang/Object;)V' in (repo_root / "patches/src/main/kotlin/app/template/patches/telegram/content/TelegramBypassChannelRestrictionsPatch.kt").read_text()
assert 'field(operation, "o0")' in runtime
assert 'DOWNLOAD_PARENT_KEYS.get(parent)' in runtime
assert 'field(operation, "Q")' not in runtime
assert 'DOWNLOAD_FAILURES.put(key, nativeReason)' in runtime
assert 'ACTIVE_FORWARD_BATCHES.putIfAbsent(dispatchKey, Boolean.TRUE)' in runtime
assert 'sendAll(helper, account, dialog, copies, dispatchKey)' in runtime
assert 'telegram.refresh(account(message)' in runtime
assert '"download-reference-refresh"' in runtime
assert 'staleReference(nativeFailure)' in runtime
patch_source = (repo_root / "patches/src/main/kotlin/app/template/patches/telegram/content/TelegramBypassChannelRestrictionsPatch.kt").read_text()
fingerprints = (repo_root / "patches/src/main/kotlin/app/template/patches/telegram/TelegramFingerprints.kt").read_text()
assert 'recordFileLoaderFailure(Ljava/lang/Object;Ljava/lang/Object;)V' in patch_source
assert 'TelegramAndroidFileLoadOperationErrorFingerprint' in fingerprints
assert 'TelegramWebFileLoadOperationErrorFingerprint' in fingerprints
assert 'private static Method findExactMethod(Class<?> type, String name, boolean isStatic,' in runtime

print("PASS Telegram 13.5.0 protected-forward Android/Web runtime mappings, FileLoader TL_error capture and one-time stale-reference refresh")
