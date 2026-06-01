package com.ticks.auth.seed;

import com.ticks.auth.enums.SystemRole;
import com.ticks.auth.entity.Role;
import com.ticks.auth.repository.RoleRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuthDataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;

    public AuthDataSeeder(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedRoles();
    }

    private void seedRoles() {
        for (SystemRole roleName : SystemRole.values()) {
            Role role = roleRepository.findByNameIgnoreCase(roleName.name())
                    .orElseGet(Role::new);

            role.setName(roleName.name());
            role.setDescription(resolveRoleDescription(roleName));
            role.setIsDefault(roleName == SystemRole.MEMBER);

            roleRepository.save(role);
        }
    }

    private String resolveRoleDescription(SystemRole roleName) {
        return switch (roleName) {
            case MEMBER -> "Default role for regular application members";
            case MODERATOR -> "Role for moderation tasks and member support";
            case ADMIN -> "Full administrative access";
        };
    }
}
