CREATE TABLE negocio (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    rut VARCHAR(20) NOT NULL,
    rubro VARCHAR(60) NOT NULL,
    direccion VARCHAR(250) NOT NULL,
    telefono VARCHAR(30) NOT NULL,
    num_empleados INT NOT NULL,
    verificado BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en TIMESTAMP(6) NOT NULL
);

CREATE TABLE usuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT NULL,
    nombre VARCHAR(120) NOT NULL,
    email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(20) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    lectura_aumentada BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_usuario_negocio FOREIGN KEY (negocio_id) REFERENCES negocio (id)
);

CREATE TABLE reset_codigo (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    codigo_hash VARCHAR(100) NOT NULL,
    expira_en TIMESTAMP(6) NOT NULL,
    usado BOOLEAN NOT NULL DEFAULT FALSE,
    intentos INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_reset_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);
