-- =====================================================
-- V11: Ciclo de vida, cliente, pago y tarifas de las reservas
--
-- Cliente: una reserva es de un usuario (autoservicio) o de un cliente de mostrador, nunca de
--   ambos. Los datos de invitado en la propia reserva (guest_*) se reemplazan por customer_id.
--
-- Estados: se agrega IN_PROGRESS (el vehículo ya ingresó). Bloquean la capacidad de la plaza
--   PENDING, CONFIRMED e IN_PROGRESS; COMPLETED, CANCELLED y NO_SHOW la liberan.
--
-- Pago: es independiente del estado. paid_amount acumula lo cobrado; el estado de pago
--   (sin pagar, parcial, pagado) se calcula contra total_amount y no se guarda.
--
-- Tarifas: la reserva guarda las condiciones con las que se calculó su importe (tarifas,
--   paquete nocturno, moneda y zona horaria), de modo que el total sea reproducible aunque
--   después cambien las tarifas del espacio o del estacionamiento.
--
-- version: bloqueo optimista para transiciones simultáneas.
-- =====================================================

-- ---- Cliente ----

ALTER TABLE reservations DROP CONSTRAINT reservations_client_check;

ALTER TABLE reservations
    DROP COLUMN guest_name,
    DROP COLUMN guest_email,
    DROP COLUMN guest_phone,
    ADD COLUMN customer_id UUID;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_customer_fk
        FOREIGN KEY (customer_id)
        REFERENCES customers(id),
    ADD CONSTRAINT reservations_client_check
        CHECK (
            (user_id IS NOT NULL AND customer_id IS NULL)
            OR
            (user_id IS NULL AND customer_id IS NOT NULL)
        );

CREATE INDEX reservations_customer_idx
ON reservations (customer_id);


-- ---- Estados ----

ALTER TABLE reservations DROP CONSTRAINT reservations_status_check;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_status_check
        CHECK (
            status IN (
                'PENDING',
                'CONFIRMED',
                'IN_PROGRESS',
                'COMPLETED',
                'CANCELLED',
                'NO_SHOW'
            )
        );


-- ---- Ingreso y salida ----

ALTER TABLE reservations
    ADD COLUMN checked_in_at TIMESTAMPTZ,
    ADD COLUMN checked_out_at TIMESTAMPTZ;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_check_times_check
        CHECK (
            checked_out_at IS NULL
            OR (checked_in_at IS NOT NULL AND checked_out_at >= checked_in_at)
        ),
    ADD CONSTRAINT reservations_in_progress_check
        CHECK (status NOT IN ('IN_PROGRESS', 'COMPLETED') OR checked_in_at IS NOT NULL),
    ADD CONSTRAINT reservations_completed_check
        CHECK (status <> 'COMPLETED' OR checked_out_at IS NOT NULL);


-- ---- Pago ----

ALTER TABLE reservations
    ADD COLUMN paid_amount NUMERIC(10, 2) NOT NULL DEFAULT 0,
    ADD COLUMN payment_method VARCHAR(20),
    ADD COLUMN paid_at TIMESTAMPTZ;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_payment_method_check
        CHECK (payment_method IS NULL OR payment_method IN ('CASH', 'CARD', 'TRANSFER', 'DIGITAL_WALLET')),
    ADD CONSTRAINT reservations_payment_check
        CHECK (
            (paid_amount = 0 AND payment_method IS NULL AND paid_at IS NULL)
            OR
            (paid_amount > 0 AND payment_method IS NOT NULL AND paid_at IS NOT NULL)
        );


-- ---- Condiciones de la tarifa aplicada ----

ALTER TABLE reservations
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'PEN',
    ADD COLUMN timezone_snapshot VARCHAR(50) NOT NULL DEFAULT 'America/Lima',
    ADD COLUMN night_rate_snapshot NUMERIC(10, 2),
    ADD COLUMN night_start_snapshot TIME,
    ADD COLUMN night_end_snapshot TIME;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_currency_check
        CHECK (currency ~ '^[A-Z]{3}$'),
    ADD CONSTRAINT reservations_night_snapshot_check
        CHECK (
            (
                night_rate_snapshot IS NULL
                AND night_start_snapshot IS NULL
                AND night_end_snapshot IS NULL
            )
            OR
            (
                night_rate_snapshot IS NOT NULL
                AND night_rate_snapshot >= 0
                AND night_start_snapshot IS NOT NULL
                AND night_end_snapshot IS NOT NULL
            )
        );


-- ---- Concurrencia ----

ALTER TABLE reservations
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

-- Garantía de que dos reservas bloqueantes no se solapan en la misma plaza, aunque lleguen a la vez.
-- [) permite que una reserva empiece justo cuando termina otra. Se recrea para incluir IN_PROGRESS.
ALTER TABLE reservations DROP CONSTRAINT reservations_no_overlapping_active;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_no_overlapping_active
        EXCLUDE USING GIST (
            parking_space_id WITH =,
            tstzrange(start_at, end_at, '[)') WITH &&
        )
        WHERE (status IN ('PENDING', 'CONFIRMED', 'IN_PROGRESS'));
