-- Identificadores de imágenes de la API de medios de mastermartini.cl (wp-json/wp/v2/media),
-- verificados a ojo contra el insumo. Sin asignar: Caravella Nocciola, Caravella Deco (no hay imagen),
-- Delice (la foto encontrada, 356, es "Delice Polvos de Horno") y las bases de helado (la foto 170 es genérica).
UPDATE insumo SET imagen_media_id = 336 WHERE clave = 'prod_caravella';
UPDATE insumo SET imagen_media_id = 256 WHERE clave = 'prod_bravo_crem';
UPDATE insumo SET imagen_media_id = 332 WHERE clave = 'prod_orasi_barista';
