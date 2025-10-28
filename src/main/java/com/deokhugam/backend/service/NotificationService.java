package com.deokhugam.backend.service;

import com.deokhugam.backend.dto.cursor.CursorPageResponseNotificationDto;
import com.deokhugam.backend.dto.notification.NotificationDto;
import com.deokhugam.backend.dto.notification.NotificationUpdateRequest;
import com.deokhugam.backend.entity.Notification;
import com.deokhugam.backend.mapper.NotificationMapper;
import com.deokhugam.backend.repository.NotificationRepository;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

  private final NotificationRepository repository;
  private final NotificationMapper mapper;

  //TODO TEST
  public NotificationDto getById(UUID id) {
    Notification notification = repository.findById(id)
        .orElseThrow(() -> new NoSuchElementException("Notification with id " + id + " not found"));
    return mapper.toDto(notification);
  }

  @Transactional
  public NotificationDto updateRead(UUID userId, UUID notificationId, NotificationUpdateRequest request) {
    Notification n = repository.findById(notificationId)
        .orElseThrow(() -> new NoSuchElementException("Notification with id " + notificationId + " not found"));

    if (!n.getUser().getId().equals(userId)) {
      throw new RuntimeException("Access denied");
    }

    n.update(request);
    if (n.isConfirmed()) {
      setConfirmedAt(n, Instant.now());
    } else {
      setConfirmedAt(n, null);
    }
    return mapper.toDto(n);
  }

  private void setConfirmedAt(Notification n, Instant confirmedAt) {
    try {
      var f = n.getClass().getDeclaredField("confirmedAt");
      f.setAccessible(true);
      f.set(n, confirmedAt);
    } catch (Exception e) {
        throw new RuntimeException(e);
    }
  }

  @Transactional
  public int readAll(UUID userId) {
    return repository.markAllAsRead(userId, Instant.now());
  }

  @Transactional(readOnly = true)
  public CursorPageResponseNotificationDto list(
      UUID userId,
      Sort.Direction direction,
      String cursor,
      Instant after,
      int limit
  ) {
    int size = Math.max(1, Math.min(limit, 100));
    PageRequest pageable = PageRequest.of(0, size);

    List<Notification> rows;

    Instant cursorCreatedAt = null;
    UUID cursorId = null;
    if (cursor != null && !cursor.isBlank()) {
      String[] parts = cursor.split("\\|");
      if (parts.length == 2) {
        cursorCreatedAt = Instant.parse(parts[0]);
        cursorId = UUID.fromString(parts[1]);
      }
    }

    if (cursorCreatedAt != null && cursorId != null) {
      if (direction == Sort.Direction.ASC) {
        rows = repository.findAfterCursorAsc(userId, cursorCreatedAt, cursorId, pageable);
      } else {
        rows = repository.findAfterCursorDesc(userId, cursorCreatedAt, cursorId, pageable);
      }
    } else {
      if (direction == Sort.Direction.ASC) {
        rows = repository.findFirstPageAsc(userId, after, pageable);
      } else {
        rows = repository.findFirstPageDesc(userId, after, pageable);
      }
    }

    List<NotificationDto> content = rows.stream()
        .map(mapper::toDto)
        .toList();

    boolean hasNext = content.size() == size;
    String nextCursor = null;
    Instant nextAfter = null;

    if (!content.isEmpty()) {
      Notification tail = rows.get(rows.size() - 1);
      nextCursor = tail.getCreatedAt() + "|" + tail.getId();
      nextAfter = tail.getCreatedAt();
    }

    return new CursorPageResponseNotificationDto(
        content,
        nextCursor,
        nextAfter,
        content.size(),
        content.size(),
        hasNext
    );
  }

}
