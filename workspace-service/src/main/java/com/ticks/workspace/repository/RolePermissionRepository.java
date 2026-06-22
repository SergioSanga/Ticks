package com.ticks.workspace.repository;

import com.ticks.workspace.entity.PermissionEntity;
import com.ticks.workspace.entity.RoleEntity;
import com.ticks.workspace.entity.RolePermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermissionEntity, UUID> {

    boolean existsByRoleAndPermission(RoleEntity role, PermissionEntity permission);
}
