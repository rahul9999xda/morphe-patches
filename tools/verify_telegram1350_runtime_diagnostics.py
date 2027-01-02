#!/usr/bin/env python3
"""Static coverage checks for the persistent Morphe runtime diagnostics path."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

def read(relative):
    path = ROOT / relative
    assert path.is_file(), f"Missing diagnostics source: {relative}"
    return path.read_text(encoding="utf-8")

diagnostics = read("extensions/extension/src/main/java/app/template/extension/telegram/MorpheDiagnostics.java")
assert "ArrayBlockingQueue<>(MAX_QUEUE)" in diagnostics
assert "MAX_FILE_BYTES" in diagnostics and "rotate(directory)" in diagnostics
assert "setDefaultUncaughtExceptionHandler" in diagnostics
assert "public static void copyTo(OutputStream destination)" in diagnostics
assert "getFilesDir(), \"morphe-diagnostics\"" in diagnostics
assert "diagnostics.2.log" in diagnostics and "diagnostics.1.log" in diagnostics

application = read("extensions/extension/src/main/java/app/template/extension/extension/SignatureHookApp.java")
assert 'MorpheDiagnostics.install(this, "application")' in application
assert 'MorpheDiagnostics.failure("signature-hook", "package-manager-spoof", e)' in application
protected = read("extensions/extension/src/main/java/app/template/extension/telegram/MorpheProtectedForward.java")
assert 'MorpheDiagnostics.record(family, "hook-status", "OK", detail)' in protected
assert 'MorpheDiagnostics.failure(family, detail, error)' in protected

for event in (
    '"hook-entry"',
    '"batch-classification"',
    '"download-start"',
    '"download-request"',
    '"download-active"',
    '"download-inactive"',
    '"download-cancel-blocked"',
    '"download-retry"',
    '"download-complete"',
    '"download-timeout"',
    '"download-restart-limit"',
    '"media-composer-handoff"',
):
    assert event in protected, f"Missing protected-forward diagnostic event {event}"
assert '.invoke(loader, location, downloadParent(message), "jpg", 0, 1);' in protected
assert '.invoke(loader, document, downloadParent(message), 0, 1);' in protected
assert "private static final Map<Object, Object> DOWNLOAD_PARENTS" in protected
assert "private static Object downloadParent(Object message)" in protected
assert "private static void releaseDownloadParent(Object message)" in protected
assert "parent = message;" in protected
assert "parent = new Object();" not in protected
assert "DOWNLOAD_PARENT_MESSAGES.put(parent, parent)" in protected
assert "DOWNLOAD_KEY_MESSAGES.put(mediaKey, parent)" in protected
assert "ConcurrentHashMap<String, FutureTask<File>> MEDIA_DOWNLOADS" in protected
assert "private static String mediaDownloadKey(Object message)" in protected
assert 'field(identity, "id")' in protected
assert 'field(identity, "access_hash")' in protected
assert 'field(identity, "dc_id")' in protected
assert 'return account + (document != null ? ":document:" : ":photo:")' in protected
assert "mediaDownloadIdentitySource(Object message)" in protected
assert "ConcurrentHashMap<String, Boolean> NATIVE_DOWNLOADS" in protected
assert "NATIVE_DOWNLOADS.putIfAbsent(mediaKey, Boolean.TRUE)" in protected
assert "NATIVE_DOWNLOADS.remove(failureKey)" in protected
assert "PROTECTED_FILE_DOWNLOADS" in protected
assert "shouldPreserveProtectedDownload(Object loader, String fileName)" in protected
assert "trackProtectedFile(loader, nativeFileName, mediaKey)" in protected
assert "releaseProtectedFile(message, failureKey)" in protected
assert '(!MEDIA_DOWNLOADS.containsKey(key) && !NATIVE_DOWNLOADS.containsKey(key))' in protected
assert 'NATIVE_DOWNLOADS.remove(failureKey);\n                    idle = 0;' in protected
assert "private static File fetchSingle(Progress progress, Object message)" in protected
assert '"download-join"' in protected
# FileLoadOperation.o0 must be the real MessageObject so Telegram's native FileRefController
# can resolve the source chat/message and build the correctly obfuscated getMessages request.
assert 'field(operation, "o0")' in protected
assert 'DOWNLOAD_PARENT_KEYS.get(parent)' in protected
assert 'field(operation, "Q")' not in protected
assert "IdentityHashMap<Object, String> DOWNLOAD_PARENT_KEYS" in protected
assert "DOWNLOAD_PARENT_KEYS.put(parent, mediaKey)" in protected
assert "DOWNLOAD_PARENT_KEYS.remove(parent)" in protected
assert "DOWNLOAD_PARENT_MESSAGES.put(parent, parent)" in protected
assert "DOWNLOAD_PARENT_ACCOUNTS" not in protected
assert "DOWNLOAD_KEY_ACCOUNTS" not in protected
assert "private static String operationFileName(Object operation)" in protected
assert 'field(operation, "I0")' in protected
assert "protectedMediaKeyForFileName(fileName)" in protected
assert "matches.size() == 1 ? matches.iterator().next() : null" in protected
assert "isProtectedFileKeyTracked(key)" in protected
assert 'correlation = "file-name"' in protected
assert "recordFileReferenceExpired(Object operation)" in protected
assert "queueNativeReferenceRefresh(key, message, " in protected
assert "DOWNLOAD_REFERENCE_REFRESHES.putIfAbsent(key, candidate)" in protected
assert "currentMediaFileReference(Object message)" in protected
assert "awaitNativeReferenceRefresh(String key, Object message, byte[] previous)" in protected
assert "NATIVE_REFERENCE_REFRESH_TIMEOUT_MS" in protected
assert "NATIVE_REFERENCE_REFRESHED" in protected
assert "awaitNativeResume(Object message, boolean requireNativeResume)" in protected
assert "recordFileReferenceRefreshCompleted(Object operation)" in protected
assert "source=telegram-file-ref-controller" in protected
assert "referenceRefresh.isDone()" in protected
assert "Reference.refresh(" not in protected
assert "telegram.refresh(" not in protected
assert "TL_messages_getMessages" not in protected
assert "TL_channels_getMessages" not in protected
assert "if (staleReference(answer))" in protected
assert "using Telegram FileLoader and its native FileRefController refresh" in protected
assert '"download-file-reference-expired"' in protected
assert "FileRefController may have restarted FileLoader itself" in protected

patch_source = read("patches/src/main/kotlin/app/template/patches/telegram/content/TelegramBypassChannelRestrictionsPatch.kt")
fingerprints = read("patches/src/main/kotlin/app/template/patches/telegram/TelegramFingerprints.kt")
assert 'recordFileReferenceExpired(Ljava/lang/Object;)V' in patch_source
assert "TelegramAndroidFileLoadOperationFileReferenceExpiredFingerprint" in patch_source
assert "TelegramWebFileLoadOperationFileReferenceExpiredFingerprint" in patch_source
assert "TelegramAndroidFileLoadOperationFileReferenceExpiredFingerprint" in fingerprints
assert "TelegramWebFileLoadOperationFileReferenceExpiredFingerprint" in fingerprints
assert "TelegramAndroidFileLoadOperationReferenceRefreshCompletedFingerprint" in patch_source
assert "TelegramWebFileLoadOperationReferenceRefreshCompletedFingerprint" in patch_source
assert "TelegramAndroidFileLoadOperationReferenceRefreshCompletedFingerprint" in fingerprints
assert "TelegramWebFileLoadOperationReferenceRefreshCompletedFingerprint" in fingerprints
assert "recordFileReferenceRefreshCompleted(Ljava/lang/Object;)V" in patch_source
# Repeated SendMessagesHelper hook entries for the same account/destination/message batch
# must not start multiple sendAll workers and multiple native downloads.
assert "ConcurrentHashMap<String, Boolean> ACTIVE_FORWARD_BATCHES" in protected
assert "forwardBatchKey(account, dialog, copies)" in protected
assert "ACTIVE_FORWARD_BATCHES.putIfAbsent(dispatchKey, Boolean.TRUE)" in protected
assert "sendAll(helper, account, dialog, copies, dispatchKey)" in protected
assert "ACTIVE_FORWARD_BATCHES.remove(dispatchKey)" in protected
assert "FileLoader remained inactive without a complete file" in protected
assert "boolean alreadyLoading = telegram.loading(message);" in protected
assert 'Class.forName("org.telegram.tgnet.TLRPC$PhotoSize", true, loader)' in protected
assert 'Class.forName("org.telegram.tgnet.TLRPC$Photo", true, loader)' in protected
assert 'findExactMethod(type, "i", true, photoSizeType, photoType)' in protected
assert 'findImageLocation(imageLocation, size, photo)' in protected
assert 'findImageLocation(imageLocation, size.getClass(), photo.getClass())' not in protected


forwarding = read("extensions/extension/src/main/java/app/template/extension/telegram/MorpheForwardingRuntime.java")
assert 'MorpheDiagnostics.record("forwarding-runtime", "install-request"' in forwarding
assert 'MorpheDiagnostics.failure("forwarding-runtime", "listener-setup"' in forwarding
assert 'MorpheDiagnostics.failure("forwarding-runtime", "account-listener-registration"' in forwarding

keepalive = read("extensions/extension/src/main/java/app/template/extension/telegram/MorpheTelegramKeepAlive.java")
assert 'MorpheDiagnostics.failure("keep-alive"' in keepalive
service = read("extensions/extension/src/main/java/app/template/extension/telegram/MorpheForwardingKeepAliveService.java")
assert 'MorpheDiagnostics.record("keep-alive-service", "on-create"' in service
assert 'MorpheDiagnostics.failure("keep-alive-service", "foreground-start"' in service

settings_entry = read("extensions/extension/src/main/java/app/template/extension/telegram/MorpheSettingsEntry.java")
assert 'MorpheDiagnostics.failure("settings-entry", "row-insert"' in settings_entry
assert 'MorpheDiagnostics.failure("settings-entry", "icon-bind"' in settings_entry
assert 'MorpheDiagnostics.failure("settings-entry", "open-activity"' in settings_entry

timed = read("extensions/extension/src/main/java/app/template/extension/telegram/TelegramAntiDisappearingRuntime.java")
assert 'MorpheDiagnostics.failure("anti-disappearing"' in timed

coordinator = read("extensions/extension/src/main/java/app/template/extension/forwarding/ForwardingCoordinator.java")
assert 'MorpheDiagnostics.failure("forwarding-coordinator"' in coordinator
assert 'MorpheDiagnostics.warning("forwarding-coordinator"' in coordinator
assert '"incoming-event", "RECEIVED"' in coordinator
assert '"rule-match", "MATCHED"' in coordinator
assert '"rule-match", "NO_MATCH"' in coordinator

settings = read("extensions/extension/src/main/java/app/template/extension/telegram/MorpheSettingsActivity.java")
assert 'Button exportDiagnostics = button("Export diagnostics log")' in settings
assert "MorpheDiagnostics.copyTo(out)" in settings
assert '"Morphe-Diagnostics-Export"' in settings

print("PASS persistent diagnostics: bounded queue, rotation, uncaught exceptions, startup, forwarding, protected media, timed media, keep-alive and export")
