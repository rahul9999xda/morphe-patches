package app.template.extension.forwarding;

/** Account-scoped event created from Telegram's native message-update pipeline. */
public final class ForwardingMessage {
    private final int accountId;
    private final long sourceChatId;
    private final int messageId;
    private final String text;
    private final boolean outgoing;
    private final boolean secretChat;
    private final boolean serviceMessage;
    private final boolean protectedContent;
    private final boolean forwardable;
    private final Object nativeMessage;

    public ForwardingMessage(int accountId, long sourceChatId, int messageId, String text,
                             boolean outgoing, boolean secretChat, boolean serviceMessage) {
        this(accountId, sourceChatId, messageId, text, outgoing, secretChat,
                serviceMessage, false, true, null);
    }

    public ForwardingMessage(int accountId, long sourceChatId, int messageId, String text,
                             boolean outgoing, boolean secretChat, boolean serviceMessage,
                             boolean protectedContent, Object nativeMessage) {
        this(accountId, sourceChatId, messageId, text, outgoing, secretChat, serviceMessage,
                protectedContent, true, nativeMessage);
    }

    /** Full constructor used by the Telegram runtime adapter. */
    public ForwardingMessage(int accountId, long sourceChatId, int messageId, String text,
                             boolean outgoing, boolean secretChat, boolean serviceMessage,
                             boolean protectedContent, boolean forwardable, Object nativeMessage) {
        this.accountId = accountId;
        this.sourceChatId = sourceChatId;
        this.messageId = messageId;
        this.text = text == null ? "" : text;
        this.outgoing = outgoing;
        this.secretChat = secretChat;
        this.serviceMessage = serviceMessage;
        this.protectedContent = protectedContent;
        this.forwardable = forwardable;
        this.nativeMessage = nativeMessage;
    }

    public int getAccountId() { return accountId; }
    public long getSourceChatId() { return sourceChatId; }
    public int getMessageId() { return messageId; }
    public String getText() { return text; }
    public boolean isOutgoing() { return outgoing; }
    public boolean isSecretChat() { return secretChat; }
    public boolean isServiceMessage() { return serviceMessage; }
    public boolean isProtectedContent() { return protectedContent; }
    /**
     * Uses Telegram's native MessageObject eligibility result. Do not combine this
     * with the raw noforwards bit: the installed Bypass Content Restrictions patch
     * intentionally changes Telegram's native predicate while the raw field remains set.
     */
    public boolean canForward() { return forwardable; }
    /** Opaque original Telegram object; only a version adapter may interpret it. */
    public Object getNativeMessage() { return nativeMessage; }
}
