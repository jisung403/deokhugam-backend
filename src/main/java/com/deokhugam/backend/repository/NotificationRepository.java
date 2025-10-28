package com.deokhugam.backend.repository;

import com.deokhugam.backend.entity.Notification;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

  //TODO TEST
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

  @Query("""
   select n from Notification n
   where n.user.id = :userId
   and (:after is null or n.createdAt <= :after)
   order by n.createdAt desc, n.id desc
""")
  List<Notification> findFirstPageDesc(@Param("userId") UUID userId,
      @Param("after") Instant after, Pageable pageable);

  @Query("""
    select n from Notification n
    where n.user.id = :userId
    and(:after is null or n.createdAt >= :after)
    order by n.createdAt asc, n.id asc
""")
  List<Notification> findFirstPageAsc(@Param("userId") UUID userID,
      @Param("after") Instant after, Pageable pageable);

  @Query("""
   select n from Notification n
   where n.user.id = :userId
   and(n.createdAt < :cAt or (n.createdAt = :cAt and n.id < :cId))
   order by n.createdAt desc, n.id desc
""")
  List<Notification> findAfterCursorDesc(@Param("userId") UUID userId,
      @Param("cAt") Instant createdAt, @Param("cId") UUID id, Pageable pageable);

  @Query("""
    select n from Notification n
    where n.user.id = :userId
    and ( n.createdAt > :cAt
    or (n.createdAt = :cAt and n.id > :cId) )
    order by n.createdAt asc, n.id asc
  """)
  List<Notification> findAfterCursorAsc(@Param("userId") UUID userId,
      @Param("cAt") Instant createdAt,
      @Param("cId") UUID id,
      Pageable pageable);
}
