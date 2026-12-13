package com.edu.parking_api.parkings.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.domain.model.ParkingLayout;
import com.edu.parking_api.parkings.domain.model.ParkingPermissions;
import com.edu.parking_api.parkings.domain.repository.ParkingLayoutRepository;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Guarda o reemplaza el plano gráfico de un estacionamiento. Valida la versión del esquema y que
 * todo {@code spaceId} referenciado pertenezca a ese estacionamiento y no se repita en dos elementos.
 */
@Service
public class SaveParkingLayoutUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceRepository spaceRepository;
    private final ParkingLayoutRepository layoutRepository;
    private final ObjectMapper objectMapper;

    public SaveParkingLayoutUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingSpaceRepository spaceRepository,
            ParkingLayoutRepository layoutRepository,
            ObjectMapper objectMapper) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.spaceRepository = spaceRepository;
        this.layoutRepository = layoutRepository;
        this.objectMapper = objectMapper;
    }

    public ParkingLayout execute(UUID actorId, UUID companyId, UUID parkingId, JsonNode layout) {
        permissionGuard.require(actorId, companyId, ParkingPermissions.UPDATE);
        companyLookup.requireActive(companyId);
        parkingLookup.get(parkingId, companyId);

        if (layout == null || !layout.isObject()) {
            throw new InvalidInputException("El plano debe ser un objeto JSON válido");
        }
        int schemaVersion = layout.path("schemaVersion").asInt(-1);
        if (schemaVersion != ParkingLayout.CURRENT_SCHEMA_VERSION) {
            throw new InvalidInputException(
                    "Versión de plano no soportada: se esperaba " + ParkingLayout.CURRENT_SCHEMA_VERSION);
        }
        JsonNode elements = layout.get("elements");
        if (elements == null || !elements.isArray()) {
            throw new InvalidInputException("El plano debe incluir una lista de elementos");
        }

        Set<UUID> referencedSpaceIds = extractAndValidateSpaceIds(elements);
        if (!referencedSpaceIds.isEmpty()) {
            Set<UUID> validSpaceIds = new HashSet<>();
            for (ParkingSpace space : spaceRepository.findAllByParkingId(parkingId, null, null)) {
                validSpaceIds.add(space.getId());
            }
            for (UUID spaceId : referencedSpaceIds) {
                if (!validSpaceIds.contains(spaceId)) {
                    throw new InvalidInputException(
                            "El espacio " + spaceId + " no pertenece a este estacionamiento");
                }
            }
        }

        String json = objectMapper.writeValueAsString(layout);
        return layoutRepository.save(new ParkingLayout(parkingId, schemaVersion, json, null));
    }

    private static Set<UUID> extractAndValidateSpaceIds(JsonNode elements) {
        Set<UUID> seen = new HashSet<>();
        for (JsonNode element : elements) {
            if (!"parking-space".equals(element.path("kind").asString(""))) {
                continue;
            }
            JsonNode spaceIdNode = element.get("spaceId");
            if (spaceIdNode == null || spaceIdNode.isNull()) {
                continue;
            }
            if (!spaceIdNode.isString()) {
                throw new InvalidInputException("El spaceId de un espacio debe ser un UUID válido");
            }
            UUID spaceId;
            try {
                spaceId = UUID.fromString(spaceIdNode.asString());
            } catch (IllegalArgumentException ex) {
                throw new InvalidInputException("El spaceId '" + spaceIdNode.asString() + "' no es un UUID válido");
            }
            if (!seen.add(spaceId)) {
                throw new InvalidInputException(
                        "El espacio " + spaceId + " está enlazado a más de una cochera en el plano");
            }
        }
        return seen;
    }
}
