package com.social.comments.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.comments.event.EventMetadata;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Converte uma mensagem Kafka publicada pelo Debezium em metadados + payload tipado.
 * Erros de formato viram IllegalArgumentException, que o KafkaConfig trata como não retentável.
 */
@Component
public class EventMessageReader {

    private static final String EVENT_ID_HEADER = "eventId";
    private static final String EVENT_TYPE_HEADER = "eventType";

    private final ObjectMapper objectMapper;

    public EventMessageReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public EventMetadata metadata(ConsumerRecord<String, String> record) {
        return new EventMetadata(
                UUID.fromString(header(record, EVENT_ID_HEADER)),
                header(record, EVENT_TYPE_HEADER));
    }

    public <T> T payload(ConsumerRecord<String, String> record, Class<T> type) {
        try {
            return objectMapper.readValue(record.value(), type);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Payload inválido para " + type.getSimpleName(), e);
        }
    }

    private static String header(ConsumerRecord<String, String> record, String name) {
        Header header = record.headers().lastHeader(name);
        if (header == null) {
            throw new IllegalArgumentException("Header ausente na mensagem: " + name);
        }
        return new String(header.value(), StandardCharsets.UTF_8).replace("\"", "");
    }
}
