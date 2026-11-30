package com.edu.parking_api.schedules.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Excepción de una fecha: cierra el día ({@code closed = true}, sin tramos) o trae sus propios tramos.
 * La fecha sale de la ruta.
 */
public class PutScheduleExceptionRequest {

    private boolean closed;

    @Size(max = 255, message = "El motivo no puede tener más de 255 caracteres")
    private String reason;

    @Valid
    private List<RangeRequest> ranges = new ArrayList<>();

    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<RangeRequest> getRanges() {
        return ranges;
    }

    public void setRanges(List<RangeRequest> ranges) {
        this.ranges = ranges;
    }
}
