package com.social.comments.messaging.listener;

import com.social.comments.event.EventTypes;
import com.social.comments.event.PostCreatedEvent;
import com.social.comments.messaging.EventMessageReader;
import com.social.comments.service.KnownPostService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada do Kafka: converte a mensagem e delega para a camada de serviço. */
@Component
public class PostEventsListener {

    private final EventMessageReader reader;
    private final KnownPostService knownPostService;

    public PostEventsListener(EventMessageReader reader, KnownPostService knownPostService) {
        this.reader = reader;
        this.knownPostService = knownPostService;
    }

    @KafkaListener(topics = EventTypes.POST_TOPIC)
    public void onPostEvent(ConsumerRecord<String, String> record) {
        knownPostService.handlePostEvent(reader.metadata(record), reader.payload(record, PostCreatedEvent.class));
    }
}
