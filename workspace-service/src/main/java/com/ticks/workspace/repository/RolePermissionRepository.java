package com.ticks.workspace.repository;

import com.ticks.workspace.entity.Permission;
import com.ticks.workspace.entity.Role;
import com.ticks.workspace.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {

    boolean existsByRoleAndPermission(Role role, Permission permission);
}
