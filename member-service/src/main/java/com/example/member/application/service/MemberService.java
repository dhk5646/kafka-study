package com.example.member.application.service;

import com.example.member.application.dto.MemberCreateRequest;
import com.example.member.application.dto.MemberResponse;
import com.example.member.application.event.MemberCreatedEvent;
import com.example.member.domain.member.Member;
import com.example.member.domain.member.MemberRepository;
import com.example.member.domain.member.MemberStatus;
import com.example.member.domain.outbox.Outbox;
import com.example.member.domain.outbox.OutboxRepository;
import com.example.member.domain.outbox.OutboxStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public MemberResponse createMember(MemberCreateRequest request) {
        // 1. 이메일 중복 체크
        if (memberRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("이미 존재하는 이메일입니다: " + request.getEmail());
        }

        // 2. 회원 생성
        Member member = Member.builder()
            .email(request.getEmail())
            .name(request.getName())
            .status(MemberStatus.ACTIVE)
            .build();

        Member savedMember = memberRepository.save(member);
        log.info("회원 생성 완료: {}", savedMember.getId());

        // 3. Outbox에 이벤트 저장 (같은 트랜잭션)
        MemberCreatedEvent event = MemberCreatedEvent.builder()
            .memberId(savedMember.getId())
            .email(savedMember.getEmail())
            .name(savedMember.getName())
            .createdAt(savedMember.getCreatedAt())
            .build();

        saveToOutbox(savedMember.getId().toString(), event);

        return MemberResponse.from(savedMember);
    }

    @Transactional(readOnly = true)
    public MemberResponse getMember(Long id) {
        Member member = memberRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다: " + id));
        return MemberResponse.from(member);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> getAllMembers() {
        return memberRepository.findAll().stream()
            .map(MemberResponse::from)
            .toList();
    }

    private void saveToOutbox(String aggregateId, MemberCreatedEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);

            Outbox outbox = Outbox.builder()
                .aggregateType("Member")
                .aggregateId(aggregateId)
                .eventType("MemberCreated")
                .payload(payload)
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .build();

            outboxRepository.save(outbox);
            log.info("Outbox 이벤트 저장 완료: aggregateId={}, eventType={}", aggregateId, "MemberCreated");
        } catch (JsonProcessingException e) {
            log.error("Outbox 이벤트 직렬화 실패: {}", e.getMessage(), e);
            throw new RuntimeException("이벤트 저장 실패", e);
        }
    }
}

