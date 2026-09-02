package com.ticks.message.controller;

import com.ticks.message.service.UserBlockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserBlockControllerTest {

    @Mock
    private UserBlockService userBlockService;

    private UserBlockController controller;

    @BeforeEach
    void setUp() {
        controller = new UserBlockController(userBlockService);
    }

    @Test
    void blockDelegatesToServiceAndReturnsNoContent() {
        UUID userId = UUID.randomUUID();
        UUID blockedUserId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.block(blockedUserId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(userBlockService).block(userId, blockedUserId);
    }

    @Test
    void unblockDelegatesToServiceAndReturnsNoContent() {
        UUID userId = UUID.randomUUID();
        UUID blockedUserId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.unblock(blockedUserId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(userBlockService).unblock(userId, blockedUserId);
    }

    @Test
    void blockStatusReturnsBlockedFlag() {
        UUID userId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();

        when(userBlockService.isBlockedBetween(userId, otherUserId)).thenReturn(true);

        ResponseEntity<java.util.Map<String, Boolean>> response = controller.blockStatus(otherUserId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("blocked", true);
    }

    @Test
    void listBlockedReturnsBlockedUserIds() {
        UUID userId = UUID.randomUUID();
        UUID blockedId = UUID.randomUUID();

        when(userBlockService.getBlockedUserIds(userId)).thenReturn(List.of(blockedId));

        ResponseEntity<List<UUID>> response = controller.listBlocked(userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(blockedId);
    }
}
