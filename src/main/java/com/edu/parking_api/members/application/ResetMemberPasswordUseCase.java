package com.edu.parking_api.members.application;

import com.edu.parking_api.auth.application.RefreshTokenService;
import com.edu.parking_api.auth.domain.model.RefreshTokenRevokeReason;
import com.edu.parking_api.members.application.dto.ResetMemberPasswordCommand;
import com.edu.parking_api.members.domain.exception.MemberNotFoundException;
import com.edu.parking_api.members.domain.model.CompanyMember;
import com.edu.parking_api.members.domain.model.MemberPermissions;
import com.edu.parking_api.members.domain.model.Role;
import com.edu.parking_api.members.domain.repository.CompanyMemberRepository;
import com.edu.parking_api.users.domain.exception.UserNotFoundException;
import com.edu.parking_api.users.domain.model.User;
import com.edu.parking_api.users.domain.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Restablece la contraseña de un integrante de la empresa y cierra sus sesiones activas.
 * Requiere MEMBERS_RESET_PASSWORD; sobre un rol privilegiado exige además MEMBERS_MANAGE_PRIVILEGED.
 */
@Service
public class ResetMemberPasswordUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final RoleResolver roleResolver;
    private final CompanyMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    public ResetMemberPasswordUseCase(
            CompanyPermissionGuard permissionGuard,
            RoleResolver roleResolver,
            CompanyMemberRepository memberRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService) {
        this.permissionGuard = permissionGuard;
        this.roleResolver = roleResolver;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public void execute(UUID actorId, ResetMemberPasswordCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, MemberPermissions.RESET_PASSWORD);
        permissionGuard.requireNotSelf(actorId, command.userId());

        CompanyMember member = memberRepository.findByCompanyIdAndUserId(companyId, command.userId())
                .orElseThrow(MemberNotFoundException::new);

        Role currentRole = roleResolver.byId(member.getRoleId());
        permissionGuard.requireCanManageRole(actorId, companyId, currentRole);

        User user = userRepository.findById(member.getUserId())
                .orElseThrow(UserNotFoundException::new);

        user.changePassword(passwordEncoder.encode(command.newPassword()));
        // Invalida los access tokens vigentes del integrante (ver ChangePasswordUseCase).
        user.invalidateSessions();
        userRepository.save(user);

        // Cierra sesiones activas del integrante para forzar el ingreso con la nueva clave.
        refreshTokenService.revokeAllActive(user.getId(), RefreshTokenRevokeReason.PASSWORD_CHANGED);
    }
}
