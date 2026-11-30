package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.time.LocalTime;

/**
 * Un tramo de apertura: abre en {@code opening} y cierra en {@code closing} (intervalo cerrado-abierto).
 * <ul>
 *   <li>{@code closesNextDay = false}: el cierre es el mismo día, así que {@code opening < closing}.</li>
 *   <li>{@code closesNextDay = true}: el cierre cae al día siguiente, así que {@code closing <= opening}.
 *       22:00 a 04:00 es un tramo nocturno y 00:00 a 00:00 equivale a 24 horas.</li>
 * </ul>
 * Las horas tienen precisión de minutos. Un tramo pertenece al día en que abre.
 */
public record ScheduleRange(LocalTime opening, LocalTime closing, boolean closesNextDay) {

    public static final int MINUTES_PER_DAY = 24 * 60;

    public ScheduleRange {
        if (opening == null || closing == null) {
            throw new InvalidInputException("La hora de apertura y la de cierre son obligatorias");
        }
        if (opening.getSecond() != 0 || opening.getNano() != 0
                || closing.getSecond() != 0 || closing.getNano() != 0) {
            throw new InvalidInputException("Las horas deben tener precisión de minutos (HH:mm)");
        }
        if (closesNextDay) {
            if (closing.isAfter(opening)) {
                throw new InvalidInputException(
                        "Un tramo que cierra al día siguiente debe cerrar a una hora igual o anterior a la de apertura ("
                                + describe(opening, closing, true) + ")");
            }
        } else if (!opening.isBefore(closing)) {
            throw new InvalidInputException(
                    "La hora de cierre debe ser posterior a la de apertura; si cierra al día siguiente, márcalo ("
                            + describe(opening, closing, false) + ")");
        }
    }

    // No usa toString(): en el constructor compacto los campos aún no están asignados.
    private static String describe(LocalTime opening, LocalTime closing, boolean closesNextDay) {
        return opening + "-" + closing + (closesNextDay ? " (+1 día)" : "");
    }

    /** Minuto del día en que abre, de 0 a 1439. */
    public int openingMinute() {
        return opening.toSecondOfDay() / 60;
    }

    /** Duración del tramo en minutos, de 1 a 1440. */
    public int durationMinutes() {
        int minutes = (closing.toSecondOfDay() - opening.toSecondOfDay()) / 60;
        return closesNextDay ? minutes + MINUTES_PER_DAY : minutes;
    }

    /** Dos intervalos cerrado-abierto se solapan si se pisan; que solo se toquen no cuenta. */
    public static boolean overlap(int startA, int endA, int startB, int endB) {
        return startA < endB && startB < endA;
    }

    @Override
    public String toString() {
        return describe(opening, closing, closesNextDay);
    }
}
