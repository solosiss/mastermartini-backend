CREATE TABLE pedido (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    estado VARCHAR(20) NOT NULL,
    notas VARCHAR(500) NOT NULL DEFAULT '',
    direccion_envio VARCHAR(250) NOT NULL,
    creado_en TIMESTAMP(6) NOT NULL,
    actualizado_en TIMESTAMP(6) NOT NULL,
    INDEX idx_pedido_negocio_fecha (negocio_id, creado_en)
);

CREATE TABLE pedido_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    insumo_id BIGINT NOT NULL,
    insumo_nombre VARCHAR(150) NOT NULL,
    cantidad INT NOT NULL,
    CONSTRAINT fk_item_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id)
);

CREATE TABLE limite_negocio (
    negocio_id BIGINT PRIMARY KEY,
    max_unidades_mes INT NOT NULL
);
