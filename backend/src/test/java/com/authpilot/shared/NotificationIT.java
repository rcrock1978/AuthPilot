package com.authpilot.shared;

import com.authpilot.shared.application.NotificationDispatcher;
import com.authpilot.shared.domain.NotificationCategory;
import com.authpilot.shared.infrastructure.notification.NotificationEntity;
import com.authpilot.shared.infrastructure.notification.NotificationPreference;
import com.authpilot.shared.infrastructure.notification.NotificationPreferenceRepository;
import com.authpilot.shared.infrastructure.notification.NotificationRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationIT {

    @Test
    void dispatch_writes_one_in_app_row_when_email_disabled() {
        var notif = mock(NotificationRepository.class);
        var prefs = mock(NotificationPreferenceRepository.class);
        var email = mock(com.authpilot.shared.application.EmailSender.class);

        UUID userId = UUID.randomUUID();
        NotificationPreference p = new NotificationPreference();
        p.setUserId(userId);
        p.setCategory(NotificationCategory.sla_warning);
        p.setEmailEnabled(false);
        p.setInAppEnabled(true);
        when(prefs.findById(userId)).thenReturn(Optional.of(p));
        when(notif.save(any(NotificationEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        var dispatcher = new NotificationDispatcher(notif, prefs, email);
        dispatcher.send(java.util.List.of(userId), NotificationCategory.sla_warning, "s", "b", UUID.randomUUID());

        verify(email, never()).send(any(), any(), any());
        verify(notif, times(1)).save(any(NotificationEntity.class));
        assertThat(p.isEmailEnabled()).isFalse();
    }
}
