package com.edu.parking_api.schedules.application.dto;

import java.util.List;
import java.util.UUID;

public record ReplaceWeeklyScheduleCommand(
        UUID companyId,
        UUID parkingId,
        List<DayInput> days
) {}
