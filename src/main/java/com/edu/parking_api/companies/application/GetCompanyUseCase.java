package com.edu.parking_api.companies.application;

import com.edu.parking_api.companies.domain.model.Company;
import com.edu.parking_api.companies.domain.model.CompanyPermissions;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Consulta una empresa. El owner de la plataforma puede con cualquiera; el resto, solo con la
 * suya y si su rol incluye {@code COMPANY_VIEW}.
 */
@Service
public class GetCompanyUseCase {

    private final CompanyLookup companyLookup;
    private final CompanyPermissionGuard permissionGuard;

    public GetCompanyUseCase(CompanyLookup companyLookup, CompanyPermissionGuard permissionGuard) {
        this.companyLookup = companyLookup;
        this.permissionGuard = permissionGuard;
    }

    public Company execute(UUID actorId, UUID companyId) {
        permissionGuard.require(actorId, companyId, CompanyPermissions.VIEW);

        return companyLookup.get(companyId);
    }
}
