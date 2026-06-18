package com.ticks.auth.repository;

import com.ticks.auth.entity.Permission;
import com.ticks.auth.entity.Role;
import com.ticks.auth.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {

    boolean existsByRoleAndPermission(Role role, Permission permission);
}
