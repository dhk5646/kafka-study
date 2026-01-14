package com.example.member.infrastructure.kafka;

import com.example.member.domain.outbox.Outbox;
import com.example.member.domain.outbox.OutboxRepository;
import com.example.member.domain.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventPublisher {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    private static final String TOPIC = "member-events";

    /**
     * Outbox 패턴: 주기적으로 PENDING 상태의 이벤트를 Kafka로 발행
     */
    @Scheduled(fixedDelay = 5000) // 5초마다 실행
    @Transactional
    public void publishPendingEvents() {
        List<Outbox> pendingEvents = outboxRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);

        if (pendingEvents.isEmpty()) {
            return;
        }

        log.info("발행할 Outbox 이벤트 수: {}", pendingEvents.size());

        for (Outbox outbox : pendingEvents) {
            try {
                // Kafka로 이벤트 발행 (payload는 이미 JSON String)
                kafkaTemplate.send(TOPIC, outbox.getAggregateId(), outbox.getPayload())
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            outbox.markAsProcessed();
                            outboxRepository.save(outbox);
                            log.info("이벤트 발행 성공: id={}, aggregateId={}", outbox.getId(), outbox.getAggregateId());
                        } else {
                            outbox.markAsFailed(ex.getMessage());
                            outboxRepository.save(outbox);
                            log.error("이벤트 발행 실패: id={}, error={}", outbox.getId(), ex.getMessage());
                        }
                    });
            } catch (Exception e) {
                outbox.markAsFailed(e.getMessage());
                outboxRepository.save(outbox);
                log.error("이벤트 처리 중 예외 발생: id={}", outbox.getId(), e);
            }
        }
    }
}

    }
}

