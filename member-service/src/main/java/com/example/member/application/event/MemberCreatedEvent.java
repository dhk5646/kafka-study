package com.example.member.application.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MemberCreatedEvent {
    private Long memberId;
    private String email;
    private String name;
    private LocalDateTime createdAt;
}

