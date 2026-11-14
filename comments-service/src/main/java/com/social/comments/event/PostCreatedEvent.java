package com.social.comments.event;

import java.time.Instant;
import java.util.UUID;

/** Consumido de outbox.event.post. Só os campos que este serviço usa. */
public record PostCreatedEvent(UUID postId, Instant createdAt) {
}
