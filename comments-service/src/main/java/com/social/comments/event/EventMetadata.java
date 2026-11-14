package com.social.comments.event;

import java.util.UUID;

/** Identificação de um evento recebido: vem dos headers que o Debezium EventRouter preenche. */
public record EventMetadata(UUID eventId, String eventType) {
}
