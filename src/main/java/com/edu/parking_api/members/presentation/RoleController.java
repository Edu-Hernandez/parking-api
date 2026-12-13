package com.edu.parking_api.members.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.members.application.ListRolesUseCase;
import com.edu.parking_api.members.application.ReplaceRolePermissionsUseCase;
import com.edu.parking_api.members.application.dto.RoleWithPermissions;
import com.edu.parking_api.members.presentation.dto.ReplaceRolePermissionsRequest;
import com.edu.parking_api.members.presentation.dto.RoleResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/roles")
public class RoleController {

    private final ListRolesUseCase listRolesUseCase;
    private final ReplaceRolePermissionsUseCase replaceRolePermissionsUseCase;

    public RoleController(
            ListRolesUseCase listRolesUseCase,
            ReplaceRolePermissionsUseCase replaceRolePermissionsUseCase) {
        this.listRolesUseCase = listRolesUseCase;
        this.replaceRolePermissionsUseCase = replaceRolePermissionsUseCase;
    }

    @GetMapping
    public ResponseEntity<List<RoleResponse>> list() {
        List<RoleResponse> roles = listRolesUseCase.execute().stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(roles);
    }

    // Reemplaza los permisos del rol en todas las empresas; solo para el owner de la plataforma.
    @PutMapping("/{roleId}/permissions")
    public ResponseEntity<RoleResponse> replacePermissions(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID roleId,
            @Valid @RequestBody ReplaceRolePermissionsRequest request) {
        RoleWithPermissions updated = replaceRolePermissionsUseCase.execute(
                actor.id(), roleId, request.getPermissions());
        return ResponseEntity.ok(toResponse(updated));
    }

    private RoleResponse toResponse(RoleWithPermissions item) {
        return new RoleResponse(
                item.role().id(),
                item.role().name(),
                item.role().description(),
                item.role().privileged(),
                item.permissions());
    }
}
