import os
import mysql.connector
from typing import List, Dict, Optional, Tuple
from dotenv import load_dotenv

load_dotenv()

def connection():
    """Establece conexión con la base de datos MySQL."""
    config = {
        "host": "app_db",
        "port": str(os.getenv("DB_PORT")),
        "user": os.getenv("DB_USER"),
        "password": os.getenv("DB_PASSWORD"),
        "database": os.getenv("DB_NAME"),
    }
    return mysql.connector.connect(**config)

def registrar_pedido(db_conn, tipo_mueble: str, cantidad: int) -> Dict:
    """Registra un nuevo pedido y verifica disponibilidad de materiales."""
    cursor = db_conn.cursor(dictionary=True)
    try:
        cursor.execute(
            "SELECT id_tipo_mueble FROM TiposMuebles WHERE nombre = %s", (tipo_mueble,))
        tipo_data = cursor.fetchone()
        if not tipo_data:
            return {"exito": False, "mensaje": f"Tipo de mueble '{tipo_mueble}' no encontrado"}

        id_tipo_mueble = tipo_data["id_tipo_mueble"]
        cursor.execute(
            "INSERT INTO Pedidos (id_tipo_mueble, cantidad, estado) VALUES (%s, %s, 'registrado')",
            (id_tipo_mueble, cantidad)
        )
        id_pedido = cursor.lastrowid
        _registrar_evento(cursor, id_pedido, 'registro', f"Pedido {id_pedido} de {tipo_mueble} registrado")

        materiales_suficientes, materiales_detalle = verificar_inventario_por_tipo_mueble(db_conn, id_tipo_mueble, cantidad)

        if not materiales_suficientes:
            _actualizar_estado_pedido(cursor, id_pedido, 'pendiente_material', 'falta_material',
                                      f"Falta material para el pedido {id_pedido} ({tipo_mueble})")
            db_conn.commit()
            return {
                "exito": True,
                "id_pedido": id_pedido,
                "estado": "pendiente_material",
                "mensaje": "Pedido registrado pero pendiente por falta de materiales",
                "materiales_requeridos": materiales_detalle
            }

        _descontar_materiales(cursor, id_pedido, id_tipo_mueble, cantidad)
        _actualizar_estado_pedido(cursor, id_pedido, 'confirmado', 'confirmacion', f"Pedido {id_pedido} confirmado")
        db_conn.commit()
        return {
            "exito": True,
            "id_pedido": id_pedido,
            "estado": "confirmado",
            "mensaje": "Pedido registrado y confirmado",
            "materiales_requeridos": materiales_detalle
        }
    except Exception as e:
        db_conn.rollback()
        return {"exito": False, "mensaje": f"Error al registrar el pedido: {str(e)}"}
    finally:
        cursor.close()

def consultar_pedido(db_conn, id_pedido: int) -> Optional[Dict]:
    """Consulta información completa de un pedido específico."""
    cursor = db_conn.cursor(dictionary=True)
    try:
        cursor.execute(
            """SELECT p.id_pedido, p.cantidad, p.fecha_registro as fecha, p.estado,
                      tm.nombre as tipo_mueble, tm.descripcion as descripcion_mueble
               FROM Pedidos p
               JOIN TiposMuebles tm ON p.id_tipo_mueble = tm.id_tipo_mueble
               WHERE p.id_pedido = %s""",
            (id_pedido,)
        )
        pedido = cursor.fetchone()
        if not pedido:
            return None

        materiales_requeridos = _obtener_materiales_requeridos(cursor, id_pedido)
        materiales_consumidos = _obtener_materiales_consumidos(cursor, id_pedido)
        return {
            "id_pedido": pedido["id_pedido"],
            "tipo_mueble": pedido["tipo_mueble"],
            "descripcion_mueble": pedido["descripcion_mueble"],
            "cantidad": pedido["cantidad"],
            "fecha": pedido["fecha"],
            "estado": pedido["estado"],
            "materiales_requeridos": materiales_requeridos,
            "materiales_consumidos": materiales_consumidos,
        }
    except Exception:
        return None
    finally:
        cursor.close()

