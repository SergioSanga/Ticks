package com.ticks.message.service.impl;

import com.ticks.message.entity.UserBlockEntity;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.repository.UserBlockRepository;
import com.ticks.message.service.UserBlockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class UserBlockServiceImpl implements UserBlockService {

    private final UserBlockRepository userBlockRepository;

    public UserBlockServiceImpl(UserBlockRepository userBlockRepository) {
        this.userBlockRepository = userBlockRepository;
    }

    @Override
    @Transactional
    public void block(UUID blockerId, UUID blockedId) {
        if (blockerId.equals(blockedId)) {
            throw new BadRequestException("error.block.self");
        }
        if (userBlockRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId)) {
            return;
        }
        UserBlockEntity block = new UserBlockEntity();
        block.setBlockerId(blockerId);
        block.setBlockedId(blockedId);
        userBlockRepository.save(block);
        log.info("User {} blocked user {}", blockerId, blockedId);
    }

    @Override
    @Transactional
    public void unblock(UUID blockerId, UUID blockedId) {
        userBlockRepository.deleteByBlockerIdAndBlockedId(blockerId, blockedId);
        log.info("User {} unblocked user {}", blockerId, blockedId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBlockedBetween(UUID userA, UUID userB) {
        return userBlockRepository.existsBlockBetween(userA, userB);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBlockedBy(UUID blockerId, UUID blockedId) {
        return userBlockRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId);
    }

    @Override
    public List<UUID> getBlockedUserIds(UUID blockerId) {
        return userBlockRepository.findByBlockerId(blockerId).stream()
                .map(UserBlockEntity::getBlockedId)
                .toList();
    }
}
