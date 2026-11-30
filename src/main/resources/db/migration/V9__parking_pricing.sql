-- =====================================================
-- V9: Tarifas del estacionamiento
--
-- currency: moneda de las tarifas del estacionamiento y de sus reservas (ISO 4217).
--   Las tarifas incluyen impuestos: no hay desglose.
--
-- Paquete nocturno (opcional): precio fijo por una ventana horaria diaria, en hora local
--   del estacionamiento. Ejemplo: night_rate 5.00, de 20:00 a 08:00. Si night_end_time es
--   menor o igual que night_start_time, la ventana cruza la medianoche. Las horas que
--   comienzan dentro de la ventana se cobran juntas por night_rate como máximo; lo que
--   queda fuera se cobra por hora con la tarifa del espacio.
--   Los tres campos van juntos o ninguno.
-- =====================================================

ALTER TABLE parkings
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'PEN',
    ADD COLUMN night_rate NUMERIC(10, 2),
    ADD COLUMN night_start_time TIME,
    ADD COLUMN night_end_time TIME;

ALTER TABLE parkings
    ADD CONSTRAINT parkings_currency_check
        CHECK (currency ~ '^[A-Z]{3}$'),
    ADD CONSTRAINT parkings_night_package_check
        CHECK (
            (
                night_rate IS NULL
                AND night_start_time IS NULL
                AND night_end_time IS NULL
            )
            OR
            (
                night_rate IS NOT NULL
                AND night_rate >= 0
                AND night_start_time IS NOT NULL
                AND night_end_time IS NOT NULL
                AND night_start_time <> night_end_time
            )
        );
