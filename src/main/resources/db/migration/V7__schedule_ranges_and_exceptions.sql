-- =====================================================
-- V7: Horarios con varios tramos por día y excepciones por fecha
--
-- Convención de day_of_week: ISO, 1 = lunes ... 7 = domingo.
--
-- Un tramo (opening_time, closing_time, closes_next_day) abre en
-- opening_time y cierra en closing_time:
--   closes_next_day = FALSE: opening_time < closing_time (mismo día).
--   closes_next_day = TRUE:  closing_time <= opening_time; el cierre cae
--     al día siguiente. 22:00 -> 04:00 es nocturno y 00:00 -> 00:00
--     equivale a 24 horas.
-- Un tramo pertenece al día en que abre.
-- is_closed marca un día cerrado explícitamente (horas en NULL).
--
-- Lo que la base no puede expresar (tramos que no se solapan y día
-- cerrado sin otros tramos) lo valida el dominio.
-- =====================================================

-- Varios tramos por día: el UNIQUE (parking_id, day_of_week) de V1 sobra.
ALTER TABLE parking_schedules
DROP CONSTRAINT parking_schedules_unique;

ALTER TABLE parking_schedules
DROP CONSTRAINT parking_schedules_hours_check;

ALTER TABLE parking_schedules
ADD CONSTRAINT parking_schedules_hours_check
CHECK (
    (
        is_closed = TRUE
        AND opening_time IS NULL
        AND closing_time IS NULL
        AND closes_next_day = FALSE
    )
    OR
    (
        is_closed = FALSE
        AND opening_time IS NOT NULL
        AND closing_time IS NOT NULL
        AND (
            (closes_next_day = FALSE AND opening_time < closing_time)
            OR
            (closes_next_day = TRUE AND closing_time <= opening_time)
        )
    )
);

-- Un mismo tramo no se repite y un día cerrado se marca una sola vez.
CREATE UNIQUE INDEX parking_schedules_range_unique
ON parking_schedules (parking_id, day_of_week, opening_time)
WHERE is_closed = FALSE;

CREATE UNIQUE INDEX parking_schedules_closed_unique
ON parking_schedules (parking_id, day_of_week)
WHERE is_closed = TRUE;


-- =====================================================
-- PARKING SCHEDULE EXCEPTIONS
-- Feriados y cierres puntuales. Una fecha puede tener un cierre
-- (is_closed) o uno o varios tramos propios, que reemplazan a los
-- tramos que abren ese día en el horario semanal.
-- Mismo modelo de filas que parking_schedules; reason se repite en
-- las filas de una misma fecha porque el dominio las reemplaza juntas.
-- =====================================================

CREATE TABLE parking_schedule_exceptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parking_id UUID NOT NULL,
    exception_date DATE NOT NULL,
    reason VARCHAR(255),
    opening_time TIME,
    closing_time TIME,
    closes_next_day BOOLEAN NOT NULL DEFAULT FALSE,
    is_closed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT parking_schedule_exceptions_parking_fk
        FOREIGN KEY (parking_id)
        REFERENCES parkings(id),

    CONSTRAINT parking_schedule_exceptions_hours_check
        CHECK (
            (
                is_closed = TRUE
                AND opening_time IS NULL
                AND closing_time IS NULL
                AND closes_next_day = FALSE
            )
            OR
            (
                is_closed = FALSE
                AND opening_time IS NOT NULL
                AND closing_time IS NOT NULL
                AND (
                    (closes_next_day = FALSE AND opening_time < closing_time)
                    OR
                    (closes_next_day = TRUE AND closing_time <= opening_time)
                )
            )
        )
);

CREATE UNIQUE INDEX parking_schedule_exceptions_range_unique
ON parking_schedule_exceptions (parking_id, exception_date, opening_time)
WHERE is_closed = FALSE;

CREATE UNIQUE INDEX parking_schedule_exceptions_closed_unique
ON parking_schedule_exceptions (parking_id, exception_date)
WHERE is_closed = TRUE;

CREATE INDEX parking_schedule_exceptions_date_idx
ON parking_schedule_exceptions (parking_id, exception_date);
