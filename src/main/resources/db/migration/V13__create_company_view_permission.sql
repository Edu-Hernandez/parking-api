-- =====================================================
-- V13: Permiso para consultar los datos de la propia empresa
-- Hasta ahora solo el owner de la plataforma podía leer una empresa.
-- Con este permiso, los integrantes ven su empresa según su rol; lo que
-- puede hacer cada rol vive en datos: se cambia con INSERT/DELETE en role_permissions.
-- Editar, crear o desactivar empresas sigue siendo exclusivo del owner de la plataforma.
-- =====================================================

INSERT INTO permissions (code, description) VALUES
    ('COMPANY_VIEW', 'Consultar los datos de la empresa');

-- ADMIN y EMPLOYEE consultan los datos de su empresa.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'COMPANY_VIEW'
WHERE r.name IN ('ADMIN', 'EMPLOYEE');
