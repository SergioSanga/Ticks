package com.ticks.workspace.service;

import com.ticks.workspace.entity.DefaultChannelRequest;
import com.ticks.workspace.gateway.messageservice.DefaultChannelClient;
import com.ticks.workspace.repository.DefaultChannelRequestRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
public class DefaultChannelProvisioner {
    public record Requested(UUID workspaceId) {}

    private final DefaultChannelRequestRepository requests;
    private final WorkspaceRepository workspaces;
    private final DefaultChannelClient client;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    public DefaultChannelProvisioner(DefaultChannelRequestRepository requests, WorkspaceRepository workspaces,
            DefaultChannelClient client, ApplicationEventPublisher events, PlatformTransactionManager manager) {
        this.requests = requests;
        this.workspaces = workspaces;
        this.client = client;
        this.events = events;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void request(UUID workspaceId, UUID ownerId) {
        requests.save(new DefaultChannelRequest(workspaceId, ownerId));
        events.publishEvent(new Requested(workspaceId));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreated(Requested event) {
        provision(event.workspaceId());
    }

    @Scheduled(fixedDelayString = "${application.default-channel.retry-delay-ms:10000}",
            initialDelayString = "${application.default-channel.retry-delay-ms:10000}")
    public void retryPending() {
        requests.findAll(PageRequest.of(0, 50)).forEach(request -> provision(request.getWorkspaceId()));
    }

    private void provision(UUID workspaceId) {
        try {
            transaction.executeWithoutResult(status -> requests.findById(workspaceId).ifPresent(request -> {
                workspaces.findActiveById(workspaceId).ifPresent(workspace ->
                        client.ensureDefaultChannel(workspaceId, workspace.getOwnerId()));
                requests.deleteById(workspaceId);
            }));
        } catch (RuntimeException exception) {
            log.warn("Default channel provisioning pending for workspace {} ({})",
                    workspaceId, exception.getClass().getSimpleName());
        }
    }
}
