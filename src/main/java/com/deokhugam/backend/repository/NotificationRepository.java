package com.deokhugam.backend.repository;

import com.deokhugam.backend.entity.Notification;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("""
    update Notification n
    set n.confirmed = true,
        n.confirmedAt = :now,
        n.updatedAt = :now
    where n.user.id = :userId
     and n.confirmed = false
""")
  int markAllAsRead(@Param("userId") UUID userId, @Param("now") Instant now);
}
