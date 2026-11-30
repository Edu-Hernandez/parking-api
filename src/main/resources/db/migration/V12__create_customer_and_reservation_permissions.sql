-- =====================================================
-- V12: Permisos de clientes y reservas de una empresa
-- Lo que puede hacer cada rol vive en datos: se cambia con
-- INSERT/DELETE en role_permissions.
--
-- Los clientes de mostrador y las reservas de una empresa se gestionan con estos permisos.
-- Las reservas propias de un usuario (autoservicio) no usan permisos de empresa: cada usuario
-- ve y gestiona solo las suyas.
-- =====================================================

INSERT INTO permissions (code, description) VALUES
    ('CUSTOMERS_VIEW', 'Consultar los clientes de la empresa'),
    ('CUSTOMERS_CREATE', 'Registrar clientes de la empresa'),
    ('CUSTOMERS_UPDATE', 'Editar los datos de un cliente'),
    ('RESERVATIONS_VIEW', 'Consultar las reservas de la empresa'),
    ('RESERVATIONS_CREATE', 'Registrar reservas e ingresos en mostrador'),
    ('RESERVATIONS_CHECK_IN_OUT', 'Registrar el ingreso y la salida de vehículos'),
    ('RESERVATIONS_REGISTER_PAYMENT', 'Registrar el cobro de una reserva'),
    ('RESERVATIONS_CANCEL', 'Cancelar o marcar como no presentada una reserva');

-- ADMIN gestiona todo.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'CUSTOMERS_VIEW',
    'CUSTOMERS_CREATE',
    'CUSTOMERS_UPDATE',
    'RESERVATIONS_VIEW',
    'RESERVATIONS_CREATE',
    'RESERVATIONS_CHECK_IN_OUT',
    'RESERVATIONS_REGISTER_PAYMENT',
    'RESERVATIONS_CANCEL'
)
WHERE r.name = 'ADMIN';

-- EMPLOYEE opera el mostrador: registra clientes, ingresos, salidas y cobros.
-- No edita clientes ni cancela reservas; para darle más se agrega una fila en role_permissions.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'CUSTOMERS_VIEW',
    'CUSTOMERS_CREATE',
    'RESERVATIONS_VIEW',
    'RESERVATIONS_CREATE',
    'RESERVATIONS_CHECK_IN_OUT',
    'RESERVATIONS_REGISTER_PAYMENT'
)
WHERE r.name = 'EMPLOYEE';
