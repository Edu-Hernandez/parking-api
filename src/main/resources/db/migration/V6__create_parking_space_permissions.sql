-- =====================================================
-- V6: Permisos de espacios de estacionamiento
-- Lo que puede hacer cada rol sobre las plazas de los
-- estacionamientos de su empresa vive en datos: se cambia
-- con INSERT/DELETE en role_permissions.
-- =====================================================

INSERT INTO permissions (code, description) VALUES
    ('SPACES_VIEW', 'Consultar los espacios de un estacionamiento'),
    ('SPACES_CREATE', 'Crear espacios en un estacionamiento'),
    ('SPACES_UPDATE', 'Editar los datos de un espacio'),
    ('SPACES_CHANGE_STATUS', 'Cambiar el estado administrativo de un espacio');

-- ADMIN gestiona todos los espacios de su empresa.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'SPACES_VIEW',
    'SPACES_CREATE',
    'SPACES_UPDATE',
    'SPACES_CHANGE_STATUS'
)
WHERE r.name = 'ADMIN';

-- EMPLOYEE solo consulta. Para darle más, se agrega una fila en role_permissions.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'SPACES_VIEW'
WHERE r.name = 'EMPLOYEE';
