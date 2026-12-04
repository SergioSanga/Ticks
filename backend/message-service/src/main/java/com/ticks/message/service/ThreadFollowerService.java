package com.ticks.message.service;

import com.ticks.message.entity.ThreadFollowerEntity;
import com.ticks.message.repository.ThreadFollowerRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ThreadFollowerService {

    private final ThreadFollowerRepository repository;

    public ThreadFollowerService(ThreadFollowerRepository repository) {
        this.repository = repository;
    }

    public void autoFollow(UUID threadId, UUID userId, UUID conversationId) {
        if (repository.findByThreadIdAndUserId(threadId, userId).isPresent()) {
            return;
        }
        insert(threadId, userId, conversationId, true);
    }

    public void follow(UUID threadId, UUID userId, UUID conversationId) {
        ThreadFollowerEntity follower = repository.findByThreadIdAndUserId(threadId, userId)
            .orElseGet(() -> new ThreadFollowerEntity(threadId, userId, conversationId));
        follower.setFollowing(true);
        save(follower, threadId, userId, true);
    }

    public void unfollow(UUID threadId, UUID userId, UUID conversationId) {
        ThreadFollowerEntity follower = repository.findByThreadIdAndUserId(threadId, userId)
            .orElseGet(() -> new ThreadFollowerEntity(threadId, userId, conversationId));
        follower.setFollowing(false);
        save(follower, threadId, userId, false);
    }

    public boolean isFollowing(UUID threadId, UUID userId) {
        return repository.findByThreadIdAndUserId(threadId, userId)
            .map(ThreadFollowerEntity::isFollowing)
            .orElse(false);
    }

    public List<UUID> activeFollowerIds(UUID threadId, UUID actorUserId) {
        return repository.findActiveFollowerIdsExcluding(threadId, actorUserId);
    }

    private void insert(UUID threadId, UUID userId, UUID conversationId, boolean following) {
        ThreadFollowerEntity follower = new ThreadFollowerEntity(threadId, userId, conversationId);
        follower.setFollowing(following);
        save(follower, threadId, userId, following);
    }

    private void save(ThreadFollowerEntity follower, UUID threadId, UUID userId, boolean following) {
        try {
            repository.saveAndFlush(follower);
        } catch (DataIntegrityViolationException duplicate) {
            repository.findByThreadIdAndUserId(threadId, userId).ifPresent(existing -> {
                existing.setFollowing(following);
                repository.save(existing);
            });
        }
    }
}
