-- Datos iniciales: copiados de app/.../data/repository/MasterMartiniData.kt (7 insumos, 10 lecciones).

INSERT INTO insumo (id, clave, nombre, descripcion, imagen_recurso, activo) VALUES
(1, 'prod_caravella', 'Chocolate Caravella', 'Chocolate para moldeo y bañado, en discos y chips.', 'prod_caravella', TRUE),
(2, 'prod_caravella_nocciola', 'Caravella Nocciola', 'Crema de avellanas para rellenos y coberturas.', 'prod_caravella_nocciola', TRUE),
(3, 'prod_caravella_deco', 'Caravella Deco', 'Coberturas de colores y sabores para decorar.', 'prod_caravella_deco', TRUE),
(4, 'prod_delice_chantilly', 'Delice Crema Chantilly Instantánea', 'Crema chantilly en polvo: se prepara con agua.', NULL, TRUE),
(5, 'prod_bravo_crem', 'Bravo Crem', 'Crema vegetal para montar y para cocinar.', 'prod_bravo_crem', TRUE),
(6, 'prod_orasi_barista', 'Orasì Barista', 'Bebida vegetal pensada para cafetería.', 'prod_orasi_barista', TRUE),
(7, 'prod_base_helados', 'Base para helados Martini Gelato', 'Bases para preparar helado artesanal: base blanca y base Orasì Soya.', NULL, TRUE);

INSERT INTO leccion (id, titulo, descripcion, categoria, chef, youtube_id, dificultad, recomendado_para) VALUES
(1, 'Pancake de Avena y Plátano con Chef Lili Cañete', 'Receta simple de desayuno del programa Sabores, Zona Latina, preparada por la chef Lili Cañete.', 'Recetas', 'Chef Lili Cañete', 'Dz20QKTeK5I', 'Básico', 'PANADERIA_PASTELERIA,RETAIL'),
(2, 'Tips y Usos del Chocolate con Chef Lili Cañete', 'Consejos para trabajar y aprovechar el chocolate en preparaciones de pastelería.', 'Chocolatería', 'Chef Lili Cañete', 'v_WinlHRQt0', 'Básico', 'CHOCOLATERIA'),
(3, '¡Qué fácil es con Chocolate Caravella!', 'Cómo usar el chocolate Caravella en preparaciones del día a día.', 'Chocolatería', 'Equipo Master Martini', 'C1HaDB9US_Y', 'Básico', 'CHOCOLATERIA,PANADERIA_PASTELERIA'),
(4, 'Torta Chocolate Avellana con Caravella Deco', 'Armado de una torta de chocolate y avellana con cobertura Caravella.', 'Pastelería', 'Equipo Master Martini', 'ZwOkabO177M', 'Básico', 'PANADERIA_PASTELERIA,CHOCOLATERIA'),
(5, '¿Cómo utilizar crema pastelera, merengue o crema chantilly en polvo? | Delice', 'Uso de las preparaciones en polvo Delice para cremas y merengues.', 'Rellenos y Cremas', 'Equipo Master Martini', '1U1twaw6bP0', 'Básico', 'PANADERIA_PASTELERIA'),
(6, '¿Cómo utilizar la crema Vegetal? | Bravo Crem Azucarada', 'Guía de uso de la crema vegetal Bravo Crem azucarada para batir.', 'Cremas Vegetales', 'Equipo Master Martini', '3n-h0n7Ttks', 'Básico', 'PANADERIA_PASTELERIA,FOOD_SERVICE'),
(7, 'Helado Artesanal Frutos del Bosque | Gelato Martini', 'Preparación de helado artesanal de frutos del bosque con base Martini Gelato.', 'Heladería', 'Equipo Master Martini', 'R2N_oOG0xI8', 'Básico', 'GELATERIA'),
(8, 'Helado Artesanal de Avellana | Base Blanca Martini Gelato', 'Receta de helado de avellana a partir de la base blanca Martini Gelato.', 'Heladería', 'Equipo Master Martini', 'KhhA9pAJZxA', 'Básico', 'GELATERIA'),
(9, 'Lomo Strogonoff | Bravo Crem Cocina', 'Plato de fondo con crema vegetal Bravo Crem Cocina, pensado para servicio de alto volumen.', 'Cocina', 'Equipo Master Martini', 'Qwv-Uxbivqw', 'Básico', 'FOOD_SERVICE'),
(10, 'Panna Cotta | Orasì Barista', 'Postre frío con Orasì Barista, una alternativa vegetal para cafés y restaurantes.', 'Postres', 'Equipo Master Martini', 'CdSAJaKY1cY', 'Básico', 'FOOD_SERVICE,PANADERIA_PASTELERIA');

INSERT INTO leccion_insumo (leccion_id, insumo_id) VALUES
(1, 1), (1, 2), (2, 1), (3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (7, 7), (8, 7), (9, 5), (10, 6);
