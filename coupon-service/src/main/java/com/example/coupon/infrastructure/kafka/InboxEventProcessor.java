package com.example.coupon.infrastructure.kafka;

import com.example.coupon.application.dto.MemberCreatedEvent;
import com.example.coupon.application.service.CouponService;
import com.example.coupon.domain.inbox.Inbox;
import com.example.coupon.domain.inbox.InboxRepository;
import com.example.coupon.domain.inbox.InboxStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InboxEventProcessor {

    private final InboxRepository inboxRepository;
    private final CouponService couponService;
    private final ObjectMapper objectMapper;

    /**
     * Inbox 패턴: 주기적으로 PENDING 상태의 이벤트를 처리
     */
    @Scheduled(fixedDelay = 5000) // 5초마다 실행
    @Transactional
    public void processPendingEvents() {
        List<Inbox> pendingEvents = inboxRepository.findByStatusOrderByCreatedAtAsc(InboxStatus.PENDING);

        if (pendingEvents.isEmpty()) {
            return;
        }

        log.info("처리할 Inbox 이벤트 수: {}", pendingEvents.size());

        for (Inbox inbox : pendingEvents) {
            try {
                if ("MemberCreated".equals(inbox.getEventType())) {
                    processMemberCreatedEvent(inbox);
                } else {
                    log.warn("알 수 없는 이벤트 타입: {}", inbox.getEventType());
                    inbox.markAsFailed("Unknown event type");
                }

                inboxRepository.save(inbox);

            } catch (Exception e) {
                log.error("이벤트 처리 중 예외 발생: id={}", inbox.getId(), e);
                inbox.markAsFailed(e.getMessage());
                inboxRepository.save(inbox);
            }
        }
    }

    private void processMemberCreatedEvent(Inbox inbox) throws Exception {
        MemberCreatedEvent event = objectMapper.readValue(inbox.getPayload(), MemberCreatedEvent.class);

        log.info("회원 생성 이벤트 처리 시작: memberId={}", event.getMemberId());

        // 웰컴 쿠폰 발급
        couponService.createWelcomeCoupon(event.getMemberId(), event.getName());

        inbox.markAsProcessed();
        log.info("회원 생성 이벤트 처리 완료: memberId={}", event.getMemberId());
    }
}

