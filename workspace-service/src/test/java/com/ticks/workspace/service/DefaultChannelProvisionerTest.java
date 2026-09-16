package com.ticks.workspace.service;

import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.config.JpaConfig;
import com.ticks.workspace.gateway.messageservice.DefaultChannelClient;
import com.ticks.workspace.repository.DefaultChannelRequestRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DataJpaTest(properties = "application.default-channel.retry-delay-ms=3600000")
@Import({DefaultChannelProvisioner.class, JpaConfig.class})
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DefaultChannelProvisionerTest {
    @Autowired DefaultChannelProvisioner provisioner;
    @Autowired DefaultChannelRequestRepository requests;
    @Autowired WorkspaceRepository workspaces;
    @Autowired PlatformTransactionManager manager;
    @MockBean DefaultChannelClient client;

    @Test
    void provisionsOnlyAfterCommit() {
        var owner = UUID.randomUUID();
        var id = new TransactionTemplate(manager).execute(status -> {
            var workspace = workspaces.save(new WorkspaceEntity("Team", "team", null, null, owner));
            provisioner.request(workspace.getId(), owner);
            verifyNoInteractions(client);
            return workspace.getId();
        });
        verify(client).ensureDefaultChannel(id, owner);
        assertThat(requests.existsById(id)).isFalse();
    }

    @Test
    void rollbackDoesNotCreateAChannelOrLeaveARequest() {
        var owner = UUID.randomUUID();
        var id = new TransactionTemplate(manager).execute(status -> {
            var workspace = workspaces.save(new WorkspaceEntity("Rollback", "rollback", null, null, owner));
            provisioner.request(workspace.getId(), owner);
            status.setRollbackOnly();
            return workspace.getId();
        });
        verifyNoInteractions(client);
        assertThat(workspaces.existsById(id)).isFalse();
        assertThat(requests.existsById(id)).isFalse();
    }

    @Test
    void retriesPersistedRequestAfterMessageServiceRecovers() {
        doThrow(new IllegalStateException("unavailable")).when(client).ensureDefaultChannel(any(), any());
        var owner = UUID.randomUUID();
        var id = new TransactionTemplate(manager).execute(status -> {
            var workspace = workspaces.save(new WorkspaceEntity("Retry", "retry", null, null, owner));
            provisioner.request(workspace.getId(), owner);
            return workspace.getId();
        });
        assertThat(workspaces.existsById(id)).isTrue();
        assertThat(requests.existsById(id)).isTrue();
        doNothing().when(client).ensureDefaultChannel(any(), any());
        provisioner.retryPending();
        verify(client, times(2)).ensureDefaultChannel(id, owner);
        assertThat(requests.existsById(id)).isFalse();
    }
}
