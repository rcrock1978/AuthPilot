package com.authpilot.shared.presentation;

import com.authpilot.shared.infrastructure.notification.NotificationEntity;
import com.authpilot.shared.infrastructure.notification.NotificationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/notifications")
public class NotificationController {

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<NotificationEntity>> inbox(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "true") boolean unread_only,
            @RequestParam(defaultValue = "50") int limit) {
        UUID userId = UUID.fromString(jwt.getSubject());
        List<NotificationEntity> out = repository.findAll().stream()
            .filter(n -> n.getUserId().equals(userId))
            .filter(n -> !unread_only || n.getReadAt() == null)
            .limit(limit)
            .toList();
        return ResponseEntity.ok(out);
    }
}
