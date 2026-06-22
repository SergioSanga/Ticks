package com.ticks.workspace.seed;

import com.ticks.workspace.entity.PermissionEntity;
import com.ticks.workspace.entity.RoleEntity;
import com.ticks.workspace.entity.RolePermissionEntity;
import com.ticks.workspace.enums.WorkspacePermission;
import com.ticks.workspace.enums.WorkspaceRole;
import com.ticks.workspace.repository.PermissionRepository;
import com.ticks.workspace.repository.RolePermissionRepository;
import com.ticks.workspace.repository.RoleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "application.authorization.seed",
        name = "enabled",
        havingValue = "true"
)
public class AuthorizationSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public AuthorizationSeeder(RoleRepository roleRepository,
                                PermissionRepository permissionRepository,
                                RolePermissionRepository rolePermissionRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Starting authorization seed");
        seedPermissions();
        seedRoles();
        seedRolePermissions();
        log.info("Finished authorization seed");
    }

    private void seedPermissions() {
        int created = 0;
        int updated = 0;

        for (WorkspacePermission permissionName : WorkspacePermission.values()) {
            PermissionEntity permission = permissionRepository.findByNameIgnoreCase(permissionName.name())
                    .or(() -> permissionRepository.findByNameIgnoreCase(permissionName.getValue()))
                    .orElseGet(() -> {
                        log.debug("Creating permission {}", permissionName.getValue());
                        return new PermissionEntity();
                    });

            boolean isNew = permission.getId() == null;
            permission.setName(permissionName.getValue());
            permission.setDescription(permissionName.getDescription());
            permission.setCategory(permissionName.getCategory());

            permissionRepository.save(permission);
            if (isNew) {
                created++;
            } else {
                updated++;
            }
        }

        log.info("Seeded permissions: {} created, {} updated", created, updated);
    }

    private void seedRoles() {
        int created = 0;
        int updated = 0;

        for (WorkspaceRole roleName : WorkspaceRole.values()) {
            RoleEntity role = roleRepository.findByNameIgnoreCase(roleName.name())
                    .orElseGet(() -> {
                        log.debug("Creating role {}", roleName.name());
                        return new RoleEntity();
                    });

            boolean isNew = role.getId() == null;
            role.setName(roleName.name());
            role.setDescription(resolveRoleDescription(roleName));
            role.setIsDefault(roleName == WorkspaceRole.MEMBER);

            roleRepository.save(role);
            if (isNew) {
                created++;
            } else {
                updated++;
            }
        }

        log.info("Seeded roles: {} created, {} updated", created, updated);
    }

    private void seedRolePermissions() {
        int created = 0;

        for (WorkspaceRole roleName : WorkspaceRole.values()) {
            RoleEntity role = roleRepository.findByNameIgnoreCase(roleName.name())
                    .orElseThrow(() -> new IllegalStateException("Role is not seeded: " + roleName));

            for (WorkspacePermission permissionName : WorkspacePermission.defaultsFor(roleName)) {
                PermissionEntity permission = permissionRepository.findByNameIgnoreCase(permissionName.getValue())
                        .orElseThrow(() -> new IllegalStateException("Permission is not seeded: " + permissionName));

                if (!rolePermissionRepository.existsByRoleAndPermission(role, permission)) {
                    rolePermissionRepository.save(new RolePermissionEntity(role, permission));
                    created++;
                    log.debug("Linked role {} to permission {}", roleName.name(), permissionName.getValue());
                }
            }
        }

        log.info("Seeded role-permission links: {} created", created);
    }

    private String resolveRoleDescription(WorkspaceRole roleName) {
        return switch (roleName) {
            case OWNER -> "Workspace owner with full administrative and billing-level access";
            case ADMIN -> "Workspace administrator with management permissions";
            case MEMBER -> "Default role for regular workspace members";
            case GUEST -> "Limited read-only workspace access";
        };
    }
}
