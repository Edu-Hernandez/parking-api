package com.edu.parking_api.members.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.dto.CreateCompanyUserCommand;
import com.edu.parking_api.members.application.dto.MemberDetails;
import com.edu.parking_api.members.domain.model.CompanyMember;
import com.edu.parking_api.members.domain.model.MemberPermissions;
import com.edu.parking_api.members.domain.model.Role;
import com.edu.parking_api.members.domain.repository.CompanyMemberRepository;
import com.edu.parking_api.users.application.CreateUserUseCase;
import com.edu.parking_api.users.domain.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Registra una cuenta nueva y la asigna a la empresa, en una sola transacción: si falla la
 * membresía no queda un usuario huérfano. Lo puede hacer quien tenga {@code MEMBERS_ADD} en
 * esa empresa (el owner de plataforma siempre); un rol privilegiado exige además
 * {@code MEMBERS_MANAGE_PRIVILEGED}.
 */
@Service
public class CreateCompanyUserUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final RoleResolver roleResolver;
    private final CreateUserUseCase createUserUseCase;
    private final CompanyMemberRepository memberRepository;

    public CreateCompanyUserUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            RoleResolver roleResolver,
            CreateUserUseCase createUserUseCase,
            CompanyMemberRepository memberRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.roleResolver = roleResolver;
        this.createUserUseCase = createUserUseCase;
        this.memberRepository = memberRepository;
    }

    @Transactional
    public MemberDetails execute(UUID actorId, CreateCompanyUserCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, MemberPermissions.ADD);
        companyLookup.requireActive(companyId);

        Role role = roleResolver.resolve(command.role());
        permissionGuard.requireCanManageRole(actorId, companyId, role);

        User user = createUserUseCase.execute(command.user());
        CompanyMember member = memberRepository.save(CompanyMember.add(companyId, user.getId(), role.id()));

        return MemberDetails.of(member, user, role);
    }
}
