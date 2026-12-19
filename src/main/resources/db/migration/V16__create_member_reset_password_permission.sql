-- =====================================================
-- V16: Permiso propio para restablecer la contraseña de un integrante
-- Hasta ahora se reutilizaba MEMBERS_CHANGE_ROLE. Se separa en un permiso
-- propio para poder darlo sin dar también el cambio de roles.
-- Los roles que hoy pueden cambiar roles lo conservan, así no cambia nada
-- para las empresas existentes; se puede retirar desde la configuración de roles.
-- =====================================================

INSERT INTO permissions (code, description) VALUES
    ('MEMBERS_RESET_PASSWORD', 'Restablecer la contraseña de un integrante de la empresa');

INSERT INTO role_permissions (role_id, permission_id)
SELECT DISTINCT rp.role_id, reset_perm.id
FROM role_permissions rp
JOIN permissions change_perm ON change_perm.id = rp.permission_id AND change_perm.code = 'MEMBERS_CHANGE_ROLE'
CROSS JOIN permissions reset_perm
WHERE reset_perm.code = 'MEMBERS_RESET_PASSWORD';
