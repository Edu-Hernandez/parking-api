package com.edu.parking_api.members.application;

import com.edu.parking_api.auth.application.RefreshTokenService;
import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.auth.domain.model.RefreshTokenRevokeReason;
import com.edu.parking_api.members.application.dto.ResetMemberPasswordCommand;
import com.edu.parking_api.members.domain.exception.MemberNotFoundException;
import com.edu.parking_api.members.domain.model.CompanyMember;
import com.edu.parking_api.members.domain.model.MemberPermissions;
import com.edu.parking_api.members.domain.model.Role;
import com.edu.parking_api.members.domain.repository.CompanyMemberRepository;
import com.edu.parking_api.members.domain.repository.RoleRepository;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.support.InMemoryRefreshTokenRepository;
import com.edu.parking_api.users.domain.model.User;
import com.edu.parking_api.users.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResetMemberPasswordUseCaseTest {

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID targetUserId = UUID.randomUUID();
    private final Role employee = new Role(UUID.randomUUID(), "EMPLOYEE", "Empleado", false);
    private final Role owner = new Role(UUID.randomUUID(), "OWNER", "Propietario", true);

    private CompanyPermissionGuard permissionGuard;
    private CompanyMemberRepository memberRepository;
    private RoleRepository roleRepository;
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private RefreshTokenService refreshTokenService;
    private InMemoryRefreshTokenRepository refreshRepository;
    private ResetMemberPasswordUseCase useCase;

    @BeforeEach
    void setUp() {
        permissionGuard = mock(CompanyPermissionGuard.class);
        memberRepository = mock(CompanyMemberRepository.class);
        roleRepository = mock(RoleRepository.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        refreshRepository = new InMemoryRefreshTokenRepository();
        refreshTokenService = new RefreshTokenService(refreshRepository, 14);

        useCase = new ResetMemberPasswordUseCase(
                permissionGuard,
                new RoleResolver(roleRepository),
                memberRepository,
                userRepository,
                passwordEncoder,
                refreshTokenService);

        CompanyMember member = CompanyMember.add(companyId, targetUserId, employee.id());
        when(memberRepository.findByCompanyIdAndUserId(companyId, targetUserId)).thenReturn(Optional.of(member));
        when(roleRepository.findById(employee.id())).thenReturn(Optional.of(employee));
        when(userRepository.findById(any())).thenReturn(Optional.of(Fixtures.user(targetUserId, true, false)));
        when(passwordEncoder.encode("nueva-456")).thenReturn("new-hash");
    }

    @Test
    void storesTheNewPasswordHashAndSavesTheUser() {
        useCase.execute(actorId, new ResetMemberPasswordCommand(companyId, targetUserId, "nueva-456"));

        verify(userRepository).save(argThat(user -> "new-hash".equals(user.getPasswordHash())));
    }

    @Test
    void closesTheActiveSessionsOfTheMember() {
        String session = refreshTokenService.issue(targetUserId);

        useCase.execute(actorId, new ResetMemberPasswordCommand(companyId, targetUserId, "nueva-456"));

        assertTrue(refreshTokenService.find(session).orElseThrow().isRevoked());
        assertEquals(RefreshTokenRevokeReason.PASSWORD_CHANGED,
                refreshTokenService.find(session).orElseThrow().getRevokeReason());
    }

    @Test
    void invalidatesTheAccessTokensOfTheMember() {
        useCase.execute(actorId, new ResetMemberPasswordCommand(companyId, targetUserId, "nueva-456"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals(1, saved.getValue().getTokenVersion());
    }

    @Test
    void requiresTheResetPasswordPermissionInThatCompany() {
        doThrow(new PermissionDeniedException())
                .when(permissionGuard).require(actorId, companyId, MemberPermissions.RESET_PASSWORD);

        assertThrows(PermissionDeniedException.class,
                () -> useCase.execute(actorId, new ResetMemberPasswordCommand(companyId, targetUserId, "nueva-456")));
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void cannotResetYourOwnPassword() {
        doThrow(new PermissionDeniedException("No puedes modificar tu propia membresía"))
                .when(permissionGuard).requireNotSelf(actorId, actorId);

        assertThrows(PermissionDeniedException.class,
                () -> useCase.execute(actorId, new ResetMemberPasswordCommand(companyId, actorId, "nueva-456")));
        verifyNoInteractions(userRepository);
    }

    @Test
    void resettingAPrivilegedMemberRequiresManagePrivileged() {
        CompanyMember privileged = CompanyMember.add(companyId, targetUserId, owner.id());
        when(memberRepository.findByCompanyIdAndUserId(companyId, targetUserId)).thenReturn(Optional.of(privileged));
        when(roleRepository.findById(owner.id())).thenReturn(Optional.of(owner));
        doThrow(new PermissionDeniedException())
                .when(permissionGuard).requireCanManageRole(actorId, companyId, owner);

        assertThrows(PermissionDeniedException.class,
                () -> useCase.execute(actorId, new ResetMemberPasswordCommand(companyId, targetUserId, "nueva-456")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void failsWhenTheUserIsNotAMemberOfThatCompany() {
        when(memberRepository.findByCompanyIdAndUserId(companyId, targetUserId)).thenReturn(Optional.empty());

        assertThrows(MemberNotFoundException.class,
                () -> useCase.execute(actorId, new ResetMemberPasswordCommand(companyId, targetUserId, "nueva-456")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void executeRunsInsideATransaction() throws NoSuchMethodException {
        assertNotNull(ResetMemberPasswordUseCase.class
                .getMethod("execute", UUID.class, ResetMemberPasswordCommand.class)
                .getAnnotation(Transactional.class));
    }
}
