package com.deokhugam.backend.service;

import com.deokhugam.backend.dto.notification.NotificationDto;
import com.deokhugam.backend.dto.notification.NotificationUpdateRequest;
import com.deokhugam.backend.entity.Notification;
import com.deokhugam.backend.mapper.NotificationMapper;
import com.deokhugam.backend.repository.NotificationRepository;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

  private final NotificationRepository repository;
  private final NotificationMapper mapper;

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
}
