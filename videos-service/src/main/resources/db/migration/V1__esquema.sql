CREATE TABLE video (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    leccion_id BIGINT NOT NULL UNIQUE,
    archivo VARCHAR(60) NOT NULL,
    miniatura VARCHAR(60) NULL,
    duracion_seg INT NULL,
    tamano_bytes BIGINT NOT NULL,
    tipo VARCHAR(40) NOT NULL,
    subido_por BIGINT NOT NULL,
    creado_en TIMESTAMP(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