def actualizar_estado_pedido(db_conn, id_pedido: int, nuevo_estado: str) -> Dict:
    """Actualiza el estado de un pedido existente y restablece materiales si se cancela."""
    cursor = db_conn.cursor(dictionary=True)
    try:
        cursor.execute(
            "SELECT id_pedido, estado FROM Pedidos WHERE id_pedido = %s", (id_pedido,))
        pedido_actual = cursor.fetchone()
        if not pedido_actual:
            return {"exito": False, "mensaje": f"Pedido con ID {id_pedido} no encontrado"}

        estado_anterior = pedido_actual["estado"]

        if nuevo_estado == "cancelado" and estado_anterior in ["confirmado", "entregado"]:
            cursor.execute(
                "SELECT COUNT(*) as tiene_consumos FROM ConsumoMateriales WHERE id_pedido = %s",
                (id_pedido,)
            )
            resultado = cursor.fetchone()
            if resultado and resultado["tiene_consumos"] > 0:
                _restablecer_materiales(cursor, id_pedido)
                _registrar_evento(cursor, id_pedido, 'restitucion_materiales',
                                f"Materiales devueltos al inventario por cancelación del pedido {id_pedido}")

        cursor.execute(
            "UPDATE Pedidos SET estado = %s WHERE id_pedido = %s", (nuevo_estado, id_pedido))

        evento_map = {
            "confirmado": ("confirmacion", f"Pedido {id_pedido} confirmado"),
            "pendiente_material": ("falta_material", f"Pedido {id_pedido} marcado como pendiente por falta de material"),
            "entregado": ("entrega", f"Pedido {id_pedido} entregado"),
            "cancelado": ("cancelacion", f"Pedido {id_pedido} cancelado")
        }
        if nuevo_estado in evento_map:
            tipo_evento, descripcion = evento_map[nuevo_estado]
            _registrar_evento(cursor, id_pedido, tipo_evento, descripcion)

        db_conn.commit()
        return {"exito": True, "mensaje": f"Estado del pedido {id_pedido} actualizado a {nuevo_estado}"}
    except Exception as e:
        db_conn.rollback()
        return {"exito": False, "mensaje": f"Error al actualizar estado del pedido: {str(e)}"}
    finally:
        cursor.close()

def verificar_inventario_por_tipo_mueble(db_conn, id_tipo_mueble: int, cantidad: int) -> Tuple[bool, List[Dict]]:
    """Verifica si hay suficientes materiales para producir la cantidad solicitada."""
    cursor = db_conn.cursor(dictionary=True)
    try:
        cursor.execute(
            """SELECT m.id_material, m.nombre, mpm.cantidad_requerida, m.cantidad_disponible
               FROM MaterialesPorTipoMueble mpm
               JOIN Materiales m ON mpm.id_material = m.id_material
               WHERE mpm.id_tipo_mueble = %s
               ORDER BY m.nombre""",
            (id_tipo_mueble,)
        )
        materiales = cursor.fetchall()
        suficientes = all(
            material["cantidad_disponible"] >= (material["cantidad_requerida"] * cantidad)
            for material in materiales
        )
        return suficientes, materiales
    finally:
        cursor.close()

def listar_pedidos(db_conn) -> List[Dict]:
    """Obtiene lista de todos los pedidos ordenados por fecha (más recientes primero)."""
    cursor = db_conn.cursor(dictionary=True)
    try:
        cursor.execute(
            """SELECT p.id_pedido, tm.nombre as tipo_mueble, p.cantidad,
                      p.fecha_registro as fecha, p.estado
               FROM Pedidos p
               JOIN TiposMuebles tm ON p.id_tipo_mueble = tm.id_tipo_mueble
               ORDER BY p.fecha_registro DESC, p.id_pedido DESC"""
        )
        return cursor.fetchall()
    finally:
        cursor.close()

def listar_eventos(db_conn) -> List[Dict]:
    """Obtiene lista de todos los eventos ordenados por fecha (más recientes primero)."""
    cursor = db_conn.cursor(dictionary=True)
    try:
        cursor.execute(
            """SELECT id_evento, tipo_evento, descripcion, fecha, id_pedido
               FROM Eventos
               ORDER BY fecha DESC, id_evento DESC"""
        )
        return cursor.fetchall()
    finally:
        cursor.close()

