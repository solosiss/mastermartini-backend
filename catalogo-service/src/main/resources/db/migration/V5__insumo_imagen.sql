-- Foto subida por el admin desde la galería. Las de mastermartini.cl siguen en insumo.imagen_media_id.
CREATE TABLE insumo_imagen (
    insumo_id BIGINT PRIMARY KEY,
    datos MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_insumo_imagen FOREIGN KEY (insumo_id) REFERENCES insumo (id)
);
