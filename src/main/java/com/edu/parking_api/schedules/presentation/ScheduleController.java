package com.edu.parking_api.schedules.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.schedules.application.CheckOperatingUseCase;
import com.edu.parking_api.schedules.application.DeleteScheduleExceptionUseCase;
import com.edu.parking_api.schedules.application.GetWeeklyScheduleUseCase;
import com.edu.parking_api.schedules.application.ListScheduleExceptionsUseCase;
import com.edu.parking_api.schedules.application.PutScheduleExceptionUseCase;
import com.edu.parking_api.schedules.application.ReplaceWeeklyScheduleUseCase;
import com.edu.parking_api.schedules.application.dto.DayInput;
import com.edu.parking_api.schedules.application.dto.OperatingCheck;
import com.edu.parking_api.schedules.application.dto.PutScheduleExceptionCommand;
import com.edu.parking_api.schedules.application.dto.RangeInput;
import com.edu.parking_api.schedules.application.dto.ReplaceWeeklyScheduleCommand;
import com.edu.parking_api.schedules.domain.model.DaySchedule;
import com.edu.parking_api.schedules.domain.model.ScheduleException;
import com.edu.parking_api.schedules.domain.model.ScheduleRange;
import com.edu.parking_api.schedules.domain.model.WeeklySchedule;
import com.edu.parking_api.schedules.presentation.dto.PutScheduleExceptionRequest;
import com.edu.parking_api.schedules.presentation.dto.RangeRequest;
import com.edu.parking_api.schedules.presentation.dto.ReplaceWeeklyScheduleRequest;
import com.edu.parking_api.schedules.presentation.dto.ScheduleResponses.DayScheduleResponse;
import com.edu.parking_api.schedules.presentation.dto.ScheduleResponses.OperatingResponse;
import com.edu.parking_api.schedules.presentation.dto.ScheduleResponses.RangeResponse;
import com.edu.parking_api.schedules.presentation.dto.ScheduleResponses.ScheduleExceptionResponse;
import com.edu.parking_api.schedules.presentation.dto.ScheduleResponses.WeeklyScheduleResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/companies/{companyId}/parkings/{parkingId}/schedule")
public class ScheduleController {

    private final GetWeeklyScheduleUseCase getWeeklyScheduleUseCase;
    private final ReplaceWeeklyScheduleUseCase replaceWeeklyScheduleUseCase;
    private final ListScheduleExceptionsUseCase listScheduleExceptionsUseCase;
    private final PutScheduleExceptionUseCase putScheduleExceptionUseCase;
    private final DeleteScheduleExceptionUseCase deleteScheduleExceptionUseCase;
    private final CheckOperatingUseCase checkOperatingUseCase;

    public ScheduleController(
            GetWeeklyScheduleUseCase getWeeklyScheduleUseCase,
            ReplaceWeeklyScheduleUseCase replaceWeeklyScheduleUseCase,
            ListScheduleExceptionsUseCase listScheduleExceptionsUseCase,
            PutScheduleExceptionUseCase putScheduleExceptionUseCase,
            DeleteScheduleExceptionUseCase deleteScheduleExceptionUseCase,
            CheckOperatingUseCase checkOperatingUseCase) {
        this.getWeeklyScheduleUseCase = getWeeklyScheduleUseCase;
        this.replaceWeeklyScheduleUseCase = replaceWeeklyScheduleUseCase;
        this.listScheduleExceptionsUseCase = listScheduleExceptionsUseCase;
        this.putScheduleExceptionUseCase = putScheduleExceptionUseCase;
        this.deleteScheduleExceptionUseCase = deleteScheduleExceptionUseCase;
        this.checkOperatingUseCase = checkOperatingUseCase;
    }

    // ---- Horario semanal ----

    @GetMapping
    public ResponseEntity<WeeklyScheduleResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId) {
        return ResponseEntity.ok(toResponse(getWeeklyScheduleUseCase.execute(actor.id(), companyId, parkingId)));
    }

    @PutMapping
    public ResponseEntity<WeeklyScheduleResponse> replace(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @Valid @RequestBody ReplaceWeeklyScheduleRequest request) {
        List<DayInput> days = request.getDays().stream()
                .map(day -> new DayInput(day.getDayOfWeek(), day.isClosed(), toInputs(day.getRanges())))
                .toList();
        WeeklySchedule schedule = replaceWeeklyScheduleUseCase.execute(
                actor.id(), new ReplaceWeeklyScheduleCommand(companyId, parkingId, days));
        return ResponseEntity.ok(toResponse(schedule));
    }

    // ---- Excepciones por fecha ----

    @GetMapping("/exceptions")
    public ResponseEntity<List<ScheduleExceptionResponse>> listExceptions(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        List<ScheduleExceptionResponse> response = listScheduleExceptionsUseCase
                .execute(actor.id(), companyId, parkingId, from, to).stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/exceptions/{date}")
    public ResponseEntity<ScheduleExceptionResponse> putException(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Valid @RequestBody PutScheduleExceptionRequest request) {
        ScheduleException exception = putScheduleExceptionUseCase.execute(actor.id(), new PutScheduleExceptionCommand(
                companyId,
                parkingId,
                date,
                request.isClosed(),
                request.getReason(),
                toInputs(request.getRanges())
        ));
        return ResponseEntity.ok(toResponse(exception));
    }

    @DeleteMapping("/exceptions/{date}")
    public ResponseEntity<Void> deleteException(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        deleteScheduleExceptionUseCase.execute(actor.id(), companyId, parkingId, date);
        return ResponseEntity.noContent().build();
    }

    // ---- ¿Opera en este intervalo? ----

    // from y to llevan offset (por ejemplo 2026-12-24T08:00:00-05:00 o ...Z); un '+' en la URL va como %2B.
    @GetMapping("/operating")
    public ResponseEntity<OperatingResponse> operating(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        OperatingCheck check = checkOperatingUseCase.execute(
                actor.id(), companyId, parkingId, from.toInstant(), to.toInstant());
        return ResponseEntity.ok(new OperatingResponse(
                check.operating(), check.reason(), check.timezone(), from.toInstant(), to.toInstant()));
    }

    // ---- Conversiones ----

    private static List<RangeInput> toInputs(List<RangeRequest> ranges) {
        if (ranges == null) {
            return List.of();
        }
        return ranges.stream()
                .map(range -> new RangeInput(range.getOpensAt(), range.getClosesAt(), range.isClosesNextDay()))
                .toList();
    }

    private WeeklyScheduleResponse toResponse(WeeklySchedule schedule) {
        List<DayScheduleResponse> days = schedule.allDays().stream()
                .map(day -> new DayScheduleResponse(
                        day.day().getValue(), day.day(), day.closed(), toRangeResponses(day)))
                .toList();
        return new WeeklyScheduleResponse(schedule.isConfigured(), days);
    }

    private ScheduleExceptionResponse toResponse(ScheduleException exception) {
        return new ScheduleExceptionResponse(
                exception.date(), exception.reason(), exception.closed(), toRangeResponses(exception.ranges()));
    }

    private static List<RangeResponse> toRangeResponses(DaySchedule day) {
        return toRangeResponses(day.ranges());
    }

    private static List<RangeResponse> toRangeResponses(List<ScheduleRange> ranges) {
        return ranges.stream()
                .map(range -> new RangeResponse(
                        range.opening().toString(), range.closing().toString(), range.closesNextDay()))
                .toList();
    }
}
