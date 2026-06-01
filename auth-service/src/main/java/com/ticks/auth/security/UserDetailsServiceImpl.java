package com.ticks.auth.security;

import com.ticks.auth.entity.User;
import com.ticks.auth.repository.UserRepository;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailWithRole(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new UsernameNotFoundException("User is deleted: " + email);
        }

        List<GrantedAuthority> authorities = List.of(createRoleAuthority(user));

        return new org.springframework.security.core.userdetails.User(
                user.getId().toString(),
                user.getPasswordHash(),
                true, true, true, true,
                authorities
        );
    }

    private GrantedAuthority createRoleAuthority(User user) {
        String roleName = user.getRole() != null && user.getRole().getName() != null
                ? user.getRole().getName().toUpperCase()
                : "MEMBER";
        return new SimpleGrantedAuthority("ROLE_" + roleName);
    }
}
