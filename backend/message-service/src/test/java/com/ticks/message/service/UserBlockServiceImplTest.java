package com.ticks.message.service;

import com.ticks.message.entity.UserBlockEntity;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.repository.UserBlockRepository;
import com.ticks.message.service.impl.UserBlockServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserBlockServiceImplTest {

    @Mock
    private UserBlockRepository userBlockRepository;

    private UserBlockServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserBlockServiceImpl(userBlockRepository);
    }

    @Test
    void blockSavesNewBlock() {
        UUID blockerId = UUID.randomUUID();
        UUID blockedId = UUID.randomUUID();

        when(userBlockRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId)).thenReturn(false);

        service.block(blockerId, blockedId);

        ArgumentCaptor<UserBlockEntity> captor = ArgumentCaptor.forClass(UserBlockEntity.class);
        verify(userBlockRepository).save(captor.capture());
        assertThat(captor.getValue().getBlockerId()).isEqualTo(blockerId);
        assertThat(captor.getValue().getBlockedId()).isEqualTo(blockedId);
    }

    @Test
    void blockIsIdempotentWhenAlreadyBlocked() {
        UUID blockerId = UUID.randomUUID();
        UUID blockedId = UUID.randomUUID();

        when(userBlockRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId)).thenReturn(true);

        service.block(blockerId, blockedId);

        verify(userBlockRepository, never()).save(any());
    }

    @Test
    void blockThrowsWhenBlockingYourself() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> service.block(userId, userId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("error.block.self");
    }

    @Test
    void unblockDeletesTheBlock() {
        UUID blockerId = UUID.randomUUID();
        UUID blockedId = UUID.randomUUID();

        service.unblock(blockerId, blockedId);

        verify(userBlockRepository).deleteByBlockerIdAndBlockedId(blockerId, blockedId);
    }

    @Test
    void isBlockedBetweenDetectsEitherDirection() {
        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();

        when(userBlockRepository.existsBlockBetween(userA, userB)).thenReturn(true);

        assertThat(service.isBlockedBetween(userA, userB)).isTrue();
    }

    @Test
    void getBlockedUserIdsReturnsBlockedIds() {
        UUID blockerId = UUID.randomUUID();
        UUID blockedId = UUID.randomUUID();
        UserBlockEntity block = new UserBlockEntity();
        block.setBlockerId(blockerId);
        block.setBlockedId(blockedId);

        when(userBlockRepository.findByBlockerId(blockerId)).thenReturn(List.of(block));

        assertThat(service.getBlockedUserIds(blockerId)).containsExactly(blockedId);
    }
}
