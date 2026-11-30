package com.edu.parking_api.reservations.presentation;

import com.edu.parking_api.reservations.application.CheckAvailabilityUseCase;
import com.edu.parking_api.reservations.application.dto.AvailabilityResult;
import com.edu.parking_api.reservations.presentation.dto.AvailabilityResponse;
import com.edu.parking_api.reservations.presentation.dto.AvailabilityResponse.AvailableSpaceResponse;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Disponibilidad de cara al cliente: la puede consultar cualquier usuario autenticado, sin pertenecer
 * a la empresa del estacionamiento.
 */
@RestController
@RequestMapping("/parkings/{parkingId}/availability")
public class AvailabilityController {

    private final CheckAvailabilityUseCase checkAvailabilityUseCase;

    public AvailabilityController(CheckAvailabilityUseCase checkAvailabilityUseCase) {
        this.checkAvailabilityUseCase = checkAvailabilityUseCase;
    }

    @GetMapping
    public ResponseEntity<AvailabilityResponse> check(
            @PathVariable UUID parkingId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) SpaceType spaceType) {
        AvailabilityResult result =
                checkAvailabilityUseCase.execute(parkingId, spaceType, from.toInstant(), to.toInstant());
        return ResponseEntity.ok(new AvailabilityResponse(
                result.parkingId(),
                result.from(),
                result.to(),
                result.operating(),
                result.reason(),
                result.timezone(),
                result.spaces().stream()
                        .map(space -> new AvailableSpaceResponse(
                                space.getId(),
                                space.getCode(),
                                space.getDescription(),
                                space.getSpaceType(),
                                space.getHourlyRate(),
                                space.getDailyRate()))
                        .toList()
        ));
    }
}
