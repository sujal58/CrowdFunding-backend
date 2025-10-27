package com.project.crowdfunding.utils;

import com.project.crowdfunding.Entity.Role;
import com.project.crowdfunding.Enums.UserRoles;
import com.project.crowdfunding.Repository.RoleRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RoleAssignHelper {

    private final RoleRepository roleRepository;

    public  RoleAssignHelper(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Set<Role> assignRoles(Set<String> roles) {
        // If no roles are provided, assign the default role: ROLE_USER
        if (roles == null || roles.isEmpty()) {
            return Set.of(getRole(UserRoles.ROLE_USER));
        }

        // Convert input strings to corresponding UserRole enums
        Set<UserRoles> mappedRoles = new HashSet<>();

        for (String roleStr : roles) {
            // Assign ROLE_ADMIN if the string is "admin" (case-insensitive)
            // Otherwise, default to ROLE_USER
            if ("admin".equalsIgnoreCase(roleStr)) {
                mappedRoles.add(UserRoles.ROLE_ADMIN);
            }else {
                mappedRoles.add(UserRoles.ROLE_USER);
            }
        }

        // Convert each UserRole enum to its corresponding Role entity
        return mappedRoles.stream()
                .map(this::getRole)
                .collect(Collectors.toSet());
    }

    @Cacheable("roles")
    public Role getRole(UserRoles userRole) {
        return roleRepository.findByRoleName(userRole)
                .orElseThrow(() -> new RuntimeException("Role " + userRole + " not found!"));
    }
}
