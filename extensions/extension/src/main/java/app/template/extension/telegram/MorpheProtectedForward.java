/*
 * Copyright 2026 HushTelegram contributors
 * https://github.com/SysAdminDoc/HushTelegram
 */
package app.template.extension.telegram;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;


import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.URLConnection;
import java.lang.reflect.Proxy;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Telegram's own Forward out of a chat or channel that turns forwarding off (#73). With Bypass
 * channel restrictions on, Telegram offers Forward there, but its servers refuse to forward those
 * messages, so nothing would arrive. Called first in {@code SendMessagesHelper.sendMessage(ArrayList, ...)},
 * which every forward goes through (the Forward picker, the share sheet, Quick forward and Repeat),
 * it takes those messages out and sends each as a new message instead. The rest go to Telegram as
 * before. A secret chat is left alone, since Telegram sends copies there itself.
 *
 * <p>A photo, video or file goes out by reference first (#84): the send names the photo or document
 * Telegram's server already holds, the way Telegram's own copy to a secret chat does, so nothing is
 * downloaded or uploaded again, captions keep their formatting, and an album stays one album. A file
 * reference gone stale on the phone is fetched fresh and the send asked again. When the server turns
 * the file down, only that message goes the download route: the file from the phone, downloaded first
 * when it isn't there yet. Telegram's server refuses a protected chat's files by reference
 * (CHAT_FORWARDS_RESTRICTED), so after one refusal that chat's other messages in the forward skip the
 * ask, and their downloads start a few ahead. A short flood wait is sat out; a long one ends the
 * forward. Text goes out as new text.
 */
public final class MorpheProtectedForward {
    private MorpheProtectedForward() {}

    /** How a message is sent again: as text, a photo, a video, or a file (voice, music, stickers and documents). */
    enum Kind { TEXT, PHOTO, VIDEO, FILE }

    /** One message to send again, and how. */
    static final class Copy {
        final Object message;
        final Kind kind;

        Copy(Object message, Kind kind) {
            this.message = message;
            this.kind = kind;
        }
    }

    /** What a send by reference answers when the server hasn't answered in time. Nothing goes again then. */
    static final String UNANSWERED = "HUSH_UNANSWERED";

    /** Telegram's side; the real implementation calls Telegram's native methods, while tests can swap it. */
    interface Telegram {
        /** Whether the chat is a secret chat. */
        boolean secret(long dialog);

        /** Telegram's own answer to whether the message may not be forwarded, whatever the switch says. */
        boolean restricted(Object message);

        int type(Object message);

        int account(Object message);

        /** The message's text, or its caption. */
        String text(Object message);

        /** The document's own file name, null or empty when it has none. */
        String documentName(Object message);

        /** The message's photo or file once it's on the phone, or null. */
        File file(Object message);

        /** Starts downloading the message's photo or document. False when it has neither. */
        boolean load(Object message);

        /** Whether Telegram is downloading that photo or document right now. */
        boolean loading(Object message);

        boolean sendText(int account, long dialog, Object message);

        boolean sendPhoto(int account, long dialog, String path, String caption, Object sourceMessage);

        boolean sendVideo(int account, long dialog, String path, String caption, Object sourceMessage);

        boolean sendFile(int account, long dialog, String path, String mime, String caption, Object sourceMessage);

        /** The message's album, 0 when it isn't in one. */
        long album(Object message);

        /**
         * Sends the messages' own photos and files to the chat by reference, as one message or one
         * album, and waits for the server: null when they can't go that way, "" once the server took
         * them, {@link #UNANSWERED}, or else the server's error.
         */
        String sendByReference(int account, long dialog, List<Object> messages) throws InterruptedException;

        /** The chat the message was posted in, as Telegram's dialog id, 0 when it can't be told. */
        long source(Object message);

        /**
         * Asks the server for the messages again and puts their fresh file references on their photos
         * and documents. False when that didn't work.
         */
        boolean refresh(int account, List<Object> messages) throws InterruptedException;
    }

    static Telegram telegram = new Telegram() {
        @Override public boolean secret(long dialog) { return MorpheProtectedForward.secret(dialog); }

        @Override public boolean restricted(Object message) {
            MorpheProtectedForward.stockAnswers(true);
            try {
                return MorpheProtectedForward.restricted(message);
            } finally {
                MorpheProtectedForward.stockAnswers(false);
            }
        }

        @Override public int type(Object message) { return MorpheProtectedForward.type(message); }

        @Override public int account(Object message) { return MorpheProtectedForward.account(message); }

        @Override public String text(Object message) { return MorpheProtectedForward.text(message); }

        @Override public String documentName(Object message) { return MorpheProtectedForward.documentName(message); }

        @Override public File file(Object message) {
            String sent = attachPath(message);
            if (sent != null && !sent.isEmpty()) {
                File original = new File(sent);
                if (isCompleteMediaFile(original, message)) return original;
            }
            File cached = messageFile(message);
            return isCompleteMediaFile(cached, message) ? cached : null;
        }

        @Override public boolean load(Object message) { return MorpheProtectedForward.load(message); }

        @Override public boolean loading(Object message) { return MorpheProtectedForward.loading(message); }

        @Override public boolean sendText(int account, long dialog, Object text) {
            return MorpheProtectedForward.sendText(account, dialog, text);
        }

        @Override public boolean sendPhoto(int account, long dialog, String path, String caption, Object sourceMessage) {
            return MorpheProtectedForward.sendPhoto(account, dialog, path, caption, sourceMessage);
        }

        @Override public boolean sendVideo(int account, long dialog, String path, String caption, Object sourceMessage) {
            return MorpheProtectedForward.sendVideo(account, dialog, path, caption, sourceMessage);
        }

        @Override public boolean sendFile(int account, long dialog, String path, String mime, String caption, Object sourceMessage) {
            return MorpheProtectedForward.sendFile(account, dialog, path, mime, caption, sourceMessage);
        }

        @Override public long album(Object message) {
            return byReference() ? Reference.album(owner(message)) : 0;
        }

        @Override public String sendByReference(int account, long dialog, List<Object> messages) throws InterruptedException {
            return byReference() ? Reference.send(account, dialog, messages) : null;
        }

        @Override public long source(Object message) {
            return byReference() ? Reference.source(owner(message)) : 0;
        }

        @Override public boolean refresh(int account, List<Object> messages) throws InterruptedException {
            return byReference() && Reference.refresh(account, messages);
        }
    };

    /**
     * Each forward runs here off Telegram's own thread, its copies one at a time in the order they
     * were picked. Forwards don't share a thread, so one waiting on a long download doesn't hold up
     * the next. Tests swap in a direct one.
     */
    static Executor work = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "Morphe Protected Forward");
        thread.setDaemon(true);
        return thread;
    });

    /** Refresh work must not block Telegram's FileLoader callback or the forwarding worker. */
    private static final Executor referenceRefreshWork = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "Morphe File Reference Refresh");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * FileLoader associates cancellation with its parent object. A Telegram cell can cancel the
     * MessageObject's own preview request while this worker is downloading the same protected media.
     * Give this queue a stable, private parent token so UI detach/cancel operations cannot cancel
     * the protected-forward request. The token is reused across retries and look-ahead starts.
     */
    private static final Map<Object, Object> DOWNLOAD_PARENTS = new IdentityHashMap<>();

    /**
     * A forwarding rule can target several destinations, and Telegram may invoke the native
     * forward hook once per destination. Share one physical download per account/cache key;
     * otherwise independent workers repeatedly restart the same FileLoader operation.
     */
    private static final ConcurrentHashMap<String, FutureTask<File>> MEDIA_DOWNLOADS = new ConcurrentHashMap<>();

    /**
     * Native starts initiated by look-ahead and by the foreground worker must also be single-flight.
     * MEDIA_DOWNLOADS protects waiters; this lease protects the underlying FileLoader operation.
     * It is released whenever polling proves that the native operation has gone idle.
     */
    private static final ConcurrentHashMap<String, Boolean> NATIVE_DOWNLOADS = new ConcurrentHashMap<>();

    /** Active protected media keyed by the exact FileLoader instance and native filename. */
    private static final IdentityHashMap<Object, Map<String, String>> PROTECTED_FILE_DOWNLOADS = new IdentityHashMap<>();

    /** Reverse lookup of FileLoadOperation.o0 (the exact parent token supplied to FileLoader). */
    private static final IdentityHashMap<Object, String> DOWNLOAD_PARENT_KEYS = new IdentityHashMap<>();
    private static final IdentityHashMap<Object, Object> DOWNLOAD_PARENT_MESSAGES = new IdentityHashMap<>();
    private static final IdentityHashMap<Object, Integer> DOWNLOAD_PARENT_ACCOUNTS = new IdentityHashMap<>();
    /** Cache-key fallback for callbacks whose native parent is not our isolated token. */
    private static final ConcurrentHashMap<String, Object> DOWNLOAD_KEY_MESSAGES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Integer> DOWNLOAD_KEY_ACCOUNTS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, FutureTask<Boolean>> DOWNLOAD_REFERENCE_REFRESHES = new ConcurrentHashMap<>();

    /** Prevent repeated native forward-hook entries from dispatching the same protected batch twice. */
    private static final ConcurrentHashMap<String, Boolean> ACTIVE_FORWARD_BATCHES = new ConcurrentHashMap<>();

    /** Native FileLoader failures for active protected-forward requests, keyed by our parent token. */
    private static final ConcurrentHashMap<String, String> DOWNLOAD_FAILURES = new ConcurrentHashMap<>();

    /**
     * Called from Telegram 13.5.0 FileLoadOperation's exact error callback in both APK variants.
     * The operation does not store an account id: o0 is the parent object passed by FileLoader.Y/a0.
     * Resolve that object by identity to the active protected-forward cache key.
     */
    public static void recordFileLoaderFailure(Object operation, Object error) {
        try {
            Object parent = field(operation, "o0");
            Object rawText = field(error, "text");
            if (parent == null || rawText == null) return;
            String key;
            synchronized (DOWNLOAD_PARENTS) {
                key = DOWNLOAD_PARENT_KEYS.get(parent);
            }
            if (key == null || (!MEDIA_DOWNLOADS.containsKey(key) && !NATIVE_DOWNLOADS.containsKey(key))) return;
            String nativeReason = reason(String.valueOf(rawText));
            if ("UNKNOWN".equals(nativeReason)) return;
            DOWNLOAD_FAILURES.put(key, nativeReason);
            MorpheDiagnostics.warning("protected-forward", "download-native-failure",
                    "reason=" + nativeReason + "; parentMatched=true");
            if (staleReference(nativeReason)) {
                queueNativeReferenceRefresh(key, parent, "native-file-loader-error");
            }
        } catch (Throwable ignored) {
            // A diagnostics callback must never interfere with Telegram's native FileLoader error path.
        }
    }

    /**
     * FileLoadOperation.p() is Telegram's native file-reference-expired callback. It forwards
     * its o0 parent to FileRefController.u(), which rebuilds the correct messages.getMessages or
     * channels.getMessages request for the real MessageObject and applies the fresh reference.
     * We only observe that native refresh and let the download worker wait for its result.
     */
    public static void recordFileReferenceExpired(Object operation) {
        try {
            Object parent = field(operation, "o0");
            String key;
            Object message;
            synchronized (DOWNLOAD_PARENTS) {
                key = DOWNLOAD_PARENT_KEYS.get(parent);
                message = DOWNLOAD_PARENT_MESSAGES.get(parent);
            }
            boolean parentMatched = key != null;
            String correlation = parentMatched ? "parent" : "none";
            if (key == null || message == null) {
                String fileName = operationFileName(operation);
                String fileNameKey = protectedMediaKeyForFileName(fileName);
                if (fileNameKey != null) {
                    key = fileNameKey;
                    correlation = "file-name";
                    message = DOWNLOAD_KEY_MESSAGES.get(key);
                }
            }
            boolean active = key != null && (MEDIA_DOWNLOADS.containsKey(key)
                    || NATIVE_DOWNLOADS.containsKey(key) || isProtectedFileKeyTracked(key));
            if (key == null || message == null || !active) {
                MorpheDiagnostics.record("protected-forward", "download-file-reference-expired", "UNMATCHED",
                        "parentMatched=" + parentMatched + "; fileNameMatched=" + "file-name".equals(correlation)
                                + "; messageMatched=" + (message != null) + "; activeProtectedDownload=" + active);
                return;
            }
            queueNativeReferenceRefresh(key, message, "file-reference-expired");
        } catch (Throwable failure) {
            MorpheDiagnostics.failure("protected-forward", "download-file-reference-expired", failure);
        }
    }

    /**
     * A FileLoader cache filename is a location-derived value, not a stable media identity.
     * Different MessageObject/ImageLocation wrappers for the same Telegram photo can therefore
     * produce different Java single-flight keys while FileLoader ultimately targets the same media.
     * Prefer the protocol object's id/access_hash/dc_id; use the native cache name only as fallback.
     */
    private static String mediaDownloadKey(Object message) {
        int account = account(message);
        Object media = field(owner(message), "media");
        Object document = field(media, "document");
        Object photo = field(media, "photo");
        Object identity = document != null ? document : photo;
        long id = number(field(identity, "id"));
        if (identity != null && id != 0L) {
            long accessHash = number(field(identity, "access_hash"));
            long dcId = number(field(identity, "dc_id"));
            return account + (document != null ? ":document:" : ":photo:")
                    + id + ":" + accessHash + ":" + dcId;
        }
        String name = loadingFileName(message);
        if (name != null && !name.isEmpty()) return account + ":cache:" + name;
        Object messageOwner = owner(message);
        return account + ":message@" + System.identityHashCode(messageOwner == null ? message : messageOwner);
    }

    /** A privacy-safe label for diagnostics; never logs the underlying Telegram media id. */
    private static String mediaDownloadIdentitySource(Object message) {
        Object media = field(owner(message), "media");
        Object document = field(media, "document");
        Object photo = field(media, "photo");
        Object identity = document != null ? document : photo;
        if (identity != null && number(field(identity, "id")) != 0L) {
            return document != null ? "document-id" : "photo-id";
        }
        String name = loadingFileName(message);
        return name != null && !name.isEmpty() ? "cache-name" : "message-identity";
    }


    private static void trackProtectedFile(Object loader, String fileName, String mediaKey) {
        if (loader == null || fileName == null || fileName.isEmpty()) return;
        synchronized (PROTECTED_FILE_DOWNLOADS) {
            Map<String, String> files = PROTECTED_FILE_DOWNLOADS.get(loader);
            if (files == null) {
                files = new HashMap<>();
                PROTECTED_FILE_DOWNLOADS.put(loader, files);
            }
            files.put(fileName, mediaKey);
        }
    }

    private static String operationFileName(Object operation) {
        Object target = field(operation, "I0");
        return target instanceof File ? ((File) target).getName() : null;
    }

    private static byte[] currentMediaFileReference(Object message) {
        Object media = field(owner(message), "media");
        Object document = field(media, "document");
        Object photo = field(media, "photo");
        Object target = document != null ? document : photo;
        Object reference = field(target, "file_reference");
        return reference instanceof byte[] ? ((byte[]) reference).clone() : null;
    }

    private static boolean awaitNativeReferenceRefresh(Object message, byte[] previous) throws InterruptedException {
        long deadline = System.currentTimeMillis() + NATIVE_REFERENCE_REFRESH_TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            if (telegram.file(message) != null) return true;
            byte[] current = currentMediaFileReference(message);
            if (current != null && current.length > 0
                    && (previous == null || !java.util.Arrays.equals(previous, current))) return true;
            Thread.sleep(Math.max(100L, Math.min(pollMs, 500L)));
        }
        return false;
    }

    private static void queueNativeReferenceRefresh(String key, Object message, String reason) {
        if (key == null || message == null) return;
        byte[] previous = currentMediaFileReference(message);
        FutureTask<Boolean> candidate = new FutureTask<>(() -> awaitNativeReferenceRefresh(message, previous));
        FutureTask<Boolean> existing = DOWNLOAD_REFERENCE_REFRESHES.putIfAbsent(key, candidate);
        if (existing != null) {
            MorpheDiagnostics.record("protected-forward", "download-file-reference-expired", "REFRESH_JOINED",
                    "source=telegram-file-ref-controller; reason=" + reason);
            return;
        }
        MorpheDiagnostics.record("protected-forward", "download-file-reference-expired", "REFRESH_QUEUED",
                "source=telegram-file-ref-controller; reason=" + reason);
        try {
            referenceRefreshWork.execute(candidate);
        } catch (Throwable failure) {
            DOWNLOAD_REFERENCE_REFRESHES.remove(key, candidate);
            candidate.cancel(false);
            throw failure;
        }
    }

    private static String protectedMediaKeyForFileName(String fileName) {
        if (fileName == null || fileName.isEmpty()) return null;
        Set<String> matches = new HashSet<>();
        synchronized (PROTECTED_FILE_DOWNLOADS) {
            for (Map<String, String> files : PROTECTED_FILE_DOWNLOADS.values()) {
                String key = files.get(fileName);
                if (key != null) matches.add(key);
            }
        }
        return matches.size() == 1 ? matches.iterator().next() : null;
    }

    private static boolean isProtectedFileKeyTracked(String mediaKey) {
        synchronized (PROTECTED_FILE_DOWNLOADS) {
            for (Map<String, String> files : PROTECTED_FILE_DOWNLOADS.values()) {
                if (files.containsValue(mediaKey)) return true;
            }
        }
        return false;
    }

    private static void releaseProtectedFile(Object loader, String fileName, String mediaKey) {
        if (loader == null || fileName == null || fileName.isEmpty()) return;
        synchronized (PROTECTED_FILE_DOWNLOADS) {
            Map<String, String> files = PROTECTED_FILE_DOWNLOADS.get(loader);
            if (files == null || !mediaKey.equals(files.get(fileName))) return;
            files.remove(fileName);
            if (files.isEmpty()) PROTECTED_FILE_DOWNLOADS.remove(loader);
        }
    }

    private static void releaseProtectedFile(Object message, String mediaKey) {
        try {
            releaseProtectedFile(fileLoader(account(message)), loadingFileName(message), mediaKey);
        } catch (Throwable ignored) {
            // Cleanup must not interfere with Telegram's file-loader lifecycle.
        }
    }

    /** Called before Telegram's filename-based cancellation of a protected-forward download. */
    public static boolean shouldPreserveProtectedDownload(Object loader, String fileName) {
        if (loader == null || fileName == null) return false;
        String mediaKey;
        synchronized (PROTECTED_FILE_DOWNLOADS) {
            Map<String, String> files = PROTECTED_FILE_DOWNLOADS.get(loader);
            mediaKey = files == null ? null : files.get(fileName);
        }
        boolean preserve = mediaKey != null && NATIVE_DOWNLOADS.containsKey(mediaKey);
        if (preserve) {
            MorpheDiagnostics.record("protected-forward", "download-cancel-blocked", "BLOCKED",
                    "activeProtectedDownload=true; filename=redacted");
        }
        return preserve;
    }

    private static Object downloadParent(Object message) {
        Object ownerKey = owner(message);
        if (ownerKey == null) ownerKey = message;
        String mediaKey = mediaDownloadKey(message);
        synchronized (DOWNLOAD_PARENTS) {
            Object parent = DOWNLOAD_PARENTS.get(ownerKey);
            if (parent == null) {
                // FileLoadOperation.p() forwards this object to Telegram's FileRefController.
                // It must be the real MessageObject (Lg27 Android / Lh27 Web), not a private token.
                parent = message;
                DOWNLOAD_PARENTS.put(ownerKey, parent);
            }
            DOWNLOAD_PARENT_KEYS.put(parent, mediaKey);
            DOWNLOAD_PARENT_MESSAGES.put(parent, parent);
            DOWNLOAD_PARENT_ACCOUNTS.put(parent, Integer.valueOf(account(message)));
            DOWNLOAD_KEY_MESSAGES.put(mediaKey, parent);
            DOWNLOAD_KEY_ACCOUNTS.put(mediaKey, Integer.valueOf(account(message)));
            return parent;
        }
    }

    private static void releaseDownloadParent(Object message) {
        Object ownerKey = owner(message);
        if (ownerKey == null) ownerKey = message;
        synchronized (DOWNLOAD_PARENTS) {
            Object parent = DOWNLOAD_PARENTS.remove(ownerKey);
            if (parent != null) {
                String mediaKey = DOWNLOAD_PARENT_KEYS.remove(parent);
                Object trackedMessage = DOWNLOAD_PARENT_MESSAGES.remove(parent);
                DOWNLOAD_PARENT_ACCOUNTS.remove(parent);
                if (mediaKey != null && trackedMessage != null) {
                    DOWNLOAD_KEY_MESSAGES.remove(mediaKey, trackedMessage);
                    DOWNLOAD_KEY_ACCOUNTS.remove(mediaKey);
                }
            }
        }
    }

    /** How long Telegram's native FileRefController may take to replace an expired file reference. */
    static long NATIVE_REFERENCE_REFRESH_TIMEOUT_MS = 60_000L;

    /** How long a photo, video or file may take to download before it's given up on. Tests shorten it. */
    static long waitMs = 2L * 60 * 60 * 1000;

    /** How often a download is looked at. Tests shorten it. */
    static long pollMs = 500;

    /** Looks in a row with nothing downloading before the download is started again. */
    private static final int IDLE_POLLS = 6;

    /** Times a download that keeps stopping is started again before it's given up on. */
    static final int MAX_RESTARTS = 20;

    /** The most messages Telegram puts in one album. */
    static final int ALBUM_MAX = 10;

    /**
     * Errors about the chat it goes to, the account, or sending too fast. Sending the file another
     * way gets the same answer, so these end that message's send.
     */
    private static final String[] CHAT_REFUSALS = {
        "CHAT_WRITE_FORBIDDEN", "CHAT_SEND_", "CHAT_RESTRICTED", "CHAT_ADMIN_REQUIRED", "CHAT_GUEST_SEND_FORBIDDEN",
        "USER_BANNED_IN_CHANNEL", "CHANNEL_PRIVATE", "CHANNEL_INVALID", "PEER_ID_INVALID", "INPUT_USER_DEACTIVATED",
        "USER_IS_BLOCKED", "YOU_BLOCKED_USER", "USER_IS_BOT", "ALLOW_PAYMENT_REQUIRED", "PREMIUM_ACCOUNT_REQUIRED",
        "PRIVACY_PREMIUM_REQUIRED", "TOPIC_CLOSED", "TOPIC_DELETED", "VOICE_MESSAGES_FORBIDDEN",
    };

    /** Errors that ask to wait before sending again, each ending in the seconds to wait. */
    private static final String[] WAITS = { "FLOOD_WAIT_", "FLOOD_PREMIUM_WAIT_", "SLOWMODE_WAIT_" };

    /** The longest wait a forward sits out before asking again. A longer one ends the forward there. */
    static final int LONGEST_WAIT_S = 30;

    /** Times one message waits and asks again before the forward ends. */
    static final int MAX_WAITS = 3;

    /** How long a second of the server's wait lasts. Tests shorten it. */
    static long secondMs = 1000;

    /** What the server answers when the chat the file came from doesn't allow forwarding. */
    static final String FORWARDS_RESTRICTED = "CHAT_FORWARDS_RESTRICTED";

    /** Messages ahead whose downloads start early once their chat's files have to be downloaded. */
    static final int LOOK_AHEAD = 3;

    /**
     * Called first in Telegram's forward with the messages and the chat they go to. Sends the ones
     * Telegram's servers would refuse as new messages, on {@link #work}, and answers the rest for
     * Telegram to forward: the same list when nothing was taken out, null when nothing is left.
     */
    public static ArrayList<?> held(Object helper, ArrayList<?> messages, long dialog) {
        if (helper != null) androidVariant = helper.getClass().getName().equals("i5a");
        if (helper == null || messages == null || messages.isEmpty() || context() == null) return messages;
        CURRENT_HELPER.set(helper);
        try {
            Log.i(TAG, "Protected-forward hook reached; messageCount=" + messages.size()
                    + ", helper=" + helper.getClass().getName());
            MorpheDiagnostics.record("protected-forward", "hook-entry", "OK",
                    "messageCount=" + messages.size() + "; profile=" + (androidVariant ? "android" : "web"));
            // The Manager-selected patch is the enable switch.
            if (telegram.secret(dialog)) return messages;
            ArrayList<Object> rest = new ArrayList<>(messages.size());
            List<Copy> copies = new ArrayList<>();
            for (Object message : messages) {
                Kind kind = kind(telegram.type(message));
                if (kind != null && telegram.restricted(message)) copies.add(new Copy(message, kind));
                else rest.add(message);
            }
            if (copies.isEmpty()) {
                Log.d(TAG, "Protected-forward hook found no protected messages in this batch");
                return messages;
            }
            int account = telegram.account(copies.get(0).message);
            Log.i(TAG, "Intercepting protected-forward batch; protectedCount=" + copies.size()
                    + ", stockCount=" + rest.size());
            MorpheDiagnostics.record("protected-forward", "batch-classification", "INTERCEPTED",
                    "protectedCount=" + copies.size() + "; stockCount=" + rest.size());
            String dispatchKey = forwardBatchKey(account, dialog, copies);
            if (ACTIVE_FORWARD_BATCHES.putIfAbsent(dispatchKey, Boolean.TRUE) != null) {
                MorpheDiagnostics.record("protected-forward", "forward-dispatch", "JOINED",
                        "duplicateProtectedBatch=true; protectedCount=" + copies.size());
                return rest.isEmpty() ? null : rest;
            }
            try {
                work.execute(() -> sendAll(helper, account, dialog, copies, dispatchKey));
            } catch (Throwable dispatchFailure) {
                ACTIVE_FORWARD_BATCHES.remove(dispatchKey);
                throw dispatchFailure;
            }
            MorpheDiagnostics.record("protected-forward", "forward-dispatch", "STARTED",
                    "protectedCount=" + copies.size() + "; stockCount=" + rest.size());
            HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected forward queued for re-send");
            return rest.isEmpty() ? null : rest;
        } catch (Throwable failure) {
            HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected forward", failure);
            MorpheDiagnostics.failure("protected-forward", "hook-dispatch", failure);
            return messages;
        } finally {
            CURRENT_HELPER.remove();
        }
    }

    /** How Telegram's message type is sent again, or null for what can't be (polls, contacts, places, paid media). */
    static Kind kind(int type) {
        switch (type) {
            case 0: // text
            case 19: // big emoji
                return Kind.TEXT;
            case 1:
                return Kind.PHOTO;
            case 3: // video
            case 5: // round video
            case 8: // GIF
                return Kind.VIDEO;
            case 2: // voice
            case 9: // file
            case 13: // sticker
            case 14: // music
                return Kind.FILE;
            default:
                return null;
        }
    }

    /** What one forward has run into, for the one message it ends with. */
    private static final class Progress {
        final Context context;
        boolean toldWaiting;
        boolean nothingToLoad;
        boolean loadFailed;
        boolean refused;
        boolean tooFast;
        /** A long wait ended the forward: nothing after it goes. */
        boolean stopped;
        /** Chats whose files the server refused by reference. Their other messages skip the ask. */
        final Set<Long> refusingChats = new HashSet<>();

        Progress(Context context) {
            this.context = context;
        }
    }

    private static String forwardBatchKey(int account, long dialog, List<Copy> copies) {
        StringBuilder key = new StringBuilder().append(account).append(':').append(dialog);
        for (Copy copy : copies) {
            Object messageOwner = owner(copy.message);
            long source = sourceDialog(messageOwner);
            long id = number(field(messageOwner, "id"));
            if (id == 0L) id = System.identityHashCode(messageOwner == null ? copy.message : messageOwner);
            key.append('|').append(source).append(':').append(id)
                    .append(':').append(number(field(messageOwner, "grouped_id")))
                    .append(':').append(copy.kind.ordinal());
        }
        return key.toString();
    }

    private static void sendAll(Object helper, int account, long dialog, List<Copy> copies, String dispatchKey) {
        CURRENT_HELPER.set(helper);
        try {
        Context context = context();
        Progress progress = new Progress(context);
        List<List<Copy>> groups = groups(copies);
        for (int index = 0; index < groups.size() && !progress.stopped; index++) {
            List<Copy> group = groups.get(index);
            try {
                if (sentByReference(progress, account, dialog, groups, index)) continue;
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
                return;
            } catch (Throwable failure) {
                HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected forward by reference", failure);
                Logger.printInfo(() -> "Protected forward downloads " + what(group) + ": the send by reference failed");
            }
            for (Copy copy : group) {
                try {
                    send(progress, account, dialog, copy);
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Throwable failure) {
                    HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected forward send", failure);
                    progress.refused = true;
                }
            }
        }
        if (progress.loadFailed) feedback(context, "Couldn't download that. Try again.");
        else if (progress.nothingToLoad) feedback(context, "Open it first to download it");
        else if (progress.refused) feedback(context, "Can't forward there");
        else if (progress.tooFast) feedback(context, "Couldn't complete that action. Try again.");
        } finally {
            CURRENT_HELPER.remove();
            ACTIVE_FORWARD_BATCHES.remove(dispatchKey);
        }
    }

    /**
     * The copies in the order they were picked, a run of photos, videos and files from one album
     * together, so it goes out as one album again, and everything else alone.
     */
    static List<List<Copy>> groups(List<Copy> copies) {
        List<List<Copy>> groups = new ArrayList<>();
        List<Copy> last = null;
        long lastAlbum = 0;
        for (Copy copy : copies) {
            long album = copy.kind == Kind.TEXT ? 0 : telegram.album(copy.message);
            if (album != 0 && album == lastAlbum && last.size() < ALBUM_MAX) {
                last.add(copy);
                continue;
            }
            last = new ArrayList<>();
            last.add(copy);
            groups.add(last);
            lastAlbum = album;
        }
        return groups;
    }

    /**
     * Sends the group at [index]'s photos and files by reference. True when that settled it: sent, or
     * turned down for a reason no other way of sending gets past. False leaves that group alone to the
     * download route; the next group asks again.
     */
    private static boolean sentByReference(Progress progress, int account, long dialog, List<List<Copy>> groups, int index)
            throws InterruptedException {
        List<Copy> group = groups.get(index);
        if (group.get(0).kind == Kind.TEXT) return false;
        long source = telegram.source(group.get(0).message);
        if (source != 0 && progress.refusingChats.contains(source)) {
            startEarly(groups, index, source);
            fellBack(group, "its chat refused it earlier", "its chat's files were refused by reference earlier in this forward");
            return false;
        }
        List<Object> messages = new ArrayList<>(group.size());
        for (Copy copy : group) messages.add(copy.message);
        boolean refreshed = false;
        int waits = 0;
        while (true) {
            String answer = telegram.sendByReference(account, dialog, messages);
            if (answer == null) {
                Logger.printInfo(() -> "Protected forward downloads " + what(group) + ": it can't go by reference here");
                return false;
            }
            if (answer.isEmpty()) {
                HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media sent by reference");
                return true;
            }
            if (answer.equals(UNANSWERED)) {
                // It may still arrive, so it isn't sent a second time.
                HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media send unanswered");
                return true;
            }
            String reason = reason(answer);
            long wait = waitSeconds(answer);
            if (wait >= 0) {
                if (wait <= LONGEST_WAIT_S && waits++ < MAX_WAITS) {
                    Logger.printInfo(() -> "Protected forward waits before asking again: the server answered " + reason);
                    Thread.sleep(wait * secondMs);
                    continue;
                }
                // Every later send would get the same answer, so the forward ends here.
                progress.tooFast = true;
                progress.stopped = true;
                HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected forward ended by a long wait");
                Logger.printInfo(() -> "Protected forward ends: the server answered " + reason);
                return true;
            }
            if (startsWithAny(answer, CHAT_REFUSALS)) {
                progress.refused = true;
                return true;
            }
            if (!refreshed && staleReference(answer)) {
                refreshed = true;
                if (telegram.refresh(account, messages)) {
                    HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media file reference refreshed");
                    continue;
                }
                fellBack(group, "the server answered " + label(answer), "the server answered " + reason + " and fresh file references didn't come");
                return false;
            }
            if (answer.startsWith(FORWARDS_RESTRICTED) && source != 0) {
                progress.refusingChats.add(source);
                startEarly(groups, index, source);
            }
            fellBack(group, "the server answered " + label(answer), "the server answered " + reason);
            return false;
        }
    }

    /** Notes why the group goes the download route: [count] for the hook report, [why] for the log. */
    private static void fellBack(List<Copy> group, String count, String why) {
        HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media download fallback started, " + count);
        Logger.printInfo(() -> "Protected forward downloads " + what(group) + ": " + why);
    }

    /** What the group holds, for the log: never a chat, message or file id. */
    static String what(List<Copy> group) {
        if (group.size() > 1) return "an album of " + group.size();
        switch (group.get(0).kind) {
            case PHOTO: return "a photo";
            case VIDEO: return "a video";
            case FILE: return "a file";
            default: return "a text";
        }
    }

    /**
     * Starts the downloads of the next few messages from the chat that has to go the download route,
     * so each is there or on its way when its turn comes. The group's first message is left to
     * {@link #fetch}, which starts it now.
     */
    private static void startEarly(List<List<Copy>> groups, int index, long source) {
        int started = 0;
        boolean first = true;
        for (int at = index; at < groups.size() && started < LOOK_AHEAD; at++) {
            for (Copy copy : groups.get(at)) {
                if (first) {
                    first = false;
                    continue;
                }
                if (started >= LOOK_AHEAD) break;
                if (copy.kind == Kind.TEXT || telegram.source(copy.message) != source) continue;
                if (telegram.file(copy.message) != null || telegram.loading(copy.message)) continue;
                if (telegram.load(copy.message)) started++;
            }
        }
    }

    /** The server's error as it goes in the log: its leading capitals, digits and underscores, kept short. */
    static String reason(String answer) {
        int end = 0;
        while (end < answer.length() && end < 64) {
            char c = answer.charAt(end);
            if ((c < 'A' || c > 'Z') && (c < '0' || c > '9') && c != '_') break;
            end++;
        }
        return end == 0 ? "UNKNOWN" : answer.substring(0, end);
    }

    /** The error as one hook report line counts it: digits (a wait, an album place) folded to N. */
    static String label(String answer) {
        return reason(answer).replaceAll("[0-9]+", "N");
    }

    /** The seconds a wait error asks for, past the longest wait when it doesn't say, or -1 for another error. */
    static long waitSeconds(String answer) {
        for (String prefix : WAITS) {
            if (!answer.startsWith(prefix)) continue;
            try {
                return Math.max(0, Long.parseLong(answer.substring(prefix.length())));
            } catch (NumberFormatException unreadable) {
                return Long.MAX_VALUE / 1000;
            }
        }
        return -1;
    }

    /** Whether the server turned the file down for a file reference gone stale on the phone. */
    static boolean staleReference(String answer) {
        return answer.startsWith("FILE_REFERENCE_") || answer.startsWith("FILEREF_");
    }

    private static boolean startsWithAny(String text, String[] prefixes) {
        for (String prefix : prefixes) {
            if (text.startsWith(prefix)) return true;
        }
        return false;
    }

    /** Sends the copy, noting on [progress] what kept it from going out. */
    private static void send(Progress progress, int account, long dialog, Copy copy) throws Exception {
        String text = telegram.text(copy.message);
        if (copy.kind == Kind.TEXT) {
            if (text == null || text.isEmpty() || !telegram.sendText(account, dialog, copy.message)) progress.refused = true;
            return;
        }
        File file = fetch(progress, copy.message);
        if (file == null) return;
        Context context = progress.context;
        String name = displayName(telegram.documentName(copy.message), file.getName());
        // Sent from a copy in the cache under the document's own name, the way Forward as copy does.
        String path = renamed(context, file, name).getPath();
        boolean sent;
        switch (copy.kind) {
            case PHOTO:
                sent = telegram.sendPhoto(account, dialog, path, text, copy.message);
                break;
            case VIDEO:
                sent = telegram.sendVideo(account, dialog, path, text, copy.message);
                break;
            default:
                sent = telegram.sendFile(account, dialog, path, mimeOf(name), text, copy.message);
        }
        if (sent) {
            HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media queued with native composer");
            MorpheDiagnostics.record("protected-forward", "media-composer-handoff", "QUEUED",
                    "kind=" + copy.kind.name().toLowerCase(java.util.Locale.ROOT));
        } else {
            progress.refused = true;
            MorpheDiagnostics.warning("protected-forward", "media-composer-handoff", "Native media composer rejected the prepared file");
        }
    }

    /**
     * The message's file, downloading it first when it isn't on the phone. Telegram drops a download
     * when anything else showing that file lets go of it, a video preview scrolling away for one, so
     * a download that stopped without the file arriving is started again.
     */
    private static File fetch(Progress progress, Object message) throws InterruptedException {
        String key = mediaDownloadKey(message);
        FutureTask<File> candidate = new FutureTask<>(() -> fetchSingle(progress, message));
        FutureTask<File> task = MEDIA_DOWNLOADS.putIfAbsent(key, candidate);
        if (task == null) {
            task = candidate;
            task.run();
        } else {
            MorpheDiagnostics.record("protected-forward", "download-join", "WAITING",
                    "sharedInFlight=true; media=" + (field(field(owner(message), "media"), "photo") != null ? "photo" : "document"));
        }
        try {
            return task.get();
        } catch (ExecutionException failure) {
            Throwable cause = failure.getCause();
            if (cause instanceof InterruptedException) throw (InterruptedException) cause;
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            throw new IllegalStateException("Protected media download worker failed", cause);
        } finally {
            if (task.isDone()) MEDIA_DOWNLOADS.remove(key, task);
        }
    }

    private static File fetchSingle(Progress progress, Object message) throws InterruptedException {
        File file = telegram.file(message);
        if (file != null) {
            Log.d(TAG, "Protected media cache hit: complete local file, bytes=" + file.length());
            MorpheDiagnostics.record("protected-forward", "download-cache", "HIT", "bytes=" + file.length());
            return file;
        }
        String failureKey = mediaDownloadKey(message);
        DOWNLOAD_FAILURES.remove(failureKey);
        boolean alreadyLoading = telegram.loading(message);
        boolean started = alreadyLoading || telegram.load(message);
        String mediaKind = field(field(owner(message), "media"), "photo") != null ? "photo" : "document";
        Log.d(TAG, "Protected media download request: started=" + started + ", alreadyLoading=" + alreadyLoading
                + ", mediaKind=" + mediaKind);
        MorpheDiagnostics.record("protected-forward", "download-start",
                alreadyLoading ? "ALREADY_ACTIVE" : (started ? "STARTED" : "REJECTED"),
                "media=" + mediaKind + "; nativeCacheMode=3; skippedDuplicateStart=" + alreadyLoading);
        if (!started) {
            progress.nothingToLoad = true;
            return null;
        }
        if (!progress.toldWaiting) {
            progress.toldWaiting = true;
            feedback(progress.context, "Downloading it first. It'll send when it's done.");
        }
        long startedAt = System.currentTimeMillis();
        long until = startedAt + waitMs;
        int idle = 0;
        int restarts = 0;
        int activePolls = 0;
        int inactivePolls = 0;
        boolean wasActive = false;
        boolean requestWasActive = false;
        boolean referenceRefreshed = false;
        boolean restartLimitReached = false;
        while (true) {
            file = telegram.file(message);
            if (file != null) {
                NATIVE_DOWNLOADS.remove(failureKey);
                releaseProtectedFile(message, failureKey);
                Log.d(TAG, "Protected media download completed: bytes=" + file.length());
                MorpheDiagnostics.record("protected-forward", "download-complete", "OK",
                        "bytes=" + file.length() + "; elapsedMs=" + (System.currentTimeMillis() - startedAt)
                                + "; activePolls=" + activePolls + "; inactivePolls=" + inactivePolls
                                + "; retries=" + restarts);
                DOWNLOAD_FAILURES.remove(failureKey);
                DOWNLOAD_REFERENCE_REFRESHES.remove(failureKey);
                releaseDownloadParent(message);
                return file;
            }
            if (System.currentTimeMillis() >= until) break;
            boolean active = telegram.loading(message);
            if (active) {
                activePolls++;
                if (!wasActive) {
                    MorpheDiagnostics.record("protected-forward", "download-active", "ACTIVE",
                            "media=" + mediaKind + "; retry=" + restarts);
                }
                wasActive = true;
                requestWasActive = true;
                idle = 0;
            } else {
                inactivePolls++;
                FutureTask<Boolean> referenceRefresh = DOWNLOAD_REFERENCE_REFRESHES.get(failureKey);
                if (referenceRefresh != null) {
                    if (!referenceRefresh.isDone()) {
                        // The stale native operation has ended; never retry with its old reference.
                        Thread.sleep(pollMs);
                        continue;
                    }
                    boolean refreshed = false;
                    try {
                        refreshed = referenceRefresh.get();
                    } catch (ExecutionException refreshFailure) {
                        MorpheDiagnostics.failure("protected-forward", "download-reference-refresh", refreshFailure.getCause());
                    }
                    DOWNLOAD_REFERENCE_REFRESHES.remove(failureKey, referenceRefresh);
                    MorpheDiagnostics.record("protected-forward", "download-reference-refresh",
                            refreshed ? "REFRESHED" : "FAILED", "source=telegram-file-ref-controller");
                    if (!refreshed) {
                        progress.loadFailed = true;
                        break;
                    }
                    // FileRefController may have restarted FileLoader itself. Do not cancel or
                    // duplicate that operation; only start a new one if it left the file idle.
                    if (telegram.loading(message)) {
                        idle = 0;
                        wasActive = true;
                        requestWasActive = true;
                        continue;
                    }
                    releaseProtectedFile(message, failureKey);
                    NATIVE_DOWNLOADS.remove(failureKey);
                    idle = 0;
                    wasActive = false;
                    requestWasActive = false;
                    boolean restarted = telegram.load(message);
                    MorpheDiagnostics.record("protected-forward", "download-retry",
                            restarted ? "RESTARTED" : "REJECTED",
                            "reason=native-refreshed-file-reference; retry=" + restarts);
                    if (restarted) continue;
                    progress.loadFailed = true;
                    break;
                }
                String nativeFailure = DOWNLOAD_FAILURES.remove(failureKey);
                if (nativeFailure != null) {
                    MorpheDiagnostics.warning("protected-forward", "download-native-failure",
                            "reason=" + nativeFailure + "; media=" + mediaKind
                                    + (staleReference(nativeFailure) ? "; awaiting=telegram-file-ref-controller" : ""));
                }
                wasActive = false;
                if (++idle >= IDLE_POLLS) {
                    if (requestWasActive) {
                        MorpheDiagnostics.warning("protected-forward", "download-inactive",
                                "FileLoader remained inactive without a complete file; media=" + mediaKind
                                        + "; elapsedMs=" + (System.currentTimeMillis() - startedAt)
                                        + "; activePolls=" + activePolls + "; inactivePolls=" + inactivePolls
                                        + "; retries=" + restarts);
                        requestWasActive = false;
                    }
                    if (restarts++ >= MAX_RESTARTS) {
                        restartLimitReached = true;
                        break;
                    }
                    idle = 0;
                    // The native key has remained absent for the full idle threshold. Only now
                    // release the lease and allow a fresh FileLoader operation to be registered.
                    releaseProtectedFile(message, failureKey);
                    NATIVE_DOWNLOADS.remove(failureKey);
                    boolean restarted = telegram.load(message);
                    MorpheDiagnostics.record("protected-forward", "download-retry", restarted ? "RESTARTED" : "REJECTED",
                            "media=" + mediaKind + "; retry=" + restarts + "; activeBeforeRetry=false");
                }
            }
            try {
                Thread.sleep(pollMs);
            } catch (InterruptedException interrupted) {
                FutureTask<Boolean> pendingRefresh = DOWNLOAD_REFERENCE_REFRESHES.remove(failureKey);
                if (pendingRefresh != null) pendingRefresh.cancel(false);
                NATIVE_DOWNLOADS.remove(failureKey);
                releaseProtectedFile(message, failureKey);
                releaseDownloadParent(message);
                throw interrupted;
            }
        }
        progress.loadFailed = true;
        DOWNLOAD_FAILURES.remove(failureKey);
        FutureTask<Boolean> pendingRefresh = DOWNLOAD_REFERENCE_REFRESHES.remove(failureKey);
        if (pendingRefresh != null) pendingRefresh.cancel(false);
        NATIVE_DOWNLOADS.remove(failureKey);
        releaseProtectedFile(message, failureKey);
        boolean activeAtTimeout = telegram.loading(message);
        releaseDownloadParent(message);
        MorpheDiagnostics.warning("protected-forward",
                restartLimitReached ? "download-restart-limit" : "download-timeout",
                "media=" + mediaKind + "; reason=" + (restartLimitReached ? "max-restarts" : "elapsed-time")
                        + "; timeoutMs=" + waitMs
                        + "; elapsedMs=" + (System.currentTimeMillis() - startedAt)
                        + "; activeAtExit=" + activeAtTimeout + "; activePolls=" + activePolls
                        + "; inactivePolls=" + inactivePolls + "; retries=" + restarts
                        + "; completeFile=false");
        return null;
    }

    /**
     * Telegram's send-media request, built by reflection on tgnet's classes, which keep their names
     * in every build. It points at the photo or document the server already holds by its id, access
     * hash and file reference, as SendMessagesHelper does when it sends a copy to a secret chat, and
     * goes out on the account's own connection, through every gate the patches put there.
     */
    static final class Reference {
        private Reference() {}

        private static final String TLRPC = "org.telegram.tgnet.TLRPC$";

        /** The entities flag of messages.sendMedia, and of an album's inputSingleMedia. */
        static final int SEND_ENTITIES = 8;
        static final int ALBUM_ENTITIES = 1;

        static Random random = new SecureRandom();

        /** How long a send waits for the server's answer. Telegram keeps it queued while offline. Tests shorten it. */
        static long answerMs = 2L * 60 * 60 * 1000;

        /** Hands the server's answer to Telegram, so the new message shows in the chat. Tests swap it. */
        static ObjIntConsumer<Object> shown = (updates, account) -> processUpdates(account, updates);

        /** The TLRPC.Message's album, 0 when it isn't in one or can't be read. */
        static long album(Object owner) {
            if (owner == null) return 0;
            try {
                return owner.getClass().getField("grouped_id").getLong(owner);
            } catch (ReflectiveOperationException | RuntimeException unreadable) {
                return 0;
            }
        }

        /** The TLRPC.Message's chat as Telegram's dialog id (a channel or group below zero), 0 when unreadable. */
        static long source(Object owner) {
            if (owner == null) return 0;
            try {
                Object peer = get(owner, "peer_id");
                if (peer == null) return 0;
                long channel = peer.getClass().getField("channel_id").getLong(peer);
                if (channel != 0) return -channel;
                long chat = peer.getClass().getField("chat_id").getLong(peer);
                if (chat != 0) return -chat;
                return peer.getClass().getField("user_id").getLong(peer);
            } catch (ReflectiveOperationException | RuntimeException unreadable) {
                return 0;
            }
        }

        /** {@link Telegram#refresh} with Telegram's classes, the way Telegram's own FileRefController asks. */
        static boolean refresh(int account, List<Object> messages) throws InterruptedException {
            List<Object> owners = new ArrayList<>(messages.size());
            Object request;
            try {
                for (Object message : messages) {
                    Object owner = owner(message);
                    if (owner == null) return false;
                    owners.add(owner);
                }
                long channel = channel(owners.get(0));
                for (Object owner : owners) {
                    if (channel(owner) != channel) return false;
                }
                Object peer = null;
                if (channel != 0) {
                    peer = inputPeer(account, -channel);
                    if (peer == null) return false;
                }
                request = refreshRequest(peer, owners);
            } catch (ReflectiveOperationException | RuntimeException unfit) {
                HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media refresh request", unfit);
                return false;
            }
            Answer answer = post(account, request);
            if (answer == null || !"".equals(answer.await())) return false;
            try {
                return applyFresh(owners, answer.response);
            } catch (ReflectiveOperationException | RuntimeException unfit) {
                HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media refresh", unfit);
                return false;
            }
        }

        /** The channel the TLRPC.Message was posted in, 0 when it wasn't a channel or supergroup. */
        private static long channel(Object owner) throws ReflectiveOperationException {
            Object peer = get(owner, "peer_id");
            return peer == null ? 0 : peer.getClass().getField("channel_id").getLong(peer);
        }

        /**
         * The request for the owners (TLRPC.Messages) again: channels.getMessages when [channel] is
         * their channel's InputPeer, messages.getMessages when it's null.
         */
        static Object refreshRequest(Object channel, List<?> owners) throws ReflectiveOperationException {
            ClassLoader loader = owners.get(0).getClass().getClassLoader();
            Object request;
            if (channel != null) {
                request = make(loader, "TL_channels_getMessages");
                Object input = make(loader, "TL_inputChannel");
                input.getClass().getField("channel_id").setLong(input, channel.getClass().getField("channel_id").getLong(channel));
                input.getClass().getField("access_hash").setLong(input, hash(channel));
                set(request, "channel", input);
            } else {
                request = make(loader, "TL_messages_getMessages");
            }
            @SuppressWarnings("unchecked")
            List<Object> ids = (List<Object>) get(request, "id");
            if (ids == null) {
                ids = new ArrayList<>();
                set(request, "id", ids);
            }
            for (Object owner : owners) ids.add(owner.getClass().getField("id").getInt(owner));
            return request;
        }

        /**
         * Puts the file references of the server's fresh copies (a messages.Messages) on the owners'
         * photos and documents, as Telegram's FileRefController does. False when one of them didn't
         * come back with the same file.
         */
        static boolean applyFresh(List<?> owners, Object response) throws ReflectiveOperationException {
            if (response == null) return false;
            List<?> fresh = (List<?>) get(response, "messages");
            if (fresh == null) return false;
            for (Object owner : owners) {
                int id = owner.getClass().getField("id").getInt(owner);
                Object match = null;
                for (Object message : fresh) {
                    if (message != null && message.getClass().getField("id").getInt(message) == id) {
                        match = message;
                        break;
                    }
                }
                if (match == null || !freshReference(owner, match)) return false;
            }
            return true;
        }

        /** Copies the fresh message's file reference onto the owner's photo or document when it's the same file. */
        private static boolean freshReference(Object owner, Object fresh) throws ReflectiveOperationException {
            Object media = get(owner, "media");
            Object freshMedia = get(fresh, "media");
            if (media == null || freshMedia == null) return false;
            for (String field : new String[] {"photo", "document"}) {
                Object file = get(media, field);
                Object freshFile = get(freshMedia, field);
                if (file == null || freshFile == null) continue;
                if (file.getClass().getField("id").getLong(file) != freshFile.getClass().getField("id").getLong(freshFile)) return false;
                byte[] reference = (byte[]) get(freshFile, "file_reference");
                if (reference == null || reference.length == 0) return false;
                set(file, "file_reference", reference);
                return true;
            }
            return false;
        }
        /** {@link Telegram#sendByReference} with Telegram's classes. */
        static String send(int account, long dialog, List<Object> messages) throws InterruptedException {
            Object request;
            try {
                List<Object> owners = new ArrayList<>(messages.size());
                for (Object message : messages) {
                    Object owner = owner(message);
                    if (owner == null) return null;
                    owners.add(owner);
                }
                Object peer = inputPeer(account, dialog);
                if (peer == null) return null;
                request = request(peer, owners);
            } catch (ReflectiveOperationException | RuntimeException unfit) {
                HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media request", unfit);
                return null;
            }
            return request == null ? null : exchange(account, request);
        }

        /**
         * The request that sends the owners' (each a TLRPC.Message) photos and files to the peer:
         * messages.sendMedia for one, messages.sendMultiMedia for an album. Null when one of them has
         * no photo or document the server can find by reference.
         */
        static Object request(Object peer, List<?> owners) throws ReflectiveOperationException {
            ClassLoader loader = peer.getClass().getClassLoader();
            if (owners.size() == 1) {
                Object owner = owners.get(0);
                Object media = media(loader, owner);
                if (media == null) return null;
                Object request = make(loader, "TL_messages_sendMedia");
                set(request, "peer", peer);
                set(request, "media", media);
                caption(request, owner, SEND_ENTITIES);
                request.getClass().getField("random_id").setLong(request, randomId());
                return request;
            }
            Object request = make(loader, "TL_messages_sendMultiMedia");
            set(request, "peer", peer);
            @SuppressWarnings("unchecked")
            List<Object> items = (List<Object>) get(request, "multi_media");
            if (items == null) {
                items = new ArrayList<>();
                set(request, "multi_media", items);
            }
            for (Object owner : owners) {
                Object media = media(loader, owner);
                if (media == null) return null;
                Object item = make(loader, "TL_inputSingleMedia");
                set(item, "media", media);
                item.getClass().getField("random_id").setLong(item, randomId());
                caption(item, owner, ALBUM_ENTITIES);
                items.add(item);
            }
            return request;
        }

        /** The owner's photo or document as an InputMedia that names it, or null when it has neither with an access hash. */
        private static Object media(ClassLoader loader, Object owner) throws ReflectiveOperationException {
            Object media = get(owner, "media");
            if (media == null) return null;
            Object photo = get(media, "photo");
            Object document = get(media, "document");
            Object input;
            if (type(loader, "TL_photo").isInstance(photo) && hash(photo) != 0) {
                input = make(loader, "TL_inputMediaPhoto");
                set(input, "id", named(make(loader, "TL_inputPhoto"), photo));
            } else if (type(loader, "TL_document").isInstance(document) && hash(document) != 0) {
                input = make(loader, "TL_inputMediaDocument");
                set(input, "id", named(make(loader, "TL_inputDocument"), document));
            } else {
                return null;
            }
            input.getClass().getField("spoiler").setBoolean(input, media.getClass().getField("spoiler").getBoolean(media));
            return input;
        }

        /** Fills an InputPhoto or InputDocument with the file's id, access hash and file reference. */
        private static Object named(Object input, Object file) throws ReflectiveOperationException {
            input.getClass().getField("id").setLong(input, file.getClass().getField("id").getLong(file));
            input.getClass().getField("access_hash").setLong(input, hash(file));
            byte[] reference = (byte[]) get(file, "file_reference");
            // Telegram writes an empty reference rather than none.
            set(input, "file_reference", reference != null ? reference : new byte[0]);
            return input;
        }

        /** The owner's caption and its formatting, flagged the way the request writes them. */
        private static void caption(Object request, Object owner, int entitiesFlag) throws ReflectiveOperationException {
            String text = (String) get(owner, "message");
            set(request, "message", text != null ? text : "");
            List<?> entities = (List<?>) get(owner, "entities");
            if (entities == null || entities.isEmpty()) return;
            set(request, "entities", new ArrayList<Object>(entities));
            java.lang.reflect.Field flags = request.getClass().getField("flags");
            flags.setInt(request, flags.getInt(request) | entitiesFlag);
        }

        private static long hash(Object file) throws ReflectiveOperationException {
            return file.getClass().getField("access_hash").getLong(file);
        }

        private static long randomId() {
            long id;
            do id = random.nextLong(); while (id == 0);
            return id;
        }

        private static Class<?> type(ClassLoader loader, String name) throws ClassNotFoundException {
            return Class.forName(TLRPC + name, true, loader);
        }

        private static Object make(ClassLoader loader, String name) throws ReflectiveOperationException {
            return type(loader, name).getConstructor().newInstance();
        }

        private static Object get(Object owner, String field) throws ReflectiveOperationException {
            return owner.getClass().getField(field).get(owner);
        }

        private static void set(Object owner, String field, Object value) throws ReflectiveOperationException {
            owner.getClass().getField(field).set(owner, value);
        }

        /**
         * Sends the request on the account's connection and waits for the server's answer. Null when
         * the connection can't be reached, so nothing went out.
         */
        static String exchange(int account, Object request) throws InterruptedException {
            Answer answer = post(account, request);
            return answer == null ? null : answer.await();
        }

        /** Sends the request on the account's connection. Null when the connection can't be reached, so nothing went out. */
        static Answer post(int account, Object request) {
            Answer answer = new Answer(account);
            try {
                ClassLoader loader = request.getClass().getClassLoader();
                Class<?> connections = Class.forName("org.telegram.tgnet.ConnectionsManager", true, loader);
                Class<?> object = Class.forName("org.telegram.tgnet.TLObject", true, loader);
                Class<?> delegate = Class.forName("org.telegram.tgnet.RequestDelegate", true, loader);
                Object manager = connections.getMethod("getInstance", int.class).invoke(null, account);
                connections.getMethod("sendRequest", object, delegate).invoke(manager, request, answer.delegate(delegate));
                return answer;
            } catch (ReflectiveOperationException | RuntimeException unfit) {
                HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media send", unfit);
                return null;
            }
        }

        /** One request's RequestDelegate: the server's answer, its updates handed to Telegram first. */
        static final class Answer {
            private final int account;
            private final CountDownLatch done = new CountDownLatch(1);
            private volatile String result;
            /** What the server sent back when it took the request. */
            volatile Object response;

            Answer(int account) {
                this.account = account;
            }

            /** A RequestDelegate of {@code type} that Telegram calls from its network thread. */
            Object delegate(Class<?> type) {
                return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        switch (method.getName()) {
                            case "equals": return proxy == args[0];
                            case "hashCode": return System.identityHashCode(proxy);
                            default: return "HushTelegram protected media send";
                        }
                    }
                    answered(args != null && args.length > 0 ? args[0] : null, args != null && args.length > 1 ? args[1] : null);
                    return null;
                });
            }

            void answered(Object response, Object error) {
                try {
                    if (error != null) {
                        Object text = error.getClass().getField("text").get(error);
                        result = text instanceof String && !((String) text).isEmpty() ? (String) text : "UNKNOWN";
                        return;
                    }
                    this.response = response;
                    // Telegram's own send hands its answer to processUpdates the same way.
                    if (response != null && Class.forName(TLRPC + "Updates", true, response.getClass().getClassLoader()).isInstance(response)) {
                        shown.accept(response, account);
                    }
                    result = "";
                } catch (Throwable failure) {
                    HookStatus.threw(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS, "protected media answer", failure);
                    // The server answered without an error, so it took the send.
                    if (result == null && error == null) result = "";
                    if (result == null) result = "UNKNOWN";
                } finally {
                    done.countDown();
                }
            }

            /** The answer, or {@link #UNANSWERED} when none came in time. */
            String await() throws InterruptedException {
                return done.await(answerMs, TimeUnit.MILLISECONDS) ? result : UNANSWERED;
            }
        }
    }

    /** Whether the chat is a secret chat. True until patched, which leaves every forward to Telegram. */

    private static final ThreadLocal<Boolean> STOCK_ANSWERS = new ThreadLocal<>();
    public static void stockAnswers(boolean enabled) {
        if (enabled) STOCK_ANSWERS.set(Boolean.TRUE);
        else STOCK_ANSWERS.remove();
    }
    public static boolean isStockQuery() { return STOCK_ANSWERS.get() != null; }

    private static volatile Context applicationContext;
    private static volatile boolean androidVariant;
    private static final ThreadLocal<Object> CURRENT_HELPER = new ThreadLocal<>();

    public static void install(Object application) {
        if (application instanceof Context) {
            applicationContext = ((Context) application).getApplicationContext();
            MorpheDiagnostics.install(applicationContext, "protected-forward");
            MorpheDiagnostics.record("protected-forward", "runtime-install", "OK", "Protected-forward runtime installed");
        } else {
            Log.w(TAG, "Protected-forward install received no Android Context");
            MorpheDiagnostics.warning("protected-forward", "runtime-install", "Application hook supplied no Android Context");
        }
    }

    /**
     * Application.onCreate is the normal install point. Resolve Telegram's own static application
     * context as a fallback as well, so a startup-hook ordering change cannot silently disable the
     * entire protected-forward interception.
     */
    private static Context context() {
        Context current = applicationContext;
        if (current != null) return current;
        try {
            Class<?> applicationLoader = Class.forName("org.telegram.messenger.a");
            Field contextField = findField(applicationLoader, "b");
            Object value = contextField == null ? null : contextField.get(null);
            if (value instanceof Context) {
                current = ((Context) value).getApplicationContext();
                applicationContext = current;
            }
        } catch (Throwable failure) {
            Log.w(TAG, "Could not resolve Telegram application context", failure);
        }
        return current;
    }

    public static boolean secret(long dialog) { return dialog != 0 && (int) dialog == 0; }

    public static boolean restricted(Object message) {
        try {
            Object messageOwner = owner(message);
            if (messageOwner == null) return false;
            boolean messageRestricted = Boolean.TRUE.equals(field(messageOwner, "noforwards"));
            if (messageRestricted) {
                Log.d(TAG, "Protected restriction check: message noforwards=true");
                return true;
            }

            long source = sourceDialog(messageOwner);
            if (source == 0L) {
                Object peer = field(messageOwner, "peer_id");
                Log.w(TAG, "Protected restriction check: could not resolve source peer; peerClass=" +
                        (peer == null ? "null" : peer.getClass().getName()));
                return false;
            }

            Object controller = controller(account(message));
            if (source > 0L) {
                // Private user chats carry noforwards in UserFull, not Chat.noforwards.
                // c2(long) is the 13.5.0 cached UserFull lookup in both supplied APKs.
                Object userFull = findMethod(controller.getClass(), "c2", 1, false)
                        .invoke(controller, source);
                boolean userRestricted = userFull != null &&
                        (Boolean.TRUE.equals(field(userFull, "noforwards_peer_enabled")) ||
                         Boolean.TRUE.equals(field(userFull, "noforwards_my_enabled")));
                Log.d(TAG, "Protected restriction check: private peer=" + source +
                        ", userFull=" + (userFull != null) + ", restricted=" + userRestricted);
                return userRestricted;
            }

            long chatId = -source;
            // O0(Long) returns the original source Chat. y1(long) may instead resolve
            // a linked monoforum Chat, so it must not be used as the primary source lookup.
            Object sourceChat = findMethod(controller.getClass(), "O0", 1, false)
                    .invoke(controller, Long.valueOf(chatId));

            // BypassContentRestrictions gates q2(Chat) behind isStockQuery(). The caller
            // enters through telegram.restricted(), which sets STOCK_ANSWERS for this check.
            Method noForwards = findMethod(controller.getClass(), "q2", 1, false);
            boolean sourceRestricted = sourceChat != null &&
                    Boolean.TRUE.equals(noForwards.invoke(controller, sourceChat));
            if (sourceRestricted) {
                Log.d(TAG, "Protected restriction check: source Chat is protected");
                return true;
            }

            // Preserve linked-monoforum behavior without substituting it for the source Chat.
            // Keep this fallback even when O0 has no direct cached Chat entry.
            Object linkedChat = findMethod(controller.getClass(), "y1", 1, false)
                    .invoke(controller, chatId);
            boolean linkedRestricted = linkedChat != null &&
                    Boolean.TRUE.equals(noForwards.invoke(controller, linkedChat));
            Log.d(TAG, "Protected restriction check: source=" + source +
                    ", sourceChat=" + (sourceChat != null) + ", sourceProtected=" + sourceRestricted +
                    ", linkedChat=" + (linkedChat != null) + ", linkedProtected=" + linkedRestricted);
            return linkedRestricted;
        } catch (Throwable failure) {
            Log.e(TAG, "Protected restriction check", failure);
            return false;
        }
    }

    public static int type(Object message) {
        Object messageOwner = owner(message);
        if (messageOwner == null || field(messageOwner, "action") != null) return -1;
        Object media = field(messageOwner, "media");
        if (media == null) {
            Object body = field(messageOwner, "message");
            return body == null || String.valueOf(body).isEmpty() ? -1 : 0;
        }
        String mediaName = media.getClass().getName();
        if (mediaName.endsWith("$TL_messageMediaPhoto")) return 1;
        if (mediaName.endsWith("$TL_messageMediaWebPage")) return 0;
        if (mediaName.endsWith("$TL_messageMediaEmpty")) {
            Object body = field(messageOwner, "message");
            return body == null || String.valueOf(body).isEmpty() ? -1 : 0;
        }
        if (!mediaName.endsWith("$TL_messageMediaDocument")) return -1;
        Object document = field(media, "document");
        Object attributes = field(document, "attributes");
        if (attributes instanceof List) {
            for (Object attribute : (List<?>) attributes) {
                String name = attribute.getClass().getName();
                if (name.endsWith("$TL_documentAttributeAnimated")) return 8;
                if (name.endsWith("$TL_documentAttributeVideo")) return 3;
                if (name.endsWith("$TL_documentAttributeSticker")) return 13;
                if (name.endsWith("$TL_documentAttributeAudio")) {
                    return Boolean.TRUE.equals(field(attribute, "voice")) ? 2 : 14;
                }
            }
        }
        return 9;
    }

    public static int account(Object message) {
        Object helper = CURRENT_HELPER.get();
        Object value = field(helper, "currentAccount");
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    public static String text(Object message) {
        Object value = field(owner(message), "message");
        return value == null ? "" : String.valueOf(value);
    }

    public static String documentName(Object message) {
        Object messageOwner = owner(message);
        Object media = field(messageOwner, "media");
        Object document = field(media, "document");
        if (document == null) return null;
        try {
            Method name = findExactMethod(Class.forName(fileLoaderClassName()), "u", true,
                    Class.forName("org.telegram.tgnet.TLObject"));
            Object value = name.invoke(null, document);
            if (value != null && !String.valueOf(value).isEmpty()) return String.valueOf(value);
        } catch (Throwable ignored) {}
        Object attributes = field(document, "attributes");
        if (attributes instanceof List) {
            for (Object attribute : (List<?>) attributes) {
                if (attribute.getClass().getName().endsWith("$TL_documentAttributeFilename")) {
                    Object value = field(attribute, "file_name");
                    if (value != null) return String.valueOf(value);
                }
            }
        }
        return null;
    }

    public static String attachPath(Object message) {
        Object value = field(owner(message), "attachPath");
        return value == null ? null : String.valueOf(value);
    }

    public static File messageFile(Object message) {
        Object messageOwner = owner(message);
        if (messageOwner == null) return null;
        try {
            Class<?> loader = Class.forName(fileLoaderClassName());
            Method path = findMethod(loader, "O", 1, true);
            Object value = path.invoke(null, messageOwner);
            if (value instanceof File && isCompleteMediaFile((File) value, message)) return (File) value;
            Object media = field(messageOwner, "media");
            Object attach = field(media, "document");
            if (attach == null) attach = field(media, "photo");
            Method attachPath = findMethod(loader, "N", 2, true);
            value = attachPath.invoke(null, attach == null ? messageOwner : attach, false);
            return value instanceof File && isCompleteMediaFile((File) value, message) ? (File) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean load(Object message) {
        String mediaKey = mediaDownloadKey(message);
        Object loader = null;
        String nativeFileName = null;
        try {
            if (telegram.file(message) != null) return true;
            loader = fileLoader(account(message));
            nativeFileName = loadingFileName(message);
            if (telegram.loading(message)) {
                if (NATIVE_DOWNLOADS.containsKey(mediaKey)) {
                    trackProtectedFile(loader, nativeFileName, mediaKey);
                }
                return true;
            }
            // startEarly() does not create a FutureTask, so it must share this native-start lease too.
            if (NATIVE_DOWNLOADS.putIfAbsent(mediaKey, Boolean.TRUE) != null) {
                trackProtectedFile(loader, nativeFileName, mediaKey);
                return true;
            }
            trackProtectedFile(loader, nativeFileName, mediaKey);
            Object messageOwner = owner(message);
            Object media = field(messageOwner, "media");
            Object document = field(media, "document");
            if (document != null) {
                // Match Telegram's message-owned FileLoader path. Passing the real MessageObject
                // lets FileLoadOperation notify FileRefController when its file reference expires.
                findExactMethod(loader.getClass(), "a0", false,
                        Class.forName("org.telegram.tgnet.TLRPC$Document"), Object.class,
                        int.class, int.class).invoke(loader, document, downloadParent(message), 0, 1);
                boolean active = loading(message);
                boolean complete = telegram.file(message) != null;
                MorpheDiagnostics.record("protected-forward", "download-request", active || complete ? "ACCEPTED" : "NOT-REGISTERED",
                        "media=document; nativeMode=0,1; parent=message-object; identity=" + mediaDownloadIdentitySource(message)
                                + "; active=" + active + "; complete=" + complete);
                if (!active && !complete) {
                    NATIVE_DOWNLOADS.remove(mediaKey);
                    releaseProtectedFile(loader, nativeFileName, mediaKey);
                    releaseDownloadParent(message);
                } else if (complete) {
                    NATIVE_DOWNLOADS.remove(mediaKey);
                    releaseProtectedFile(loader, nativeFileName, mediaKey);
                }
                return active || complete;
            }
            Object photo = field(media, "photo");
            Object size = selectedPhotoSize(photo);
            if (size == null) {
                NATIVE_DOWNLOADS.remove(mediaKey);
                releaseProtectedFile(loader, nativeFileName, mediaKey);
                releaseDownloadParent(message);
                return false;
            }
            Class<?> imageLocation = Class.forName(androidVariant ? "cm5" : "fm5");
            Object location = findImageLocation(imageLocation, size, photo).invoke(null, size, photo);
            // Match Telegram 13.5.0's message-cell photo download: Y(location, MessageObject, "jpg", 0, 1).
            findExactMethod(loader.getClass(), "Y", false, location.getClass(), Object.class,
                    String.class, int.class, int.class).invoke(loader, location, downloadParent(message), "jpg", 0, 1);
            // FileLoader.Y is void: reaching its return only proves reflection succeeded.
            // Confirm that Telegram registered the exact native cache key or already wrote
            // the complete message file before reporting a successful start.
            boolean active = loading(message);
            boolean complete = telegram.file(message) != null;
            Log.d(TAG, "Protected media download accepted: active=" + active + ", complete=" + complete);
            MorpheDiagnostics.record("protected-forward", "download-request", active || complete ? "ACCEPTED" : "NOT-REGISTERED",
                    "media=photo; nativeMode=0,1; parent=message-object; identity=" + mediaDownloadIdentitySource(message)
                            + "; active=" + active + "; complete=" + complete);
            if (!active && !complete) {
                NATIVE_DOWNLOADS.remove(mediaKey);
                releaseProtectedFile(loader, nativeFileName, mediaKey);
                releaseDownloadParent(message);
            } else if (complete) {
                NATIVE_DOWNLOADS.remove(mediaKey);
                releaseProtectedFile(loader, nativeFileName, mediaKey);
            }
            return active || complete;
        } catch (Throwable failure) {
            NATIVE_DOWNLOADS.remove(mediaKey);
            releaseProtectedFile(loader, nativeFileName, mediaKey);
            releaseDownloadParent(message);
            Log.e(TAG, "Protected media download", failure);
            MorpheDiagnostics.failure("protected-forward", "download-request", failure);
            return false;
        }
    }

    /**
     * FileLoader's photo loader must receive the same extension used by its cache-key builder.
     * Telegram's FileLoader.X(..., extension, ...) treats null as "jpg", but an empty string as
     * a real empty extension. Passing "" creates a trailing-dot download key, while N()/t() and
     * the normal message cache path look for the ".jpg" key. The request can therefore download
     * a file that this forwarding queue never recognizes as complete.
     */
    private static String loadingFileName(Object message) {
        Object messageOwner = owner(message);
        Object media = field(messageOwner, "media");
        Object target = field(media, "document");
        if (target == null) {
            // Match FileLoader.Z() exactly. For a legacy PhotoSize location,
            // ImageLocation.i() stores the TL_fileLocationToBeDeprecated in field "f";
            // FileLoader.Z() uses that field first when building the in-flight key.
            // Only newer location variants use field "v". Looking at "v" alone returns
            // null for the legacy path, making loading() report false while Y() is active.
            Object photo = field(media, "photo");
            Object size = selectedPhotoSizeQuietly(photo);
            if (size == null || photo == null) return null;
            try {
                Class<?> imageLocation = Class.forName(androidVariant ? "cm5" : "fm5");
                Object location = findImageLocation(imageLocation, size, photo)
                        .invoke(null, size, photo);
                target = field(location, "f");
                if (target == null) target = field(location, "v");
            } catch (Throwable failure) {
                Log.e(TAG, "Protected photo download key", failure);
                return null;
            }
        }
        if (target == null) return null;
        try {
            Method name = findExactMethod(Class.forName(fileLoaderClassName()), "u", true,
                    Class.forName("org.telegram.tgnet.TLObject"));
            Object value = name.invoke(null, target);
            return value == null ? null : String.valueOf(value);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean loading(Object message) {
        try {
            String name = loadingFileName(message);
            if (name == null || name.isEmpty()) return false;
            Object loader = fileLoader(account(message));
            return Boolean.TRUE.equals(findExactMethod(loader.getClass(), "V", false, String.class)
                    .invoke(loader, name));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean sendText(int account, long dialog, Object message) {
        try {
            Object helper = CURRENT_HELPER.get();
            if (helper == null || message == null) return false;
            Object messageOwner = owner(message);
            if (messageOwner == null) return false;
            String body = text(message);
            if (body == null || body.trim().isEmpty()) return false;

            Object media = field(messageOwner, "media");
            Object webpage = media != null ? field(media, "webpage") : null;
            Object rawEntities = field(messageOwner, "entities");
            ArrayList<?> entities = rawEntities instanceof ArrayList
                    ? (ArrayList<?>) rawEntities
                    : (rawEntities instanceof List
                        ? new ArrayList<>((List<?>) rawEntities) : new ArrayList<>());

            // Match Telegram 13.5.0's own SendMessageParams -> q0 path used by the
            // working Morphe COPY composer. The force-webpage flag is conditional:
            // true for an attached TL_webPage or URL-like entities, false otherwise.
            // The old implementation forced both composer booleans to true and injected
            // a default options object, which changed Telegram's normal send semantics.
            boolean forceWebPage = webpage != null;
            if (!forceWebPage) {
                for (Object entity : entities) {
                    if (entity == null) continue;
                    String entityName = entity.getClass().getName().toLowerCase(java.util.Locale.ROOT);
                    if (entityName.contains("messageentityurl")
                            || entityName.contains("messageentitytexturl")
                            || entityName.contains("messageentityemail")) {
                        forceWebPage = true;
                        break;
                    }
                }
            }

            // Mirror Morphe's working COPY composer. Messages carrying Telegram TL entities or a
            // stored WebPage go through SendMessageParams -> q0 so offsets/entities survive. Plain
            // messages use MessageObject.text (a CharSequence which may contain Telegram spans)
            // and Telegram's native Z composer instead of flattening it to owner.message (String).
            if (webpage != null || !entities.isEmpty()) {
                Method enqueue = findMethod(helper.getClass(), "q0", 1, false);
                Class<?> paramsClass = enqueue.getParameterTypes()[0];
                Method factory = findTextParamsFactory(paramsClass, message.getClass(), webpage);
                Object params = factory.invoke(null, body, dialog, null, null, webpage, forceWebPage,
                        entities, null, null, false, 0, 0, null, false);
                if (params == null || !paramsClass.isInstance(params)) {
                    throw new IllegalStateException("Telegram SendMessageParams factory returned null or an unexpected type");
                }
                invokeOnMainThread(() -> enqueue.invoke(helper, params));
            } else {
                Object richTextValue = field(message, "v");
                CharSequence richText = richTextValue instanceof CharSequence
                        ? (CharSequence) richTextValue : body;
                if (richText.length() == 0) return false;
                Object accountObject = accountInstance();
                Method composer = findNativeRichTextComposer(helper.getClass(), accountObject.getClass());
                // Telegram 13.5.0 Z(AccountInstance, CharSequence, topicId, dialogId, ...)
                // takes the topic id first and destination dialog id second. Passing dialog
                // in the first slot silently targets a topic lookup and leaves dialogId at 0.
                invokeOnMainThread(() -> composer.invoke(null, accountObject, richText, 0L, dialog, false, 0, 0));
            }
            HookStatus.counted(FamilyNames.BYPASS_CHANNEL_RESTRICTIONS,
                    "protected text queued with native rich-text composer on main thread; webpage=" + (webpage != null)
                            + "; entities=" + entities.size());
            return true;
        } catch (Throwable failure) {
            Log.e(TAG, "Protected text send", failure);
            return false;
        }
    }

    public static boolean sendPhoto(int account, long dialog, String path, String caption, Object sourceMessage) {
        try {
            Object[] args = new Object[23];
            args[0] = accountInstance(); args[1] = path; args[2] = path; args[4] = dialog;

            // Zero-based Java argument indices for Telegram 13.5.0 Y(...):
            // 7 = caption source (fr1/gr1), 8 = caption entities, 9 = sticker data.
            // Keep MessageEntity objects out of the sticker-data slot.
            args[7] = captionSource(sourceMessage, caption);
            args[8] = captionEntities(sourceMessage);

            args[14] = true; args[17] = caption;
            args[19] = 0L; args[20] = 0L; args[21] = 0L;
            invokeNativeSend("Y", args);
            return true;
        } catch (Throwable failure) {
            Log.e(TAG, "Protected photo send", failure);
            return false;
        }
    }

    public static boolean sendVideo(int account, long dialog, String path, String caption, Object sourceMessage) {
        try {
            Object[] args = new Object[23];
            args[2] = dialog; args[6] = accountInstance();
            args[7] = captionSource(sourceMessage, caption);
            args[14] = caption; args[15] = path;
            args[17] = captionEntities(sourceMessage);
            args[20] = true;
            invokeNativeSend("a0", args);
            return true;
        } catch (Throwable failure) {
            Log.e(TAG, "Protected video send", failure);
            return false;
        }
    }

    public static boolean sendFile(int account, long dialog, String path, String mime, String caption, Object sourceMessage) {
        try {
            Object[] args = new Object[14];
            args[0] = accountInstance(); args[1] = path; args[2] = path; args[4] = mime;
            args[5] = caption; args[6] = dialog;
            args[10] = captionSource(sourceMessage, caption);
            args[11] = true;
            invokeNativeSend("S", args);
            return true;
        } catch (Throwable failure) {
            Log.e(TAG, "Protected file send", failure);
            return false;
        }
    }

    /** Telegram 13.5.0 caption source factory: fr1.b / gr1.b(start, end, MessageObject). */
    private static Object captionSource(Object sourceMessage, String caption) throws Exception {
        if (sourceMessage == null || caption == null || caption.isEmpty()) return null;
        ClassLoader loader = sourceMessage.getClass().getClassLoader();
        Class<?> sourceType = Class.forName(androidVariant ? "fr1" : "gr1", true, loader);
        Method factory = findMethod(sourceType, "b", 3, true);
        return factory.invoke(null, 0, caption.length(), sourceMessage);
    }

    /** The first ArrayList in SendMessagesHelper's photo/video composer is caption entities. */
    private static ArrayList<?> captionEntities(Object sourceMessage) {
        Object raw = field(owner(sourceMessage), "entities");
        if (raw instanceof List) return new ArrayList<>((List<?>) raw);
        return new ArrayList<>();
    }

    public static Object owner(Object message) { return field(message, "k"); }

    public static Object inputPeer(int account, long dialog) {
        try { return findMethod(controller(account).getClass(), "j1", 1, false).invoke(controller(account), dialog); }
        catch (Throwable failure) { Log.e(TAG, "Protected forward input peer", failure); return null; }
    }

    public static void processUpdates(int account, Object updates) {
        try { findMethod(controller(account).getClass(), "f4", 2, false).invoke(controller(account), updates, true); }
        catch (Throwable failure) { Log.e(TAG, "Protected forward updates", failure); }
    }

    public static boolean byReference() {
        try {
            Class.forName("org.telegram.tgnet.ConnectionsManager");
            Class.forName("org.telegram.tgnet.TLRPC$TL_messages_sendMedia");
            Class.forName("org.telegram.tgnet.TLRPC$TL_messages_sendMultiMedia");
            return true;
        } catch (Throwable ignored) { return false; }
    }

    private static Object field(Object object, String name) {
        if (object == null) return null;
        try {
            Field field = findField(object.getClass(), name);
            if (field == null) return null;
            field.setAccessible(true);
            return field.get(object);
        } catch (Throwable ignored) { return null; }
    }

    private static void setField(Object object, String name, Object value) throws Exception {
        Field field = findField(object.getClass(), name);
        if (field == null) throw new NoSuchFieldException(name);
        field.setAccessible(true);
        field.set(object, value);
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try { return current.getDeclaredField(name); } catch (NoSuchFieldException ignored) {}
        }
        return null;
    }

    /**
     * Resolve a Telegram runtime method by its complete JVM parameter signature.
     * Obfuscated Telegram builds can expose same-name/same-arity overloads; reflection
     * declaration order is not a stable API and must never choose a download method.
     */
    private static Method findExactMethod(Class<?> type, String name, boolean isStatic,
                                          Class<?>... parameterTypes) throws Exception {
        Method match = null;
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!method.getName().equals(name)
                        || Modifier.isStatic(method.getModifiers()) != isStatic
                        || !java.util.Arrays.equals(method.getParameterTypes(), parameterTypes)) continue;
                if (match != null) {
                    throw new NoSuchMethodException("Ambiguous Telegram method "
                            + type.getName() + "." + name + "/" + parameterTypes.length);
                }
                match = method;
            }
        }
        if (match == null) {
            throw new NoSuchMethodException(type.getName() + "." + name
                    + java.util.Arrays.toString(parameterTypes));
        }
        match.setAccessible(true);
        return match;
    }

    private static Method findMethod(Class<?> type, String name, int parameterCount, boolean isStatic) throws Exception {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterTypes().length == parameterCount &&
                        Modifier.isStatic(method.getModifiers()) == isStatic) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name + "/" + parameterCount);
    }

    private static Object controller(int account) throws Exception {
        Class<?> type = Class.forName("ra7");
        return findMethod(type, "w1", 1, true).invoke(null, account);
    }

    /** Telegram 13.5.0 keeps the obfuscated FileLoader owner different in Android and Web. */
    private static String fileLoaderClassName() {
        return androidVariant ? "p94" : "q94";
    }

    private static Object fileLoader(int account) throws Exception {
        return findMethod(Class.forName(fileLoaderClassName()), "I", 1, true).invoke(null, account);
    }

    /** Telegram's q0 composer updates chat UI; invoke it on the main thread, never on the worker. */
    private static void invokeOnMainThread(ThrowingRunnable action) throws Exception {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
            return;
        }
        CountDownLatch completed = new CountDownLatch(1);
        Throwable[] failure = new Throwable[1];
        boolean posted = new Handler(Looper.getMainLooper()).post(() -> {
            try {
                action.run();
            } catch (Throwable error) {
                failure[0] = error;
            } finally {
                completed.countDown();
            }
        });
        if (!posted) throw new IllegalStateException("Unable to post Telegram composer to main thread");
        if (!completed.await(15, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting for Telegram main-thread composer");
        }
        if (failure[0] != null) {
            Throwable error = failure[0];
            if (error instanceof java.lang.reflect.InvocationTargetException && error.getCause() != null) {
                error = error.getCause();
            }
            if (error instanceof Exception) throw (Exception) error;
            if (error instanceof Error) throw (Error) error;
            throw new RuntimeException(error);
        }
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static Object accountInstance() throws Exception {
        Object value = field(CURRENT_HELPER.get(), "parentAccountInstance");
        if (value == null) throw new IllegalStateException("Telegram AccountInstance unavailable");
        return value;
    }

    private static long sourceDialog(Object messageOwner) {
        Object peer = field(messageOwner, "peer_id");
        if (peer == null) return 0L;

        // Telegram 13.5.0 R8-renames the concrete TLRPC.Peer subclasses (for example
        // the channel peer no longer ends with "$TL_peerChannel"). The protocol fields
        // remain stable, so read channel_id/chat_id/user_id without class-name matching.
        long channelId = number(field(peer, "channel_id"));
        if (channelId != 0L) return -Math.abs(channelId);
        long chatId = number(field(peer, "chat_id"));
        if (chatId != 0L) return -Math.abs(chatId);
        long userId = number(field(peer, "user_id"));
        return userId > 0L ? userId : 0L;
    }

    private static long number(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    /**
     * Select the exact PhotoSize Telegram uses for MessageObject.getFile() / FileLoader.O().
     * Using the largest size is incorrect: N() chooses by Telegram's target-size policy, so the
     * download key and the cache path can otherwise refer to different PhotoSize objects.
     */
    private static Object selectedPhotoSize(Object photo) throws Exception {
        Object rawSizes = field(photo, "sizes");
        if (!(rawSizes instanceof ArrayList) || ((ArrayList<?>) rawSizes).isEmpty()) return null;
        Class<?> loaderClass = Class.forName(fileLoaderClassName());
        Class<?> sizeClass = Class.forName("org.telegram.tgnet.TLRPC$PhotoSize");
        Method selector = findExactMethod(loaderClass, "y", true, ArrayList.class, int.class,
                boolean.class, sizeClass, boolean.class);

        // Do not hard-code a 1280 px target here. FileLoader.O(message) uses the
        // current Telegram image-size policy from gm.b1(false), then passes that exact
        // target to y(sizes, target, false, null, false). If our target differs, the
        // ImageLocation used to start Y() and the PhotoSize/path later selected by
        // O(message) can refer to different variants of the same photo. That leaves
        // the protected-forward waiter looking for a file Telegram never writes.
        Class<?> preferences = Class.forName("gm");
        Object targetValue = findExactMethod(preferences, "b1", true, boolean.class).invoke(null, false);
        if (!(targetValue instanceof Number)) {
            throw new IllegalStateException("Telegram image-size policy returned a non-numeric target");
        }
        int target = ((Number) targetValue).intValue();
        Object selected = selector.invoke(null, rawSizes, target, false, null, false);
        if (selected != null && !sizeClass.isInstance(selected)) {
            throw new IllegalStateException("Telegram selected an unexpected photo-size type");
        }
        return selected;
    }

    /**
     * A FileLoader path can exist as a zero-length/partial placeholder while its download is
     * pending. PhotoSize.size is not populated consistently for every server-side photo, so a
     * positive cached thumbnail can otherwise be mistaken for the full-resolution download.
     * Validate both the advertised byte size (when available) and the selected PhotoSize geometry.
     */
    private static boolean isCompleteMediaFile(File file, Object message) {
        if (file == null || !file.isFile() || file.length() <= 0) return false;
        Object media = field(owner(message), "media");
        Object document = field(media, "document");
        Object expectedValue;
        if (document != null) {
            expectedValue = field(document, "size");
        } else {
            Object photo = field(media, "photo");
            Object size = selectedPhotoSizeQuietly(photo);
            if (size == null) return false;
            expectedValue = field(size, "size");

            Object expectedWidthValue = field(size, "w");
            Object expectedHeightValue = field(size, "h");
            int expectedWidth = expectedWidthValue instanceof Number
                    ? ((Number) expectedWidthValue).intValue() : 0;
            int expectedHeight = expectedHeightValue instanceof Number
                    ? ((Number) expectedHeightValue).intValue() : 0;
            if (expectedWidth > 0 && expectedHeight > 0) {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0
                        || bounds.outWidth < expectedWidth || bounds.outHeight < expectedHeight) {
                    return false;
                }
            }
        }
        if (expectedValue instanceof Number) {
            long expected = ((Number) expectedValue).longValue();
            if (expected > 0 && file.length() < expected) return false;
        }
        return true;
    }

    private static Object selectedPhotoSizeQuietly(Object photo) {
        try { return selectedPhotoSize(photo); }
        catch (Throwable ignored) { return null; }
    }

    private static Method findImageLocation(Class<?> type, Object size, Object photo) throws Exception {
        // The selected TLRPC objects are generated subclasses (for example TL_photoSize
        // and TL_photo), but ImageLocation.i() is declared against their TLRPC base types.
        // Resolving with size.getClass()/photo.getClass() therefore cannot find the native
        // method even though both objects are valid instances of its declared parameters.
        ClassLoader loader = photo.getClass().getClassLoader();
        Class<?> photoSizeType = Class.forName("org.telegram.tgnet.TLRPC$PhotoSize", true, loader);
        Class<?> photoType = Class.forName("org.telegram.tgnet.TLRPC$Photo", true, loader);
        if (!photoSizeType.isInstance(size) || !photoType.isInstance(photo)) {
            throw new IllegalStateException("Telegram photo objects do not match ImageLocation.i(PhotoSize, Photo)");
        }
        return findExactMethod(type, "i", true, photoSizeType, photoType);
    }

    private static boolean invokeBoolean(Object receiver, String name, String value) throws Exception {
        return Boolean.TRUE.equals(findMethod(receiver.getClass(), name, 1, false).invoke(receiver, value));
    }

    /** Resolve Telegram's verified Z(AccountInstance, CharSequence, long, long, boolean, int, int) composer. */
    private static Method findNativeRichTextComposer(Class<?> helperClass, Class<?> accountClass) throws Exception {
        for (Class<?> current = helperClass; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                Class<?>[] p = method.getParameterTypes();
                if (method.getName().equals("Z") && Modifier.isStatic(method.getModifiers())
                        && method.getReturnType() == void.class && p.length == 7
                        && p[0] == accountClass && p[1] == CharSequence.class
                        && p[2] == long.class && p[3] == long.class
                        && p[4] == boolean.class && p[5] == int.class && p[6] == int.class) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException("Telegram native rich-text composer Z(AccountInstance, CharSequence, long, long, boolean, int, int)");
    }

    private static Method findTextParamsFactory(Class<?> paramsClass, Class<?> messageClass, Object webpage) throws Exception {
        for (Method method : paramsClass.getDeclaredMethods()) {
            Class<?>[] p = method.getParameterTypes();
            if (method.getName().equals("c") && Modifier.isStatic(method.getModifiers()) &&
                    method.getReturnType() == paramsClass && p.length == 14 &&
                    p[0] == String.class && p[1] == long.class && p[2] == messageClass && p[3] == messageClass &&
                    !p[4].isPrimitive() && (webpage == null || p[4].isInstance(webpage)) && p[5] == boolean.class && p[6] == ArrayList.class &&
                    p[7].getName().endsWith("$ReplyMarkup") && p[8] == HashMap.class &&
                    p[9] == boolean.class && p[10] == int.class && p[11] == int.class && p[13] == boolean.class) {
                method.setAccessible(true);
                return method;
            }
        }
        throw new NoSuchMethodException("SendMessageParams text factory");
    }

    private static void invokeNativeSend(String name, Object[] args) throws Exception {
        Object helper = CURRENT_HELPER.get();
        if (helper == null) throw new IllegalStateException("Telegram SendMessagesHelper unavailable");
        List<Method> candidates = new ArrayList<>();
        for (Class<?> current = helper.getClass(); current != null; current = current.getSuperclass()) {
            for (Method candidate : current.getDeclaredMethods()) {
                if (!candidate.getName().equals(name) || candidate.getParameterTypes().length != args.length
                        || !Modifier.isStatic(candidate.getModifiers())) continue;
                Class<?>[] parameterTypes = candidate.getParameterTypes();
                boolean compatible = true;
                for (int i = 0; i < parameterTypes.length; i++) {
                    if (args[i] != null && !accepts(parameterTypes[i], args[i])) {
                        compatible = false;
                        break;
                    }
                }
                if (compatible) candidates.add(candidate);
            }
        }
        if (candidates.size() != 1) {
            throw new NoSuchMethodException("Telegram native " + name + "/" + args.length
                    + " compatible overloads=" + candidates.size());
        }
        Method method = candidates.get(0);
        method.setAccessible(true);
        Class<?>[] types = method.getParameterTypes();
        for (int i = 0; i < types.length; i++) {
            if (args[i] != null || !types[i].isPrimitive()) continue;
            if (types[i] == boolean.class) args[i] = Boolean.FALSE;
            else if (types[i] == long.class) args[i] = 0L;
            else if (types[i] == int.class) args[i] = 0;
            else if (types[i] == float.class) args[i] = 0f;
            else if (types[i] == double.class) args[i] = 0d;
            else if (types[i] == short.class) args[i] = (short) 0;
            else if (types[i] == byte.class) args[i] = (byte) 0;
            else if (types[i] == char.class) args[i] = (char) 0;
        }
        method.invoke(null, args);
    }

    private static boolean accepts(Class<?> parameter, Object value) {
        if (!parameter.isPrimitive()) return parameter.isInstance(value);
        return parameter == boolean.class ? value instanceof Boolean
                : parameter == byte.class ? value instanceof Byte
                : parameter == short.class ? value instanceof Short
                : parameter == int.class ? value instanceof Integer
                : parameter == long.class ? value instanceof Long
                : parameter == float.class ? value instanceof Float
                : parameter == double.class ? value instanceof Double
                : parameter == char.class && value instanceof Character;
    }

    private static final String TAG = "MorpheProtectedForward";
    private static void feedback(Context c, String message) { if (c != null) new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(c, message, Toast.LENGTH_SHORT).show()); }
    private static String displayName(String preferred, String fallback) { return preferred == null || preferred.trim().isEmpty() ? fallback : preferred; }
    private static File renamed(Context c, File source, String name) throws Exception {
        if (source == null || !source.isFile() || name == null || name.isEmpty() || name.equals(source.getName())) return source;
        File dir = new File(c.getCacheDir(), "morphe-protected-forward");
        if (!dir.exists() && !dir.mkdirs()) return source;
        File target = new File(dir, name);
        if (target.isFile() && target.length() == source.length()) return target;
        try (FileInputStream in = new FileInputStream(source); FileOutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[32768]; int n;
            while ((n = in.read(buffer)) >= 0) out.write(buffer, 0, n);
        }
        return target;
    }
    private static String mimeOf(String name) {
        String type = URLConnection.guessContentTypeFromName(name);
        return type == null ? "application/octet-stream" : type;
    }
    private static final class FamilyNames { static final String BYPASS_CHANNEL_RESTRICTIONS = "protected-forward"; }
    private static final class HookStatus {
        static void counted(String family, String detail) {
            Log.d(TAG, family + ": " + detail);
            MorpheDiagnostics.record(family, "hook-status", "OK", detail);
        }
        static void threw(String family, String detail, Throwable error) {
            Log.e(TAG, family + ": " + detail, error);
            MorpheDiagnostics.failure(family, detail, error);
        }
    }
    private interface StringSupplier { String get(); }
    private interface ObjIntConsumer<T> { void accept(T value, int account); }
    private static final class Logger { static void printInfo(StringSupplier message) { Log.i(TAG, message.get()); } }
}