def consultar_inventario(db_conn) -> List[Dict]:
    """Obtiene inventario actual de materiales ordenado alfabéticamente."""
    cursor = db_conn.cursor(dictionary=True)
    try:
        cursor.execute(
            "SELECT id_material, nombre, cantidad_disponible FROM Materiales ORDER BY nombre ASC")
        return cursor.fetchall()
    finally:
        cursor.close()

def _registrar_evento(cursor, id_pedido: int, tipo_evento: str, descripcion: str):
    """Registra un evento en la tabla de eventos."""
    cursor.execute(
        "INSERT INTO Eventos (id_pedido, tipo_evento, descripcion) VALUES (%s, %s, %s)",
        (id_pedido, tipo_evento, descripcion)
    )

def _actualizar_estado_pedido(cursor, id_pedido: int, estado: str, tipo_evento: str, descripcion: str):
    """Actualiza estado del pedido y registra evento asociado."""
    cursor.execute(
        "UPDATE Pedidos SET estado = %s WHERE id_pedido = %s", (estado, id_pedido))
    _registrar_evento(cursor, id_pedido, tipo_evento, descripcion)

def _descontar_materiales(cursor, id_pedido: int, id_tipo_mueble: int, cantidad: int):
    """Descuenta materiales del inventario y registra el consumo."""
    cursor.execute(
        """SELECT mpm.id_material, mpm.cantidad_requerida
           FROM MaterialesPorTipoMueble mpm
           WHERE mpm.id_tipo_mueble = %s""",
        (id_tipo_mueble,)
    )
    materiales = cursor.fetchall()
    for material in materiales:
        cantidad_total = material["cantidad_requerida"] * cantidad
        cursor.execute(
            "UPDATE Materiales SET cantidad_disponible = cantidad_disponible - %s WHERE id_material = %s",
            (cantidad_total, material["id_material"])
        )
        cursor.execute(
            "INSERT INTO ConsumoMateriales (id_pedido, id_material, cantidad_consumida) VALUES (%s, %s, %s)",
            (id_pedido, material["id_material"], cantidad_total)
        )

def _restablecer_materiales(cursor, id_pedido: int):
    """Restablece materiales al inventario cuando se cancela un pedido."""
    cursor.execute(
        """SELECT id_material, cantidad_consumida
           FROM ConsumoMateriales
           WHERE id_pedido = %s""",
        (id_pedido,)
    )
    materiales_consumidos = cursor.fetchall()
    for material in materiales_consumidos:
        cursor.execute(
            "UPDATE Materiales SET cantidad_disponible = cantidad_disponible + %s WHERE id_material = %s",
            (material["cantidad_consumida"], material["id_material"])
        )
    cursor.execute(
        "DELETE FROM ConsumoMateriales WHERE id_pedido = %s",
        (id_pedido,)
    )

def _obtener_materiales_requeridos(cursor, id_pedido: int) -> List[Dict]:
    """Obtiene los materiales requeridos para un pedido."""
    cursor.execute(
        """SELECT m.id_material, m.nombre, mpm.cantidad_requerida
           FROM MaterialesPorTipoMueble mpm
           JOIN Materiales m ON mpm.id_material = m.id_material
           WHERE mpm.id_tipo_mueble = (SELECT id_tipo_mueble FROM Pedidos WHERE id_pedido = %s)
           ORDER BY m.nombre""",
        (id_pedido,)
    )
    return cursor.fetchall()

def _obtener_materiales_consumidos(cursor, id_pedido: int) -> List[Dict]:
    """Obtiene los materiales consumidos para un pedido."""
    cursor.execute(
        """SELECT m.id_material, m.nombre, cm.cantidad_consumida
           FROM ConsumoMateriales cm
           JOIN Materiales m ON cm.id_material = m.id_material
           WHERE cm.id_pedido = %s
           ORDER BY m.nombre""",
        (id_pedido,)
    )
    return cursor.fetchall()
