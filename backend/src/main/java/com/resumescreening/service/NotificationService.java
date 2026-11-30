package com.resumescreening.service;

import com.resumescreening.dto.NotificationDto;
import com.resumescreening.entity.Notification;
import com.resumescreening.entity.User;
import com.resumescreening.exception.ResourceNotFoundException;
import com.resumescreening.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    public static final String SHORTLISTED = "SHORTLISTED";
    public static final String TEST_PASSED = "TEST_PASSED";
    public static final String TEST_FAILED = "TEST_FAILED";

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public NotificationDto notify(User recipient, String type, String title, String message) {
        return notify(recipient, type, title, message, null);
    }

    @Transactional
    public NotificationDto notify(User recipient, String type, String title, String message, String link) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setLink(link);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(n);
        return toDto(n);
    }

    public List<NotificationDto> listFor(User user) {
        return notificationRepository.findByRecipientOrderByCreatedAtDesc(user).stream()
                .map(this::toDto)
                .toList();
    }

    public long unreadCount(User user) {
        return notificationRepository.countByRecipientAndReadFalse(user);
    }

    @Transactional
    public void markRead(User user, Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        if (!n.getRecipient().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This notification is not yours");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getTitle(),
                n.getMessage(), n.getLink(), n.isRead(), n.getCreatedAt());
    }
}
