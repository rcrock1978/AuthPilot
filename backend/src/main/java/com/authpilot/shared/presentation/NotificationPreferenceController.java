package com.authpilot.shared.presentation;

import com.authpilot.shared.infrastructure.notification.NotificationEntity;
import com.authpilot.shared.infrastructure.notification.NotificationPreference;
import com.authpilot.shared.infrastructure.notification.NotificationPreferenceRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/notifications")
public class NotificationPreferenceController {

    private final NotificationPreferenceRepository repository;

    public NotificationPreferenceController(NotificationPreferenceRepository repository) {
        this.repository = repository;
    }

    public record PrefBody(NotificationEntity.Category category, boolean email_enabled, boolean in_app_enabled) {}

    @PutMapping("/preferences")
    @Transactional
    public ResponseEntity<Void> update(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody List<PrefBody> body) {
        UUID userId = UUID.fromString(jwt.getSubject());
        for (PrefBody p : body) {
            NotificationPreference pref = new NotificationPreference();
            pref.setUserId(userId);
            pref.setCategory(p.category());
            pref.setEmailEnabled(p.email_enabled());
            pref.setInAppEnabled(p.in_app_enabled());
            repository.save(pref);
        }
        return ResponseEntity.ok().build();
    }
}
