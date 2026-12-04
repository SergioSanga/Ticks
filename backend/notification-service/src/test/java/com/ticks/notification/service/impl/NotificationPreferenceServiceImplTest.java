package com.ticks.notification.service.impl;

import com.ticks.notification.dto.response.NotificationPreferenceResponseDto;
import com.ticks.notification.entity.NotificationPreferenceEntity;
import com.ticks.notification.repository.NotificationPreferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationPreferenceServiceImplTest {

    @Mock
    private NotificationPreferenceRepository repository;

    private NotificationPreferenceServiceImpl service;

    private UUID userId;
    private UUID workspaceId;

    @BeforeEach
    void setUp() {
        service = new NotificationPreferenceServiceImpl(repository);
        userId = UUID.randomUUID();
        workspaceId = UUID.randomUUID();
    }

    private NotificationPreferenceEntity preference(Boolean notifyOnReplies) {
        NotificationPreferenceEntity entity = new NotificationPreferenceEntity(UUID.randomUUID(), userId, workspaceId);
        entity.setNotifyOnReplies(notifyOnReplies);
        return entity;
    }

    @Test
    void shouldNotifyOnReplies_whenNoPreferenceExists_defaultsToTrue() {
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId)).thenReturn(Optional.empty());

        assertThat(service.shouldNotifyOnReplies(userId, workspaceId)).isTrue();
    }

    @Test
    void shouldNotifyOnReplies_whenNotifyOnRepliesIsNull_defaultsToTrue() {
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId))
                .thenReturn(Optional.of(preference(null)));

        assertThat(service.shouldNotifyOnReplies(userId, workspaceId)).isTrue();
    }

    @Test
    void shouldNotifyOnReplies_whenNotifyOnRepliesIsFalse_returnsFalse() {
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId))
                .thenReturn(Optional.of(preference(false)));

        assertThat(service.shouldNotifyOnReplies(userId, workspaceId)).isFalse();
    }

    @Test
    void shouldNotifyOnReplies_whenNotifyOnRepliesIsTrue_returnsTrue() {
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId))
                .thenReturn(Optional.of(preference(true)));

        assertThat(service.shouldNotifyOnReplies(userId, workspaceId)).isTrue();
    }

    @Test
    void get_reflectsStoredValue() {
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId))
                .thenReturn(Optional.of(preference(false)));

        NotificationPreferenceResponseDto result = service.get(userId, workspaceId);

        assertThat(result.workspaceId()).isEqualTo(workspaceId);
        assertThat(result.notifyOnReplies()).isFalse();
        assertThat(result.soundEnabled()).isTrue();
    }

    @Test
    void get_whenNoPreferenceDefaultsToTrue() {
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId)).thenReturn(Optional.empty());

        NotificationPreferenceResponseDto result = service.get(userId, workspaceId);

        assertThat(result.notifyOnReplies()).isTrue();
        assertThat(result.soundEnabled()).isTrue();
    }

    @Test
    void update_createsPreferenceWhenMissing() {
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId)).thenReturn(Optional.empty());

        NotificationPreferenceResponseDto result = service.update(userId, workspaceId, false, null);

        verify(repository).findByUserIdAndWorkspaceId(userId, workspaceId);
        verify(repository).save(any(NotificationPreferenceEntity.class));
        assertThat(result.notifyOnReplies()).isFalse();
    }

    @Test
    void update_updatesExistingRowWhenPresent() {
        NotificationPreferenceEntity existing = preference(true);
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId)).thenReturn(Optional.of(existing));

        NotificationPreferenceResponseDto result = service.update(userId, workspaceId, false, null);

        verify(repository).save(existing);
        assertThat(existing.getNotifyOnReplies()).isFalse();
        assertThat(result.notifyOnReplies()).isFalse();
    }

    @Test
    void update_onDuplicateKeyReloadingAndUpdatesExistingRecord() {
        NotificationPreferenceEntity existing = preference(true);
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));
        when(repository.save(any(NotificationPreferenceEntity.class)))
                .thenThrow(new DuplicateKeyException("race"))
                .thenReturn(existing);

        NotificationPreferenceResponseDto result = service.update(userId, workspaceId, false, null);

        verify(repository, times(2)).save(any(NotificationPreferenceEntity.class));
        verify(repository).save(existing);
        assertThat(existing.getNotifyOnReplies()).isFalse();
        assertThat(result.notifyOnReplies()).isFalse();
    }

    @Test
    void update_whenSoundEnabledOnly_updatesSoundAndKeepsReplies() {
        NotificationPreferenceEntity existing = preference(true);
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId)).thenReturn(Optional.of(existing));

        NotificationPreferenceResponseDto result = service.update(userId, workspaceId, null, false);

        verify(repository).save(existing);
        assertThat(existing.getNotifyOnReplies()).isTrue();
        assertThat(existing.getSoundEnabled()).isFalse();
        assertThat(result.notifyOnReplies()).isTrue();
        assertThat(result.soundEnabled()).isFalse();
    }

    @Test
    void get_whenSoundEnabledIsNull_defaultsToTrue() {
        NotificationPreferenceEntity entity = preference(true);
        entity.setSoundEnabled(null);
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId)).thenReturn(Optional.of(entity));

        NotificationPreferenceResponseDto result = service.get(userId, workspaceId);

        assertThat(result.soundEnabled()).isTrue();
    }

    @Test
    void shouldNotifyOnReplies_isScopedToWorkspace() {
        UUID otherWorkspaceId = UUID.randomUUID();

        when(repository.findByUserIdAndWorkspaceId(userId, otherWorkspaceId)).thenReturn(Optional.empty());
        when(repository.findByUserIdAndWorkspaceId(userId, workspaceId))
                .thenReturn(Optional.of(preference(false)));

        assertThat(service.shouldNotifyOnReplies(userId, otherWorkspaceId)).isTrue();
        assertThat(service.shouldNotifyOnReplies(userId, workspaceId)).isFalse();
        verify(repository, never()).findByUserIdAndWorkspaceId(userId, null);
    }
}
