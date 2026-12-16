package com.edu.parking_api.members.application;

import com.edu.parking_api.auth.application.PlatformOwnerGuard;
import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.dto.RoleWithPermissions;
import com.edu.parking_api.members.domain.exception.RoleIdNotFoundException;
import com.edu.parking_api.members.domain.model.Permission;
import com.edu.parking_api.members.domain.model.Role;
import com.edu.parking_api.members.domain.repository.PermissionRepository;
import com.edu.parking_api.members.domain.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReplaceRolePermissionsUseCaseTest {

    private final UUID actorId = UUID.randomUUID();
    private final Role admin = new Role(UUID.randomUUID(), "ADMIN", "Administrador", false);
    private final Permission view = new Permission(UUID.randomUUID(), "PARKINGS_VIEW", "Consultar");
    private final Permission create = new Permission(UUID.randomUUID(), "PARKINGS_CREATE", "Crear");

    private PlatformOwnerGuard platformOwnerGuard;
    private RoleRepository roleRepository;
    private PermissionRepository permissionRepository;
    private ReplaceRolePermissionsUseCase useCase;

    @BeforeEach
    void setUp() {
        platformOwnerGuard = mock(PlatformOwnerGuard.class);
        roleRepository = mock(RoleRepository.class);
        permissionRepository = mock(PermissionRepository.class);
        useCase = new ReplaceRolePermissionsUseCase(platformOwnerGuard, roleRepository, permissionRepository);

        when(roleRepository.findById(admin.id())).thenReturn(Optional.of(admin));
        when(permissionRepository.findAll()).thenReturn(List.of(create, view));
    }

    @Test
    void replacesThePermissionsOfTheRoleAndReturnsThemSorted() {
        RoleWithPermissions result = useCase.execute(actorId, admin.id(), List.of("parkings_view", " PARKINGS_CREATE ", "PARKINGS_VIEW"));

        assertEquals(admin, result.role());
        assertEquals(List.of("PARKINGS_CREATE", "PARKINGS_VIEW"), result.permissions());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<UUID>> ids = ArgumentCaptor.forClass(Collection.class);
        verify(permissionRepository).replaceForRole(eq(admin.id()), ids.capture());
        assertEquals(2, ids.getValue().size());
        assertTrue(ids.getValue().containsAll(List.of(view.id(), create.id())));
    }

    @Test
    void anEmptyListLeavesTheRoleWithoutPermissions() {
        RoleWithPermissions result = useCase.execute(actorId, admin.id(), List.of());

        assertTrue(result.permissions().isEmpty());
        verify(permissionRepository).replaceForRole(admin.id(), List.of());
    }

    @Test
    void onlyThePlatformOwnerCanChangeRolePermissions() {
        doThrow(new PermissionDeniedException()).when(platformOwnerGuard).requirePlatformOwner(actorId);

        assertThrows(PermissionDeniedException.class,
                () -> useCase.execute(actorId, admin.id(), List.of("PARKINGS_VIEW")));
        verify(permissionRepository, never()).replaceForRole(any(), any());
    }

    @Test
    void failsWhenTheRoleDoesNotExist() {
        assertThrows(RoleIdNotFoundException.class,
                () -> useCase.execute(actorId, UUID.randomUUID(), List.of("PARKINGS_VIEW")));
        verify(permissionRepository, never()).replaceForRole(any(), any());
    }

    @Test
    void rejectsUnknownPermissionsWithoutChangingAnything() {
        InvalidInputException error = assertThrows(InvalidInputException.class,
                () -> useCase.execute(actorId, admin.id(), List.of("PARKINGS_VIEW", "NOPE", "GHOST")));

        assertTrue(error.getMessage().contains("NOPE"));
        assertTrue(error.getMessage().contains("GHOST"));
        verify(permissionRepository, never()).replaceForRole(any(), any());
    }

    // La atomicidad (borrar y volver a insertar) la garantiza Spring con @Transactional.
    @Test
    void executeRunsInsideATransaction() throws NoSuchMethodException {
        assertNotNull(ReplaceRolePermissionsUseCase.class
                .getMethod("execute", UUID.class, UUID.class, Collection.class)
                .getAnnotation(Transactional.class));
    }
}
