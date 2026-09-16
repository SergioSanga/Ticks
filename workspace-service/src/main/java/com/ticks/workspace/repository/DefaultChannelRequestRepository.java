package com.ticks.workspace.repository;

import com.ticks.workspace.entity.DefaultChannelRequest;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DefaultChannelRequestRepository extends JpaRepository<DefaultChannelRequest, UUID> {}
