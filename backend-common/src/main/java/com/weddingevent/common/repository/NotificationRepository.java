package com.weddingevent.common.repository;

import com.weddingevent.common.domain.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * One table, two products. {@code studioId} set: the admin console (ADR-0001), for the whole studio team or, with
 * {@code recipientUserId}, for one of its accounts (CR-22). {@code studioId} null: a mobile user's inbox (FN-NOTI-01).
 */
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    // ---- Admin console: the studio's shared notifications and the account's own ----

    @Query("""
            select n from Notification n
            where n.studioId = :studioId and (n.recipientUserId is null or n.recipientUserId = :userId)
            order by n.createdAt desc limit 30""")
    List<Notification> findLatestFor(@Param("studioId") UUID studioId, @Param("userId") UUID userId);

    @Query("""
            select n from Notification n
            where n.id = :id and n.studioId = :studioId and (n.recipientUserId is null or n.recipientUserId = :userId)""")
    Optional<Notification> findOneFor(@Param("id") UUID id, @Param("studioId") UUID studioId, @Param("userId") UUID userId);

    @Modifying
    @Query("""
            update Notification n set n.read = true
            where n.read = false and n.studioId = :studioId and (n.recipientUserId is null or n.recipientUserId = :userId)""")
    int markAllRead(@Param("studioId") UUID studioId, @Param("userId") UUID userId);

    // ---- Mobile user inbox ----

    Page<Notification> findAllByRecipientUserIdOrderByCreatedAtDesc(UUID recipientUserId, Pageable pageable);

    Optional<Notification> findByIdAndRecipientUserId(UUID id, UUID recipientUserId);
}
