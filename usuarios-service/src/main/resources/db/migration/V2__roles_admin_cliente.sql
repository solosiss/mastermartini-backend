-- Roles nuevos: ADMIN (Master Martini) y CLIENTE (negocio). El orden importa: primero los antiguos
-- ADMIN/ENCARGADO/EMPLEADO pasan a CLIENTE y solo después COMERCIAL pasa a ADMIN; al revés, los dueños quedarían como admin.
UPDATE usuario SET rol = 'CLIENTE' WHERE rol IN ('ADMIN', 'ENCARGADO', 'EMPLEADO');
UPDATE usuario SET rol = 'ADMIN' WHERE rol = 'COMERCIAL';
