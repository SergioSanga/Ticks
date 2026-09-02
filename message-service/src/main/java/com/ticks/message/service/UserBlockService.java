package com.ticks.message.service;

import java.util.List;
import java.util.UUID;

public interface UserBlockService {

    void block(UUID blockerId, UUID blockedId);

    void unblock(UUID blockerId, UUID blockedId);

    boolean isBlockedBetween(UUID userA, UUID userB);

    boolean isBlockedBy(UUID blockerId, UUID blockedId);

    List<UUID> getBlockedUserIds(UUID blockerId);
}
