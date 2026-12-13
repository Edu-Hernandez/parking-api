package com.edu.parking_api.members.application;

import com.edu.parking_api.auth.application.PlatformOwnerGuard;
import com.edu.parking_api.members.domain.model.Permission;
import com.edu.parking_api.members.domain.repository.PermissionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Catálogo completo de permisos asignables a un rol. Solo lo consulta el owner de la
 * plataforma, que es quien administra qué puede hacer cada rol.
 */
@Service
public class ListPermissionsUseCase {

    private final PlatformOwnerGuard platformOwnerGuard;
    private final PermissionRepository permissionRepository;

    public ListPermissionsUseCase(PlatformOwnerGuard platformOwnerGuard, PermissionRepository permissionRepository) {
        this.platformOwnerGuard = platformOwnerGuard;
        this.permissionRepository = permissionRepository;
    }

    public List<Permission> execute(UUID actorId) {
        platformOwnerGuard.requirePlatformOwner(actorId);
        return permissionRepository.findAll();
    }
}
