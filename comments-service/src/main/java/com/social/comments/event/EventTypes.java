package com.social.comments.event;

/** Catálogo de tópicos, aggregate types e tipos de evento usados por este serviço. */
public final class EventTypes {

    // Publicados (aggregatetype "comment" -> tópico outbox.event.comment)
    public static final String COMMENT_AGGREGATE = "comment";
    public static final String COMMENT_CREATED = "CommentCreated";
    public static final String COMMENT_DELETED = "CommentDeleted";

    // Consumidos
    public static final String POST_TOPIC = "outbox.event.post";
    public static final String POST_CREATED = "PostCreated";

    private EventTypes() {
    }
}
