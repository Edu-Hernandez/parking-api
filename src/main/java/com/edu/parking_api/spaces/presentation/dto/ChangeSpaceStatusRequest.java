package com.edu.parking_api.spaces.presentation.dto;

import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import jakarta.validation.constraints.NotNull;

public class ChangeSpaceStatusRequest {

    @NotNull(message = "El estado es obligatorio")
    private SpaceStatus status;

    public SpaceStatus getStatus() {
        return status;
    }

    public void setStatus(SpaceStatus status) {
        this.status = status;
    }
}
