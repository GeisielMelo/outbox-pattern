package com.social.comments.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.comments.model.OutboxEvent;
import com.social.comments.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxService {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    /**
     * Grava o evento na outbox. MANDATORY: só pode rodar dentro da mesma transação
     * da mudança de negócio. É isso que elimina o dual-write.
     *
     * @param aggregateType define o tópico: outbox.event.{aggregateType}
     * @param aggregateId   vira a key da mensagem (define a partição e a ordem)
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveEvent(String aggregateType, String aggregateId, String eventType, Object payload) {
        repository.save(new OutboxEvent(aggregateType, aggregateId, eventType, toJson(eventType, payload)));
    }

    private String toJson(String eventType, Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar o evento " + eventType, e);
        }
    }
}
