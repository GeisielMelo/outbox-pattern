package com.social.comments.service;

import com.social.comments.event.EventMetadata;
import com.social.comments.model.ProcessedEvent;
import com.social.comments.repository.ProcessedEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InboxService {

    private final ProcessedEventRepository repository;

    public InboxService(ProcessedEventRepository repository) {
        this.repository = repository;
    }

    /**
     * Registra o evento como processado. Retorna false se ele já tinha sido processado.
     * Roda na mesma transação do efeito de negócio: se o efeito falhar, o registro
     * também sofre rollback e o evento pode ser reprocessado.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean registerIfNew(EventMetadata metadata) {
        if (repository.existsById(metadata.eventId())) {
            return false;
        }
        repository.save(new ProcessedEvent(metadata.eventId(), metadata.eventType()));
        return true;
    }
}
