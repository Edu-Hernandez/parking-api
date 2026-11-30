package com.edu.parking_api.vehicles.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.vehicles.application.DeleteVehicleUseCase;
import com.edu.parking_api.vehicles.application.GetVehicleUseCase;
import com.edu.parking_api.vehicles.application.ListMyVehiclesUseCase;
import com.edu.parking_api.vehicles.application.RegisterVehicleUseCase;
import com.edu.parking_api.vehicles.application.UpdateVehicleUseCase;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.application.dto.UpdateVehicleCommand;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.presentation.dto.VehicleRequest;
import com.edu.parking_api.vehicles.presentation.dto.VehicleResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Vehículos del usuario autenticado. No hay permisos por empresa: cada usuario solo ve y
 * modifica los suyos, y uno ajeno responde 404 como si no existiera.
 */
@RestController
@RequestMapping("/vehicles")
public class VehicleController {

    private final RegisterVehicleUseCase registerVehicleUseCase;
    private final GetVehicleUseCase getVehicleUseCase;
    private final ListMyVehiclesUseCase listMyVehiclesUseCase;
    private final UpdateVehicleUseCase updateVehicleUseCase;
    private final DeleteVehicleUseCase deleteVehicleUseCase;

    public VehicleController(
            RegisterVehicleUseCase registerVehicleUseCase,
            GetVehicleUseCase getVehicleUseCase,
            ListMyVehiclesUseCase listMyVehiclesUseCase,
            UpdateVehicleUseCase updateVehicleUseCase,
            DeleteVehicleUseCase deleteVehicleUseCase) {
        this.registerVehicleUseCase = registerVehicleUseCase;
        this.getVehicleUseCase = getVehicleUseCase;
        this.listMyVehiclesUseCase = listMyVehiclesUseCase;
        this.updateVehicleUseCase = updateVehicleUseCase;
        this.deleteVehicleUseCase = deleteVehicleUseCase;
    }

    @PostMapping
    public ResponseEntity<VehicleResponse> register(
            @CurrentUser AuthenticatedUser actor,
            @Valid @RequestBody VehicleRequest request) {
        Vehicle vehicle = registerVehicleUseCase.execute(actor.id(), new RegisterVehicleCommand(
                request.getLicensePlate(),
                request.getVehicleType(),
                request.getBrand(),
                request.getModel(),
                request.getColor()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(vehicle));
    }

    @GetMapping
    public ResponseEntity<List<VehicleResponse>> list(@CurrentUser AuthenticatedUser actor) {
        return ResponseEntity.ok(listMyVehiclesUseCase.execute(actor.id()).stream().map(this::toResponse).toList());
    }

    @GetMapping("/{vehicleId}")
    public ResponseEntity<VehicleResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID vehicleId) {
        return ResponseEntity.ok(toResponse(getVehicleUseCase.execute(actor.id(), vehicleId)));
    }

    @PutMapping("/{vehicleId}")
    public ResponseEntity<VehicleResponse> update(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID vehicleId,
            @Valid @RequestBody VehicleRequest request) {
        Vehicle vehicle = updateVehicleUseCase.execute(actor.id(), new UpdateVehicleCommand(
                vehicleId,
                request.getLicensePlate(),
                request.getVehicleType(),
                request.getBrand(),
                request.getModel(),
                request.getColor()
        ));
        return ResponseEntity.ok(toResponse(vehicle));
    }

    @DeleteMapping("/{vehicleId}")
    public ResponseEntity<Void> delete(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID vehicleId) {
        deleteVehicleUseCase.execute(actor.id(), vehicleId);
        return ResponseEntity.noContent().build();
    }

    private VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getLicensePlate(),
                vehicle.getVehicleType(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getColor(),
                vehicle.getCreatedAt()
        );
    }
}
