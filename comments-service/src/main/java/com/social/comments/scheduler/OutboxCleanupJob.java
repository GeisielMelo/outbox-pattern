package com.social.comments.scheduler;

import com.social.comments.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * O Debezium captura o INSERT pelo WAL, então a linha da outbox pode ser apagada depois.
 * Mesmo com o conector parado, o replication slot retém o WAL com o INSERT,
 * e o DELETE é ignorado pelo EventRouter.
 */
@Component
public class OutboxCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxCleanupJob.class);

    private final OutboxEventRepository repository;
    private final Duration retention;

    public OutboxCleanupJob(OutboxEventRepository repository,
                            @Value("${outbox.retention-minutes:10}") long retentionMinutes) {
        this.repository = repository;
        this.retention = Duration.ofMinutes(retentionMinutes);
    }

    @Scheduled(fixedDelayString = "${outbox.cleanup-interval-ms:60000}")
    @Transactional
    public void purgeOldEvents() {
        int deleted = repository.deleteOlderThan(Instant.now().minus(retention));
        if (deleted > 0) {
            log.info("Outbox: {} eventos antigos removidos", deleted);
        }
    }
}
