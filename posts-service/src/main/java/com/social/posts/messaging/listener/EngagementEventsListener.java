package com.social.posts.messaging.listener;

import com.social.posts.event.CommentEvent;
import com.social.posts.event.EventTypes;
import com.social.posts.event.LikeEvent;
import com.social.posts.messaging.EventMessageReader;
import com.social.posts.service.PostEngagementService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada do Kafka: converte a mensagem e delega para a camada de serviço. */
@Component
public class EngagementEventsListener {

    private final EventMessageReader reader;
    private final PostEngagementService engagementService;

    public EngagementEventsListener(EventMessageReader reader, PostEngagementService engagementService) {
        this.reader = reader;
        this.engagementService = engagementService;
    }

    @KafkaListener(topics = EventTypes.COMMENT_TOPIC)
    public void onCommentEvent(ConsumerRecord<String, String> record) {
        engagementService.handleCommentEvent(reader.metadata(record), reader.payload(record, CommentEvent.class));
    }

    @KafkaListener(topics = EventTypes.LIKE_TOPIC)
    public void onLikeEvent(ConsumerRecord<String, String> record) {
        engagementService.handleLikeEvent(reader.metadata(record), reader.payload(record, LikeEvent.class));
    }
}
