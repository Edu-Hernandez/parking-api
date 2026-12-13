package com.edu.parking_api.members.application;

import com.edu.parking_api.auth.application.PlatformOwnerGuard;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.dto.RoleWithPermissions;
import com.edu.parking_api.members.domain.exception.RoleIdNotFoundException;
import com.edu.parking_api.members.domain.model.Permission;
import com.edu.parking_api.members.domain.model.Role;
import com.edu.parking_api.members.domain.repository.PermissionRepository;
import com.edu.parking_api.members.domain.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reemplaza los permisos de un rol. Solo el owner de la plataforma puede hacerlo y el cambio
 * aplica a todas las empresas, porque los permisos se leen de la base en cada operación.
 * Es atómico: o quedan todos los permisos nuevos o se conservan los anteriores.
 */
@Service
public class ReplaceRolePermissionsUseCase {

    private final PlatformOwnerGuard platformOwnerGuard;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public ReplaceRolePermissionsUseCase(
            PlatformOwnerGuard platformOwnerGuard,
            RoleRepository roleRepository,
            PermissionRepository permissionRepository) {
        this.platformOwnerGuard = platformOwnerGuard;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Transactional
    public RoleWithPermissions execute(UUID actorId, UUID roleId, Collection<String> permissionCodes) {
        platformOwnerGuard.requirePlatformOwner(actorId);
        Role role = roleRepository.findById(roleId).orElseThrow(RoleIdNotFoundException::new);

        Map<String, Permission> catalog = new HashMap<>();
        for (Permission permission : permissionRepository.findAll()) {
            catalog.put(permission.code(), permission);
        }

        Set<String> requested = permissionCodes.stream()
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<String> unknown = requested.stream().filter(code -> !catalog.containsKey(code)).toList();
        if (!unknown.isEmpty()) {
            throw new InvalidInputException("Permisos desconocidos: " + String.join(", ", unknown));
        }

        permissionRepository.replaceForRole(
                role.id(),
                requested.stream().map(code -> catalog.get(code).id()).toList());

        return new RoleWithPermissions(role, requested.stream().sorted().toList());
    }
}
