-- Agrega la modalidad de cobro OVERNIGHT (por noche) separada de HOURLY (por hora).
ALTER TABLE reservations
    DROP CONSTRAINT IF EXISTS reservations_type_check,
    DROP CONSTRAINT IF EXISTS reservations_rate_check;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_type_check
        CHECK (reservation_type IN ('HOURLY', 'OVERNIGHT', 'DAILY')),
    ADD CONSTRAINT reservations_rate_check
        CHECK (
            (
                reservation_type = 'HOURLY'
                AND hourly_rate_snapshot IS NOT NULL
                AND hourly_rate_snapshot >= 0
            )
            OR
            (
                reservation_type = 'OVERNIGHT'
                AND hourly_rate_snapshot IS NOT NULL
                AND hourly_rate_snapshot >= 0
            )
            OR
            (
                reservation_type = 'DAILY'
                AND daily_rate_snapshot IS NOT NULL
                AND daily_rate_snapshot >= 0
            )
        );
