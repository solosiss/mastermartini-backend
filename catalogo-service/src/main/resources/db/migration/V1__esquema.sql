CREATE TABLE insumo (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    clave VARCHAR(60) NOT NULL UNIQUE,
    nombre VARCHAR(150) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    imagen_recurso VARCHAR(80) NULL,
    imagen_media_id BIGINT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE leccion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(250) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    chef VARCHAR(120) NOT NULL,
    youtube_id VARCHAR(20) NOT NULL,
    dificultad VARCHAR(20) NOT NULL,
    recomendado_para VARCHAR(200) NOT NULL
);

CREATE TABLE leccion_insumo (
    leccion_id BIGINT NOT NULL,
    insumo_id BIGINT NOT NULL,
    PRIMARY KEY (leccion_id, insumo_id),
    CONSTRAINT fk_li_leccion FOREIGN KEY (leccion_id) REFERENCES leccion (id),
    CONSTRAINT fk_li_insumo FOREIGN KEY (insumo_id) REFERENCES insumo (id)
);

CREATE TABLE receta (
    leccion_id BIGINT PRIMARY KEY,
    CONSTRAINT fk_receta_leccion FOREIGN KEY (leccion_id) REFERENCES leccion (id)
);

CREATE TABLE receta_ingrediente (
    leccion_id BIGINT NOT NULL,
    orden INT NOT NULL,
    texto VARCHAR(300) NOT NULL,
    PRIMARY KEY (leccion_id, orden),
    CONSTRAINT fk_ri_receta FOREIGN KEY (leccion_id) REFERENCES receta (leccion_id)
);

CREATE TABLE receta_paso (
    leccion_id BIGINT NOT NULL,
    orden INT NOT NULL,
    texto VARCHAR(600) NOT NULL,
    PRIMARY KEY (leccion_id, orden),
    CONSTRAINT fk_rp_receta FOREIGN KEY (leccion_id) REFERENCES receta (leccion_id)
);

CREATE TABLE progreso (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    leccion_id BIGINT NOT NULL,
    guardada BOOLEAN NOT NULL DEFAULT FALSE,
    completada BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_progreso UNIQUE (usuario_id, leccion_id),
    CONSTRAINT fk_progreso_leccion FOREIGN KEY (leccion_id) REFERENCES leccion (id)
);
