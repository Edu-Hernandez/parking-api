package com.edu.parking_api.members.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.members.application.ListPermissionsUseCase;
import com.edu.parking_api.members.presentation.dto.PermissionResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/permissions")
public class PermissionController {

    private final ListPermissionsUseCase listPermissionsUseCase;

    public PermissionController(ListPermissionsUseCase listPermissionsUseCase) {
        this.listPermissionsUseCase = listPermissionsUseCase;
    }

    // Catálogo de permisos asignables a un rol, solo para el owner de la plataforma.
    @GetMapping
    public ResponseEntity<List<PermissionResponse>> list(@CurrentUser AuthenticatedUser actor) {
        List<PermissionResponse> permissions = listPermissionsUseCase.execute(actor.id()).stream()
                .map(permission -> new PermissionResponse(
                        permission.id(),
                        permission.code(),
                        permission.description()))
                .toList();
        return ResponseEntity.ok(permissions);
    }
}
