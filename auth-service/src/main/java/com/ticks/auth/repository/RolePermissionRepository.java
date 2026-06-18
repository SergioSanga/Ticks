package com.ticks.auth.repository;

import com.ticks.auth.entity.PermissionEntity;
import com.ticks.auth.entity.RoleEntity;
import com.ticks.auth.entity.RolePermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermissionEntity, UUID> {

    boolean existsByRoleAndPermission(RoleEntity role, PermissionEntity permission);
}
