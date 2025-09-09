import os
from concurrent import futures
from dotenv import load_dotenv
import grpc
import pedidos_pb2
import pedidos_pb2_grpc
from app.db.db import (
    connection,
    registrar_pedido,
    consultar_pedido,
    actualizar_estado_pedido,
    listar_pedidos,
    listar_eventos,
    consultar_inventario,
)

load_dotenv()

class PedidosService(pedidos_pb2_grpc.PedidosServiceServicer):
    """Servicio gRPC para gestión de pedidos de muebles."""
    def __init__(self):
        self.db_pool = connection()

    def RegistrarPedido(self, request, context):
        """Registra un nuevo pedido de muebles."""
        resultado = registrar_pedido(
            self.db_pool, request.tipo_mueble, request.cantidad)
        if not resultado["exito"]:
            context.set_code(grpc.StatusCode.INTERNAL)
            context.set_details(resultado["mensaje"])
            return pedidos_pb2.RegistroPedidoResponse(
                mensaje=resultado["mensaje"],
                estado="error",
                id_pedido=0
            )
        return pedidos_pb2.RegistroPedidoResponse(
            mensaje=resultado["mensaje"],
            estado=resultado["estado"],
            id_pedido=resultado["id_pedido"],
            materiales_requeridos=self._build_materiales_requeridos(
                resultado["materiales_requeridos"])
        )

    def ConsultarPedido(self, request, context):
        """Consulta información detallada de un pedido."""
        pedido = consultar_pedido(self.db_pool, request.id_pedido)
        if not pedido:
            context.set_code(grpc.StatusCode.NOT_FOUND)
            context.set_details(
                f"Pedido con ID {request.id_pedido} no encontrado")
            return pedidos_pb2.ConsultarPedidoResponse()
        return pedidos_pb2.ConsultarPedidoResponse(
            id_pedido=pedido["id_pedido"],
            tipo_mueble=pedido["tipo_mueble"],
            cantidad=pedido["cantidad"],
            fecha=str(pedido["fecha"]),
            estado=pedido["estado"],
            materiales_requeridos=self._build_materiales_requeridos(
                pedido.get("materiales_requeridos", [])),
            materiales_consumidos=self._build_materiales_consumidos(
                pedido.get("materiales_consumidos", []))
        )

    def ListarPedidos(self, request, context):
        """Lista todos los pedidos registrados."""
        pedidos = listar_pedidos(self.db_pool)
        return pedidos_pb2.ListarPedidosResponse(
            pedidos=[
                pedidos_pb2.Pedido(
                    id_pedido=p["id_pedido"],
                    tipo_mueble=p["tipo_mueble"],
                    cantidad=p["cantidad"],
                    fecha=str(p["fecha"]),
                    estado=p["estado"]
                ) for p in pedidos
            ]
        )

    def ListarEventos(self, request, context):
        """Lista todos los eventos del sistema."""
        eventos = listar_eventos(self.db_pool)
        return pedidos_pb2.ListarEventosResponse(
            eventos=[
                pedidos_pb2.Evento(
                    id_evento=e["id_evento"],
                    tipo_evento=e["tipo_evento"],
                    descripcion=e["descripcion"],
                    fecha=str(e["fecha"]),
                    id_pedido=e["id_pedido"] if e["id_pedido"] else 0
                ) for e in eventos
            ]
        )

    def ActualizarEstadoPedido(self, request, context):
        """Actualiza el estado de un pedido existente."""
        resultado = actualizar_estado_pedido(
            self.db_pool, request.id_pedido, request.nuevo_estado)
        if not resultado["exito"]:
            context.set_code(grpc.StatusCode.INTERNAL)
            context.set_details(resultado["mensaje"])
        return pedidos_pb2.ActualizarEstadoPedidoResponse(
            mensaje=resultado["mensaje"],
            exito=resultado["exito"]
        )

    def ConsultarInventario(self, request, context):
        """Consulta el inventario actual de materiales."""
        inventario = consultar_inventario(self.db_pool)
        return pedidos_pb2.ConsultarInventarioResponse(
            material=[
                pedidos_pb2.Material(
                    id_material=item["id_material"],
                    nombre=item["nombre"],
                    cantidad_disponible=item["cantidad_disponible"]
                ) for item in inventario
            ]
        )

    def _build_materiales_requeridos(self, materiales: list) -> list:
        """Construye lista de materiales requeridos para respuesta gRPC."""
        return [
            pedidos_pb2.MaterialRequerido(
                id_material=m["id_material"],
                nombre_material=m["nombre"],
                cantidad_requerida=m["cantidad_requerida"]
            ) for m in materiales
        ]

    def _build_materiales_consumidos(self, materiales: list) -> list:
        """Construye lista de materiales consumidos para respuesta gRPC."""
        return [
            pedidos_pb2.MaterialConsumido(
                id_material=m["id_material"],
                nombre_material=m["nombre"],
                cantidad_consumida=m["cantidad_consumida"]
            ) for m in materiales
        ]

def main():
    """Inicia el servidor gRPC."""
    server = grpc.server(futures.ThreadPoolExecutor(max_workers=10))
    pedidos_pb2_grpc.add_PedidosServiceServicer_to_server(
        PedidosService(), server)
    server_port = os.getenv("SERVER_PORT", "4321")
    server.add_insecure_port(f"[::]:{server_port}")
    server.start()
    print(
        f"🚀 Servidor gRPC iniciado en el puerto grpc://localhost:{server_port}")
    server.wait_for_termination()

if __name__ == "__main__":
    main()
