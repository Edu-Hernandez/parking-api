package com.edu.parking_api.spaces.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.common.PageResponse;
import com.edu.parking_api.spaces.application.ChangeSpaceStatusUseCase;
import com.edu.parking_api.spaces.application.CreateSpaceUseCase;
import com.edu.parking_api.spaces.application.CreateSpacesBatchUseCase;
import com.edu.parking_api.spaces.application.GetSpaceUseCase;
import com.edu.parking_api.spaces.application.ListSpacesUseCase;
import com.edu.parking_api.spaces.application.UpdateSpaceUseCase;
import com.edu.parking_api.spaces.application.dto.ChangeSpaceStatusCommand;
import com.edu.parking_api.spaces.application.dto.CreateSpaceCommand;
import com.edu.parking_api.spaces.application.dto.CreateSpacesBatchCommand;
import com.edu.parking_api.spaces.application.dto.UpdateSpaceCommand;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.presentation.dto.ChangeSpaceStatusRequest;
import com.edu.parking_api.spaces.presentation.dto.CreateSpaceRequest;
import com.edu.parking_api.spaces.presentation.dto.CreateSpacesBatchRequest;
import com.edu.parking_api.spaces.presentation.dto.ParkingSpaceResponse;
import com.edu.parking_api.spaces.presentation.dto.UpdateSpaceRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/companies/{companyId}/parkings/{parkingId}/spaces")
public class ParkingSpaceController {

    private final CreateSpaceUseCase createSpaceUseCase;
    private final CreateSpacesBatchUseCase createSpacesBatchUseCase;
    private final GetSpaceUseCase getSpaceUseCase;
    private final ListSpacesUseCase listSpacesUseCase;
    private final UpdateSpaceUseCase updateSpaceUseCase;
    private final ChangeSpaceStatusUseCase changeSpaceStatusUseCase;

    public ParkingSpaceController(
            CreateSpaceUseCase createSpaceUseCase,
            CreateSpacesBatchUseCase createSpacesBatchUseCase,
            GetSpaceUseCase getSpaceUseCase,
            ListSpacesUseCase listSpacesUseCase,
            UpdateSpaceUseCase updateSpaceUseCase,
            ChangeSpaceStatusUseCase changeSpaceStatusUseCase) {
        this.createSpaceUseCase = createSpaceUseCase;
        this.createSpacesBatchUseCase = createSpacesBatchUseCase;
        this.getSpaceUseCase = getSpaceUseCase;
        this.listSpacesUseCase = listSpacesUseCase;
        this.updateSpaceUseCase = updateSpaceUseCase;
        this.changeSpaceStatusUseCase = changeSpaceStatusUseCase;
    }

    @PostMapping
    public ResponseEntity<ParkingSpaceResponse> create(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @Valid @RequestBody CreateSpaceRequest request) {
        ParkingSpace space = createSpaceUseCase.execute(actor.id(), new CreateSpaceCommand(
                companyId,
                parkingId,
                request.getCode(),
                request.getDescription(),
                request.getSpaceType(),
                request.getHourlyRate(),
                request.getDailyRate()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(space));
    }

    @PostMapping("/batch")
    public ResponseEntity<List<ParkingSpaceResponse>> createBatch(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @Valid @RequestBody CreateSpacesBatchRequest request) {
        List<CreateSpacesBatchCommand.SpaceItem> items = request.getSpaces().stream()
                .map(item -> new CreateSpacesBatchCommand.SpaceItem(
                        item.getCode(),
                        item.getDescription(),
                        item.getSpaceType(),
                        item.getHourlyRate(),
                        item.getDailyRate()
                ))
                .toList();
        List<ParkingSpace> created = createSpacesBatchUseCase.execute(
                actor.id(),
                new CreateSpacesBatchCommand(companyId, parkingId, items)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(created.stream().map(this::toResponse).toList());
    }

    @GetMapping
    public ResponseEntity<PageResponse<ParkingSpaceResponse>> list(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @RequestParam(required = false) SpaceStatus status,
            @RequestParam(required = false) SpaceType spaceType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<ParkingSpaceResponse> response = PageResponse.from(
                listSpacesUseCase.execute(actor.id(), companyId, parkingId, status, spaceType, page, size)
                        .map(this::toResponse)
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{spaceId}")
    public ResponseEntity<ParkingSpaceResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @PathVariable UUID spaceId) {
        return ResponseEntity.ok(toResponse(getSpaceUseCase.execute(actor.id(), companyId, parkingId, spaceId)));
    }

    @PutMapping("/{spaceId}")
    public ResponseEntity<ParkingSpaceResponse> update(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @PathVariable UUID spaceId,
            @Valid @RequestBody UpdateSpaceRequest request) {
        ParkingSpace space = updateSpaceUseCase.execute(actor.id(), new UpdateSpaceCommand(
                companyId,
                parkingId,
                spaceId,
                request.getCode(),
                request.getDescription(),
                request.getSpaceType(),
                request.getHourlyRate(),
                request.getDailyRate()
        ));
        return ResponseEntity.ok(toResponse(space));
    }

    @PatchMapping("/{spaceId}/status")
    public ResponseEntity<ParkingSpaceResponse> changeStatus(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @PathVariable UUID spaceId,
            @Valid @RequestBody ChangeSpaceStatusRequest request) {
        ParkingSpace space = changeSpaceStatusUseCase.execute(actor.id(), new ChangeSpaceStatusCommand(
                companyId,
                parkingId,
                spaceId,
                request.getStatus()
        ));
        return ResponseEntity.ok(toResponse(space));
    }

    private ParkingSpaceResponse toResponse(ParkingSpace space) {
        return new ParkingSpaceResponse(
                space.getId(),
                space.getParkingId(),
                space.getCode(),
                space.getDescription(),
                space.getSpaceType(),
                space.getHourlyRate(),
                space.getDailyRate(),
                space.getStatus(),
                space.getCreatedAt(),
                space.getUpdatedAt()
        );
    }
}
