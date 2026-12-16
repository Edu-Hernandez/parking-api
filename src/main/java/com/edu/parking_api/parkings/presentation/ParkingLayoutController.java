package com.edu.parking_api.parkings.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.parkings.application.GetParkingLayoutUseCase;
import com.edu.parking_api.parkings.application.SaveParkingLayoutUseCase;
import com.edu.parking_api.parkings.domain.model.ParkingLayout;
import com.edu.parking_api.parkings.presentation.dto.ParkingLayoutResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@RestController
@RequestMapping("/companies/{companyId}/parkings/{parkingId}/layout")
public class ParkingLayoutController {

    private final GetParkingLayoutUseCase getParkingLayoutUseCase;
    private final SaveParkingLayoutUseCase saveParkingLayoutUseCase;
    private final ObjectMapper objectMapper;

    public ParkingLayoutController(
            GetParkingLayoutUseCase getParkingLayoutUseCase,
            SaveParkingLayoutUseCase saveParkingLayoutUseCase,
            ObjectMapper objectMapper) {
        this.getParkingLayoutUseCase = getParkingLayoutUseCase;
        this.saveParkingLayoutUseCase = saveParkingLayoutUseCase;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public ResponseEntity<ParkingLayoutResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId) {
        ParkingLayout layout = getParkingLayoutUseCase.execute(actor.id(), companyId, parkingId);
        return ResponseEntity.ok(toResponse(layout));
    }

    @PutMapping
    public ResponseEntity<ParkingLayoutResponse> save(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @RequestBody JsonNode layout) {
        ParkingLayout saved = saveParkingLayoutUseCase.execute(actor.id(), companyId, parkingId, layout);
        return ResponseEntity.ok(toResponse(saved));
    }

    private ParkingLayoutResponse toResponse(ParkingLayout layout) {
        JsonNode node = objectMapper.readTree(layout.layoutJson());
        return new ParkingLayoutResponse(
                layout.parkingId(),
                layout.schemaVersion(),
                node,
                layout.updatedAt()
        );
    }
}
