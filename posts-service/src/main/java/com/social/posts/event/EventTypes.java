package com.social.posts.event;

/** Catálogo de tópicos, aggregate types e tipos de evento usados por este serviço. */
public final class EventTypes {

    // Publicados (aggregatetype "post" -> tópico outbox.event.post)
    public static final String POST_AGGREGATE = "post";
    public static final String POST_CREATED = "PostCreated";

    // Consumidos
    public static final String COMMENT_TOPIC = "outbox.event.comment";
    public static final String COMMENT_CREATED = "CommentCreated";
    public static final String COMMENT_DELETED = "CommentDeleted";

    public static final String LIKE_TOPIC = "outbox.event.like";
    public static final String LIKE_ADDED = "LikeAdded";
    public static final String LIKE_REMOVED = "LikeRemoved";

    private EventTypes() {
    }
}
