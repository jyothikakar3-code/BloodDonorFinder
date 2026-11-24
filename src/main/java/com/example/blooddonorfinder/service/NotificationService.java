package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.NotificationCreateRequest;
import com.example.blooddonorfinder.dto.NotificationResponse;
import com.example.blooddonorfinder.entity.Notification;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.NotificationRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public NotificationResponse create(NotificationCreateRequest request) {
        if (request == null || request.recipientId() == null) {
            throw new InvalidOperationException("Notification recipient is required");
        }
        User recipient = userRepository.findById(request.recipientId())
            .orElseThrow(() -> new ResourceNotFoundException("Notification recipient", request.recipientId()));
        return toResponse(notificationRepository.save(
            new Notification(recipient, request.title(), request.message())));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@authorizationService.isSelfOrAdmin(#recipientId, authentication)")
    public List<NotificationResponse> unreadForUser(Long recipientId) {
        if (recipientId == null) {
            throw new InvalidOperationException("Notification recipient is required");
        }
        if (!userRepository.existsById(recipientId)) {
            throw new ResourceNotFoundException("User", recipientId);
        }
        return notificationRepository.findByRecipientIdAndReadFalseOrderByCreatedAtDesc(recipientId)
            .stream().map(this::toResponse).toList();
    }

    @Transactional
    @PreAuthorize("@authorizationService.isSelfOrAdmin(#recipientId, authentication)")
    public NotificationResponse markRead(Long notificationId, Long recipientId) {
        if (notificationId == null || recipientId == null) {
            throw new InvalidOperationException("Notification and recipient ids are required");
        }
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, recipientId)
            .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
            notification.getId(), notification.getRecipient().getId(), notification.getTitle(),
            notification.getMessage(), notification.isRead(), notification.getCreatedAt());
    }
}
