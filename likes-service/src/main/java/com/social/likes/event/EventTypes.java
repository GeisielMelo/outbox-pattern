package com.social.likes.event;

/** Catálogo de tópicos, aggregate types e tipos de evento usados por este serviço. */
public final class EventTypes {

    // Publicados (aggregatetype "like" -> tópico outbox.event.like)
    public static final String LIKE_AGGREGATE = "like";
    public static final String LIKE_ADDED = "LikeAdded";
    public static final String LIKE_REMOVED = "LikeRemoved";

    // Consumidos
    public static final String POST_TOPIC = "outbox.event.post";
    public static final String POST_CREATED = "PostCreated";

    private EventTypes() {
    }
}
