package dorm.model;

import java.time.LocalDateTime;

/**
 * Message
 *
 * Plain domain model (POJO) used by service/UI and stored in CSV via repositories.
 *
 * <p><b>Layer:</b> Domain model.
 */

public class Message {
    private final String id;
    private final String fromUser;
    private final String toUser;
    private final String content;
    private final LocalDateTime sentAt;
    private boolean read;

    public Message(String id, String fromUser, String toUser, String content, LocalDateTime sentAt) {
        this(id, fromUser, toUser, content, sentAt, false);
    }

    public Message(String id, String fromUser, String toUser, String content, LocalDateTime sentAt, boolean read) {
        this.id = id;
        this.fromUser = fromUser;
        this.toUser = toUser;
        this.content = content;
        this.sentAt = sentAt;
        this.read = read;
    }

    public String getId() {
        return id;
    }

    public String getFromUser() {
        return fromUser;
    }

    public String getToUser() {
        return toUser;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }
}
