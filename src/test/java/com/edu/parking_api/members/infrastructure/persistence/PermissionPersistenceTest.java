package com.edu.parking_api.members.infrastructure.persistence;

import com.edu.parking_api.members.domain.model.Permission;
import com.edu.parking_api.members.domain.repository.PermissionRepository;
import com.edu.parking_api.support.DbSeeder;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprueba contra PostgreSQL el catálogo de permisos y el reemplazo de los permisos de un rol.
 * Usa un rol propio de la prueba y todo se revierte al terminar.
 */
@SpringBootTest
@Transactional
class PermissionPersistenceTest {

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private EntityManager entityManager;

    private UUID roleId;

    @BeforeEach
    void setUp() {
        roleId = UUID.randomUUID();
        new DbSeeder(entityManager).execute(
                "INSERT INTO roles (id, name, description) VALUES (?1, ?2, 'Rol de prueba')",
                roleId, "TEST_" + roleId.toString().substring(0, 8));
    }

    @Test
    void theCatalogListsEveryPermissionOrderedByCode() {
        List<Permission> catalog = permissionRepository.findAll();

        List<String> codes = catalog.stream().map(permission -> permission.code()).toList();
        assertTrue(codes.contains("MEMBERS_VIEW"));
        assertEquals(codes.stream().sorted().toList(), codes);
        assertTrue(catalog.stream().allMatch(permission -> permission.id() != null));
    }

    @Test
    void replacingTheRolePermissionsKeepsOnlyTheNewOnes() {
        UUID view = idOf("PARKINGS_VIEW");
        UUID create = idOf("PARKINGS_CREATE");
        UUID spaces = idOf("SPACES_VIEW");

        permissionRepository.replaceForRole(roleId, List.of(view, create));
        assertEquals(List.of("PARKINGS_CREATE", "PARKINGS_VIEW"), codesOf(roleId));

        permissionRepository.replaceForRole(roleId, List.of(spaces, view));
        assertEquals(List.of("PARKINGS_VIEW", "SPACES_VIEW"), codesOf(roleId));
    }

    @Test
    void anEmptySetRemovesEveryPermissionOfTheRole() {
        permissionRepository.replaceForRole(roleId, List.of(idOf("PARKINGS_VIEW")));

        permissionRepository.replaceForRole(roleId, List.of());

        assertTrue(codesOf(roleId).isEmpty());
    }

    @Test
    void replacingOneRoleDoesNotTouchTheOthers() {
        UUID otherRole = UUID.randomUUID();
        new DbSeeder(entityManager).execute(
                "INSERT INTO roles (id, name, description) VALUES (?1, ?2, 'Otro')",
                otherRole, "TEST_" + otherRole.toString().substring(0, 8));
        permissionRepository.replaceForRole(otherRole, List.of(idOf("SPACES_VIEW")));

        permissionRepository.replaceForRole(roleId, List.of(idOf("PARKINGS_VIEW")));
        permissionRepository.replaceForRole(roleId, List.of());

        assertEquals(List.of("SPACES_VIEW"), codesOf(otherRole));
    }

    private UUID idOf(String code) {
        return permissionRepository.findAll().stream()
                .filter(permission -> permission.code().equals(code))
                .findFirst()
                .orElseThrow()
                .id();
    }

    private List<String> codesOf(UUID role) {
        Map<UUID, List<String>> byRole = permissionRepository.findCodesByRole();
        return byRole.getOrDefault(role, List.of());
    }
}
