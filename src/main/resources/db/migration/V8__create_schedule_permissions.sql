-- =====================================================
-- V8: Permisos de horarios de estacionamiento
-- Lo que puede hacer cada rol sobre el horario semanal y las
-- excepciones por fecha vive en datos: se cambia con
-- INSERT/DELETE en role_permissions.
-- =====================================================

INSERT INTO permissions (code, description) VALUES
    ('SCHEDULES_VIEW', 'Consultar el horario, las excepciones y si un estacionamiento opera en un intervalo'),
    ('SCHEDULES_UPDATE', 'Editar el horario semanal y las excepciones por fecha');

-- ADMIN gestiona los horarios de su empresa.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'SCHEDULES_VIEW',
    'SCHEDULES_UPDATE'
)
WHERE r.name = 'ADMIN';

-- EMPLOYEE solo consulta. Para darle más, se agrega una fila en role_permissions.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'SCHEDULES_VIEW'
WHERE r.name = 'EMPLOYEE';
