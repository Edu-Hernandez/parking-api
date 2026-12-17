-- =====================================================
-- Seed inicial para desarrollo local
--
-- Crea (de forma idempotente):
--   1. Usuario Platform Owner: owner@parking.local / Owner123!
--   2. Empresa demo:           Parking Demo S.A.C. (RUC 20600000001)
--   3. Usuario Admin:          admin@parking.local / Admin123!
--   4. Membresía ADMIN en la empresa (hereda los permisos de ADMIN
--      definidos por las migraciones de Flyway en role_permissions)
--
-- Uso:
--   Get-Content db\seed.sql | docker exec -i parking-postgres psql -U parking_user -d parking_db
-- =====================================================

BEGIN;

-- 1. Usuario Platform Owner (solo se inserta si aún no existe un platform owner ni ese correo/documento)
INSERT INTO users (
    document_type,
    document_number,
    first_name,
    last_name,
    email,
    password_hash,
    phone,
    is_active,
    is_platform_owner
)
SELECT
    'DNI',
    '10000001',
    'Platform',
    'Owner',
    'owner@parking.local',
    '$2a$10$4o5CPlvuELXmRTySrXZhBe1BU.assiOfKTMlniWjI.kGKM7PHGQG6', -- Owner123!
    '+51 900000001',
    TRUE,
    TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE is_platform_owner = TRUE)
  AND NOT EXISTS (SELECT 1 FROM users WHERE LOWER(email) = 'owner@parking.local')
  AND NOT EXISTS (SELECT 1 FROM users WHERE document_type = 'DNI' AND document_number = '10000001');

-- 2. Empresa demo
INSERT INTO companies (
    business_name,
    tax_id,
    email,
    phone,
    status
)
SELECT
    'Parking Demo S.A.C.',
    '20600000001',
    'contacto@parkingdemo.local',
    '+51 014000001',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM companies WHERE tax_id = '20600000001');

-- 3. Usuario Administrador de la empresa
INSERT INTO users (
    document_type,
    document_number,
    first_name,
    last_name,
    email,
    password_hash,
    phone,
    is_active,
    is_platform_owner
)
SELECT
    'DNI',
    '10000002',
    'Admin',
    'Sede',
    'admin@parking.local',
    '$2a$10$3Pw5qzEPvDdq32aj9fMuOObMCLDjbPZfgkBSHr.gLRRA5xFkC0n.G', -- Admin123!
    '+51 900000002',
    TRUE,
    FALSE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE LOWER(email) = 'admin@parking.local')
  AND NOT EXISTS (SELECT 1 FROM users WHERE document_type = 'DNI' AND document_number = '10000002');

-- 4. Membresía del administrador con rol ADMIN en la empresa demo
INSERT INTO company_members (company_id, user_id, role_id)
SELECT c.id, u.id, r.id
FROM companies c
JOIN users u ON LOWER(u.email) = 'admin@parking.local'
JOIN roles r ON r.name = 'ADMIN'
WHERE c.tax_id = '20600000001'
ON CONFLICT (company_id, user_id) DO NOTHING;

COMMIT;
