package com.authpilot.shared.infrastructure.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, NotificationPreference.PrefId> {
    Optional<NotificationPreference> findById(NotificationPreference.PrefId id);
    default Optional<NotificationPreference> findById(UUID userId) {
        // Convenience for the dispatcher: returns the first preference row if any.
        return findAll().stream().filter(p -> p.getUserId().equals(userId)).findFirst();
    }
}
