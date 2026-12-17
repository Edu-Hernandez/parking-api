package com.edu.parking_api.spaces.presentation.dto;

import com.edu.parking_api.spaces.application.CreateSpacesBatchUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class CreateSpacesBatchRequest {

    @NotEmpty(message = "Debe enviar al menos un espacio")
    @Size(max = CreateSpacesBatchUseCase.MAX_BATCH_SIZE,
            message = "No se pueden crear más de " + CreateSpacesBatchUseCase.MAX_BATCH_SIZE + " espacios a la vez")
    private List<@Valid CreateSpaceRequest> spaces;

    public List<CreateSpaceRequest> getSpaces() {
        return spaces;
    }

    public void setSpaces(List<CreateSpaceRequest> spaces) {
        this.spaces = spaces;
    }
}
