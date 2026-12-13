package com.edu.parking_api.members.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Conjunto completo de permisos del rol. Una lista vacía deja al rol sin permisos.
 */
public class ReplaceRolePermissionsRequest {

    @NotNull(message = "La lista de permisos es obligatoria")
    private List<@NotBlank(message = "Los códigos de permiso no pueden estar vacíos") String> permissions;

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }
}
