-- =====================================================
-- V10: Clientes de mostrador y dueño de los vehículos
--
-- customers: personas que llegan al mostrador de una empresa sin cuenta en la plataforma.
--   El operador las busca por documento o placa y, si no existen, las registra con sus datos
--   básicos. Son propias de cada empresa: una empresa no ve los clientes de otra.
--
-- vehicles: un vehículo pertenece a un usuario (autoservicio) o a un cliente de una empresa
--   (mostrador), nunca a ambos.
--   - Entre vehículos de usuarios la placa es única en toda la plataforma: una placa no se
--     vincula a más de un usuario.
--   - Entre vehículos de clientes la placa es única dentro de cada empresa: el mismo auto
--     puede ser atendido en empresas distintas sin mezclar los datos de sus clientes.
-- =====================================================

CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id UUID NOT NULL,
    document_type VARCHAR(20) NOT NULL DEFAULT 'DNI',
    document_number VARCHAR(20) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT customers_company_fk
        FOREIGN KEY (company_id)
        REFERENCES companies(id),

    CONSTRAINT customers_document_type_check
        CHECK (document_type IN ('DNI', 'CE', 'PASSPORT')),

    -- Permite que vehicles y reservations garanticen, con una clave foránea compuesta,
    -- que el cliente pertenece a la empresa indicada.
    CONSTRAINT customers_id_company_unique
        UNIQUE (id, company_id)
);

CREATE UNIQUE INDEX customers_document_unique
ON customers (company_id, document_type, document_number);

CREATE INDEX customers_company_idx
ON customers (company_id);


ALTER TABLE vehicles
    ALTER COLUMN user_id DROP NOT NULL,
    ADD COLUMN customer_id UUID,
    ADD COLUMN company_id UUID;

ALTER TABLE vehicles
    ADD CONSTRAINT vehicles_customer_fk
        FOREIGN KEY (customer_id, company_id)
        REFERENCES customers (id, company_id),
    ADD CONSTRAINT vehicles_owner_check
        CHECK (
            (
                user_id IS NOT NULL
                AND customer_id IS NULL
                AND company_id IS NULL
            )
            OR
            (
                user_id IS NULL
                AND customer_id IS NOT NULL
                AND company_id IS NOT NULL
            )
        );

DROP INDEX vehicles_license_plate_unique;

CREATE UNIQUE INDEX vehicles_user_license_plate_unique
ON vehicles (LOWER(license_plate))
WHERE user_id IS NOT NULL;

CREATE UNIQUE INDEX vehicles_customer_license_plate_unique
ON vehicles (company_id, LOWER(license_plate))
WHERE customer_id IS NOT NULL;

CREATE INDEX vehicles_customer_idx
ON vehicles (customer_id);
