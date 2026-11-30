package com.edu.parking_api.schedules.application.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PutScheduleExceptionCommand(
        UUID companyId,
        UUID parkingId,
        LocalDate date,
        boolean closed,
        String reason,
        List<RangeInput> ranges
) {}
