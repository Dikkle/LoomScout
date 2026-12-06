package com.devotedtex.crm.prospects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OutreachMessageRepository extends JpaRepository<OutreachMessage,Long> {
    List<OutreachMessage> findTop20ByStatusOrderByCreatedAtAsc(OutreachMessage.Status status);
    long countBySentAtBetween(Instant start, Instant end);
    boolean existsByMessageId(String messageId);
    Optional<OutreachMessage> findFirstByMessageId(String messageId);
    Optional<OutreachMessage> findFirstByProspectIdAndDirectionOrderByCreatedAtDesc(Long prospectId,OutreachMessage.Direction direction);
    @Query("SELECT m FROM OutreachMessage m WHERE (:direction IS NULL OR m.direction=:direction) AND (:prospectId IS NULL OR m.prospectId=:prospectId)")
    Page<OutreachMessage> search(@Param("direction") OutreachMessage.Direction direction,@Param("prospectId") Long prospectId,Pageable pageable);
}
