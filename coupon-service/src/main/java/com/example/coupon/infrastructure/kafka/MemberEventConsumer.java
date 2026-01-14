package com.example.coupon.infrastructure.kafka;

import com.example.coupon.application.dto.MemberCreatedEvent;
import com.example.coupon.application.service.CouponService;
import com.example.coupon.domain.inbox.Inbox;
import com.example.coupon.domain.inbox.InboxRepository;
import com.example.coupon.domain.inbox.InboxStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class MemberEventConsumer {

    private final InboxRepository inboxRepository;
    private final CouponService couponService;
    private final ObjectMapper objectMapper;

    /**
     * Inbox 패턴: Kafka 이벤트를 받아서 Inbox 테이블에 저장 후 즉시 처리
     * 멱등성 보장을 위해 eventId 체크
     */
    @KafkaListener(topics = "member-events", groupId = "coupon-service-group")
    @Transactional
    public void consumeMemberEvent(String message) {
        try {
            log.info("회원 이벤트 수신: {}", message);

            MemberCreatedEvent event = objectMapper.readValue(message, MemberCreatedEvent.class);

            // 이벤트 ID 생성 (실제로는 이벤트에 포함되어야 함)
            String eventId = "member-created-" + event.getMemberId();

            // 멱등성 체크: 이미 처리된 이벤트인지 확인
            if (inboxRepository.existsByEventId(eventId)) {
                log.warn("이미 처리된 이벤트입니다: eventId={}", eventId);
                return;
            }

            // Inbox에 저장
            Inbox inbox = Inbox.builder()
                .eventId(eventId)
                .eventType("MemberCreated")
                .payload(message)
                .status(InboxStatus.PENDING)
                .retryCount(0)
                .build();

            inbox = inboxRepository.save(inbox);
            log.info("Inbox에 이벤트 저장 완료: eventId={}", eventId);

            // 즉시 비즈니스 로직 처리
            try {
                log.info("회원 생성 이벤트 처리 시작: memberId={}", event.getMemberId());

                // 웰컴 쿠폰 발급
                couponService.createWelcomeCoupon(event.getMemberId(), event.getName());

                // 처리 완료 상태로 변경
                inbox.markAsProcessed();
                inboxRepository.save(inbox);

                log.info("회원 생성 이벤트 처리 완료: memberId={}", event.getMemberId());

            } catch (Exception e) {
                log.error("비즈니스 로직 처리 중 오류 발생: memberId={}", event.getMemberId(), e);
                inbox.markAsFailed(e.getMessage());
                inboxRepository.save(inbox);
                throw new RuntimeException("쿠폰 발급 실패", e);
            }

        } catch (Exception e) {
            log.error("회원 이벤트 처리 중 오류 발생", e);
            throw new RuntimeException("이벤트 처리 실패", e);
        }
    }
}

