package com.example.coupon.domain.inbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InboxRepository extends JpaRepository<Inbox, Long> {
    Optional<Inbox> findByEventId(String eventId);
    boolean existsByEventId(String eventId);
    List<Inbox> findByStatusOrderByCreatedAtAsc(InboxStatus status);
    List<Inbox> findByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(InboxStatus status, LocalDateTime dateTime);
}

