package com.ticks.message.service;

import com.ticks.message.entity.ThreadFollowerEntity;
import com.ticks.message.repository.ThreadFollowerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThreadFollowerServiceTest {

    @Mock
    private ThreadFollowerRepository repository;

    private ThreadFollowerService service;

    @BeforeEach
    void setUp() {
        service = new ThreadFollowerService(repository);
    }

    @Test
    void autoFollowInsertsRecordWhenNoneExists() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.empty());

        service.autoFollow(threadId, userId, conversationId);

        ArgumentCaptor<ThreadFollowerEntity> captor = ArgumentCaptor.forClass(ThreadFollowerEntity.class);
        verify(repository).saveAndFlush(captor.capture());
        ThreadFollowerEntity saved = captor.getValue();
        assertThat(saved.getThreadId()).isEqualTo(threadId);
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getConversationId()).isEqualTo(conversationId);
        assertThat(saved.getFollowing()).isTrue();
    }

    @Test
    void autoFollowDoesNotSaveWhenRecordAlreadyExistsEvenIfDisabled() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ThreadFollowerEntity existing = new ThreadFollowerEntity(threadId, userId, UUID.randomUUID());
        existing.setFollowing(false);
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.of(existing));

        service.autoFollow(threadId, userId, UUID.randomUUID());

        verify(repository, never()).saveAndFlush(any(ThreadFollowerEntity.class));
    }

    @Test
    void followReEnablesExistingDisabledRecord() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ThreadFollowerEntity existing = new ThreadFollowerEntity(threadId, userId, conversationId);
        existing.setFollowing(false);
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.of(existing));

        service.follow(threadId, userId, conversationId);

        ArgumentCaptor<ThreadFollowerEntity> captor = ArgumentCaptor.forClass(ThreadFollowerEntity.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getFollowing()).isTrue();
        assertThat(captor.getValue()).isSameAs(existing);
    }

    @Test
    void followCreatesRecordWhenNoneExists() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.empty());

        service.follow(threadId, userId, conversationId);

        ArgumentCaptor<ThreadFollowerEntity> captor = ArgumentCaptor.forClass(ThreadFollowerEntity.class);
        verify(repository).saveAndFlush(captor.capture());
        ThreadFollowerEntity saved = captor.getValue();
        assertThat(saved.getThreadId()).isEqualTo(threadId);
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getConversationId()).isEqualTo(conversationId);
        assertThat(saved.getFollowing()).isTrue();
    }

    @Test
    void unfollowPersistsExplicitDisabledStateWithoutDeleting() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ThreadFollowerEntity existing = new ThreadFollowerEntity(threadId, userId, conversationId);
        existing.setFollowing(true);
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.of(existing));

        service.unfollow(threadId, userId, conversationId);

        ArgumentCaptor<ThreadFollowerEntity> captor = ArgumentCaptor.forClass(ThreadFollowerEntity.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getFollowing()).isFalse();
        verify(repository, never()).delete(any(ThreadFollowerEntity.class));
        verify(repository, never()).deleteById(any());
    }

    @Test
    void unfollowDoesNotThrowWhenNoRecordExists() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.empty());

        assertThatCode(() -> service.unfollow(threadId, userId, conversationId)).doesNotThrowAnyException();

        ArgumentCaptor<ThreadFollowerEntity> captor = ArgumentCaptor.forClass(ThreadFollowerEntity.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getFollowing()).isFalse();
    }

    @Test
    void isFollowingReturnsFalseWhenRecordMissing() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.empty());

        assertThat(service.isFollowing(threadId, userId)).isFalse();
    }

    @Test
    void isFollowingReturnsTrueWhenFollowingTrue() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ThreadFollowerEntity existing = new ThreadFollowerEntity(threadId, userId, UUID.randomUUID());
        existing.setFollowing(true);
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.of(existing));

        assertThat(service.isFollowing(threadId, userId)).isTrue();
    }

    @Test
    void isFollowingReturnsFalseWhenFollowingFalse() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ThreadFollowerEntity existing = new ThreadFollowerEntity(threadId, userId, UUID.randomUUID());
        existing.setFollowing(false);
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.of(existing));

        assertThat(service.isFollowing(threadId, userId)).isFalse();
    }

    @Test
    void isFollowingTreatsNullAsFollowing() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ThreadFollowerEntity existing = new ThreadFollowerEntity(threadId, userId, UUID.randomUUID());
        existing.setFollowing(null);
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.of(existing));

        assertThat(service.isFollowing(threadId, userId)).isTrue();
    }

    @Test
    void activeFollowerIdsDelegatesToRepository() {
        UUID threadId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        List<UUID> followerIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        when(repository.findActiveFollowerIdsExcluding(threadId, actorUserId)).thenReturn(followerIds);

        assertThat(service.activeFollowerIds(threadId, actorUserId)).isSameAs(followerIds);
    }

    @Test
    void saveRetriesOnDataIntegrityViolationByReloadingExistingRow() {
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ThreadFollowerEntity existing = new ThreadFollowerEntity(threadId, userId, conversationId);
        existing.setFollowing(false);
        when(repository.findByThreadIdAndUserId(threadId, userId)).thenReturn(Optional.of(existing));
        doThrow(new DataIntegrityViolationException("duplicate")).when(repository).saveAndFlush(any(ThreadFollowerEntity.class));

        service.follow(threadId, userId, conversationId);

        verify(repository).save(existing);
        assertThat(existing.getFollowing()).isTrue();
    }
}

