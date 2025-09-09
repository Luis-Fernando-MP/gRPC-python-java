USE grpc_db;

-- Asegura que la base de datos use la codificación correcta
ALTER DATABASE grpc_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Materiales (
    id_material INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    cantidad_disponible INT NOT NULL DEFAULT 0,
    fecha_actualizacion DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS TiposMuebles (
    id_tipo_mueble INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS MaterialesPorTipoMueble (
    id_relacion INT AUTO_INCREMENT PRIMARY KEY,
    id_tipo_mueble INT NOT NULL,
    id_material INT NOT NULL,
    cantidad_requerida INT NOT NULL,
    FOREIGN KEY (id_tipo_mueble) REFERENCES TiposMuebles(id_tipo_mueble) ON DELETE CASCADE,
    FOREIGN KEY (id_material) REFERENCES Materiales(id_material) ON DELETE CASCADE,
    UNIQUE KEY (id_tipo_mueble, id_material),
    INDEX idx_id_tipo_mueble (id_tipo_mueble),
    INDEX idx_id_material (id_material)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Pedidos (
    id_pedido INT AUTO_INCREMENT PRIMARY KEY,
    id_tipo_mueble INT NOT NULL,
    cantidad INT NOT NULL,
    fecha_registro DATETIME DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('registrado', 'pendiente_material', 'confirmado', 'entregado', 'cancelado') NOT NULL,
    FOREIGN KEY (id_tipo_mueble) REFERENCES TiposMuebles(id_tipo_mueble),
    INDEX idx_id_tipo_mueble (id_tipo_mueble)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ConsumoMateriales (
    id_consumo INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    id_material INT NOT NULL,
    cantidad_consumida INT NOT NULL,
    fecha_consumo DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_pedido) REFERENCES Pedidos(id_pedido) ON DELETE CASCADE,
    FOREIGN KEY (id_material) REFERENCES Materiales(id_material) ON DELETE CASCADE,
    INDEX idx_id_pedido (id_pedido),
    INDEX idx_id_material (id_material)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Eventos (
    id_evento INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NULL,
    descripcion TEXT NOT NULL,
    fecha DATETIME DEFAULT CURRENT_TIMESTAMP,
    tipo_evento ENUM('registro', 'falta_material', 'confirmacion', 'entrega', 'consumo_material', 'cancelacion', 'restitucion_materiales', 'otro', 'actualizacion') NOT NULL,
    FOREIGN KEY (id_pedido) REFERENCES Pedidos(id_pedido) ON DELETE SET NULL,
    INDEX idx_id_pedido (id_pedido)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Inserts iniciales (puedes ajustarlos a tus necesidades)
INSERT INTO Materiales (nombre, cantidad_disponible) VALUES
('Madera de Pino', 150),
('Tornillos M4', 1000),
('Bisagras para Puerta', 50),
('Barniz Brillante', 20),
('Tela Tapicería Gris', 30),
('Patas Metálicas', 80),
('Pegamento para Madera', 15),
('Cajones Correderos', 25);

INSERT INTO TiposMuebles (nombre, descripcion) VALUES
('Mesa de Comedor Roble', 'Mesa de comedor de roble macizo'),
('Silla Ergonómica Cuero', 'Silla ergonómica con tapizado de cuero'),
('Armario de 2 Puertas', 'Armario con puertas correderas'),
('Cama King Size Acolchada', 'Cama king size con colchón acolchado'),
('Estantería Flotante', 'Estantería flotante de color blanco'),
('Escritorio en L', 'Escritorio moderno en forma de L'),
('Mesa Auxiliar Redonda', 'Mesa auxiliar de forma redonda');

INSERT INTO MaterialesPorTipoMueble (id_tipo_mueble, id_material, cantidad_requerida) VALUES
(1, 1, 10), (1, 2, 20), (1, 4, 1),
(2, 1, 2), (2, 5, 1), (2, 7, 1),
(3, 1, 15), (3, 2, 25), (3, 3, 2),
(4, 1, 20), (4, 6, 4),
(5, 1, 5), (5, 2, 10),
(6, 1, 8), (6, 8, 3),
(7, 1, 3), (7, 2, 8);

-- Pedidos de ejemplo
INSERT INTO Pedidos (id_tipo_mueble, cantidad, estado) VALUES
(1, 1, 'registrado'),
(2, 4, 'registrado'),
(3, 1, 'pendiente_material'),
(4, 1, 'confirmado'),
(5, 2, 'registrado'),
(6, 1, 'registrado'),
(7, 3, 'confirmado');

-- Consumo de materiales de ejemplo
INSERT INTO ConsumoMateriales (id_pedido, id_material, cantidad_consumida) VALUES
(4, 1, 20), (4, 6, 4),
(7, 1, 9), (7, 2, 24);

-- Eventos de ejemplo
INSERT INTO Eventos (id_pedido, tipo_evento, descripcion) VALUES
(1, 'registro', 'Pedido de Mesa de Comedor Roble registrado'),
(3, 'falta_material', 'Falta material: Tornillos M4 para el pedido de Armario de 2 Puertas'),
(4, 'confirmacion', 'Pedido de Cama King Size Acolchada confirmado'),
(2, 'registro', 'Pedido de Sillas Ergonómicas Cuero registrado'),
(4, 'consumo_material', 'Materiales consumidos para Cama King Size Acolchada'),
(7, 'confirmacion', 'Pedido de Mesa Auxiliar Redonda confirmado'),
(NULL, 'otro', 'Alerta de bajo stock: Barniz Brillante');