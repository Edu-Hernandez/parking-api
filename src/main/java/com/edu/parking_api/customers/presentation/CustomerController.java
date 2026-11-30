package com.edu.parking_api.customers.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.common.PageResponse;
import com.edu.parking_api.customers.application.AddCustomerVehicleUseCase;
import com.edu.parking_api.customers.application.GetCustomerUseCase;
import com.edu.parking_api.customers.application.RegisterCustomerUseCase;
import com.edu.parking_api.customers.application.SearchCustomersUseCase;
import com.edu.parking_api.customers.application.UpdateCustomerUseCase;
import com.edu.parking_api.customers.application.dto.RegisterCustomerCommand;
import com.edu.parking_api.customers.application.dto.UpdateCustomerCommand;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.presentation.dto.CustomerRequest;
import com.edu.parking_api.customers.presentation.dto.CustomerResponse;
import com.edu.parking_api.customers.presentation.dto.RegisterCustomerRequest;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.presentation.dto.VehicleRequest;
import com.edu.parking_api.vehicles.presentation.dto.VehicleResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Clientes de mostrador de una empresa. Permisos CUSTOMERS_*: ADMIN todos; EMPLOYEE ver y crear.
 */
@RestController
@RequestMapping("/companies/{companyId}/customers")
public class CustomerController {

    private final RegisterCustomerUseCase registerCustomerUseCase;
    private final SearchCustomersUseCase searchCustomersUseCase;
    private final GetCustomerUseCase getCustomerUseCase;
    private final UpdateCustomerUseCase updateCustomerUseCase;
    private final AddCustomerVehicleUseCase addCustomerVehicleUseCase;

    public CustomerController(
            RegisterCustomerUseCase registerCustomerUseCase,
            SearchCustomersUseCase searchCustomersUseCase,
            GetCustomerUseCase getCustomerUseCase,
            UpdateCustomerUseCase updateCustomerUseCase,
            AddCustomerVehicleUseCase addCustomerVehicleUseCase) {
        this.registerCustomerUseCase = registerCustomerUseCase;
        this.searchCustomersUseCase = searchCustomersUseCase;
        this.getCustomerUseCase = getCustomerUseCase;
        this.updateCustomerUseCase = updateCustomerUseCase;
        this.addCustomerVehicleUseCase = addCustomerVehicleUseCase;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> register(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @Valid @RequestBody RegisterCustomerRequest request) {
        VehicleRequest vehicle = request.getVehicle();
        RegisterCustomerCommand command = new RegisterCustomerCommand(
                companyId,
                request.toData(),
                vehicle == null ? null : toCommand(vehicle)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CustomerResponse.from(registerCustomerUseCase.execute(actor.id(), command)));
    }

    /** Por placa, por documento (tipo DNI por defecto) o, sin filtros, el listado paginado. */
    @GetMapping
    public ResponseEntity<PageResponse<CustomerResponse>> search(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @RequestParam(required = false) DocumentType documentType,
            @RequestParam(required = false) String documentNumber,
            @RequestParam(required = false) String licensePlate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<CustomerResponse> response = PageResponse.from(
                searchCustomersUseCase
                        .execute(actor.id(), companyId, documentType, documentNumber, licensePlate, page, size)
                        .map(CustomerResponse::from)
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID customerId) {
        return ResponseEntity.ok(CustomerResponse.from(getCustomerUseCase.execute(actor.id(), companyId, customerId)));
    }

    @PutMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> update(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID customerId,
            @Valid @RequestBody CustomerRequest request) {
        return ResponseEntity.ok(CustomerResponse.from(updateCustomerUseCase.execute(
                actor.id(), new UpdateCustomerCommand(companyId, customerId, request.toData()))));
    }

    @PostMapping("/{customerId}/vehicles")
    public ResponseEntity<VehicleResponse> addVehicle(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID customerId,
            @Valid @RequestBody VehicleRequest request) {
        Vehicle vehicle = addCustomerVehicleUseCase.execute(actor.id(), companyId, customerId, toCommand(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(VehicleResponse.from(vehicle));
    }

    private static RegisterVehicleCommand toCommand(VehicleRequest request) {
        return new RegisterVehicleCommand(
                request.getLicensePlate(),
                request.getVehicleType(),
                request.getBrand(),
                request.getModel(),
                request.getColor()
        );
    }
}
