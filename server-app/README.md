# uv app

### Para generar los archivos proto usamos:

```bash
uv run python -m grpc_tools.protoc \
        -I ../protobufs \
        --python_out=. \
        --grpc_python_out=. \
        greeter.proto
```

### Para ejecutar el servidor

```bash
docker compose up -d
```

# **Muebles El Roble**

## MySQL

- **Pedidos**

  - `id_pedido` (PK, autoincremental)
  - `tipo_mueble` (VARCHAR)
  - `cantidad` (INT)
  - `fecha` (DATETIME)
  - `estado` (VARCHAR: "registrado", "pendiente_material", "confirmado")

- **Inventario**

  - `id_material` (PK, autoincremental)
  - `nombre_material` (VARCHAR)
  - `cantidad_disponible` (INT)

- **Eventos**

  - `id_evento` (PK, autoincremental)
  - `descripcion` (TEXT)
  - `fecha` (DATETIME)

## Servidor

1. `POST /pedidos`

   - **Función:** Registrar un nuevo pedido en la tabla `Pedidos`.
   - **Acciones internas:**

     - Inserta el pedido en la tabla `Pedidos`.
     - Verifica inventario según el tipo de mueble y materiales requeridos.
     - Si hay materiales suficientes: descuenta del `Inventario` y marca el pedido como “confirmado”.
     - Si no: inserta un registro en `Eventos` y marca el pedido como “pendiente_material”.

2. `GET /inventario`

   - **Función:** Consultar el inventario completo.
   - **Uso:** Permite a la app validar antes de enviar un pedido si hay materiales disponibles.

3. `GET /pedidos/{id}`

   - **Función:** Consultar el estado de un pedido en específico.
   - **Uso:** Que el cliente pueda mostrar si el pedido quedó confirmado o pendiente.

---

## 📌 Cliente Java

1. **Formulario de Registro de Pedido**

   - Campos: `tipo de mueble`, `cantidad`.
   - Botón **Registrar Pedido** → llama al endpoint **`/pedidos`**.
   - Muestra un mensaje según la respuesta:

     - “Pedido registrado y confirmado”
     - “Pedido registrado pero pendiente por falta de materiales”

2. **Consulta de Inventario**

   - Botón **Ver Inventario** → llama al endpoint **`/inventario`**.
   - Muestra materiales disponibles en una tabla simple.

3. **Estado de Pedido**

   - Campo: `ID de pedido`.
   - Botón **Consultar Estado** → llama al endpoint **`/pedidos/{id}`**.
   - Muestra si está “confirmado” o “pendiente de materiales”.

---

## 📌 VPS

- Contenedor 1: **MySQL**

  - Volumen para persistencia de datos.
  - Inicialización con script SQL de creación de tablas (`Pedidos`, `Inventario`, `Eventos`).

- Contenedor 2: **Middleware en Python gRPC**

  - Conexión a MySQL vía red interna de Docker.
  - Exposición del puerto `4321` para la comunicación con la app cliente Java.

- **docker-compose.yml**: orquesta ambos contenedores.

---

## 📌 Otros Requisitos Solicitados

- **Diagrama de Arquitectura**: Cliente Java → Middleware Python (API REST) → MySQL.
- **Script SQL**: creación de tablas mínimas (`Pedidos`, `Inventario`, `Eventos`).
- **Demostración en clase**:

  - Registrar un pedido desde Java.
  - Ver cómo se actualiza inventario si hay material suficiente.
  - Mostrar caso de falta de inventario → evento registrado en `Eventos`.
