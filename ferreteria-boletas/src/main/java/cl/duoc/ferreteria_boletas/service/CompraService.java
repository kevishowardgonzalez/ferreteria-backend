package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.client.ComprasClient;
import cl.duoc.ferreteria_boletas.client.ComprasClient.*;
import cl.duoc.ferreteria_boletas.dto.CompraResponse;
import cl.duoc.ferreteria_boletas.exception.ReglaNegocioException;
import cl.duoc.ferreteria_boletas.model.OperacionCompra;
import cl.duoc.ferreteria_boletas.model.OperacionCompra.Estado;
import cl.duoc.ferreteria_boletas.repository.OperacionCompraRepository;
import cl.duoc.ferreteria_boletas.service.RegistroCompra.Linea;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import cl.duoc.ferreteria_boletas.model.Entrega;
import cl.duoc.ferreteria_boletas.model.Pedido.Pago;

@Service
public class CompraService {
    private final OperacionCompraRepository operaciones;
    private final RegistroCompra registro;
    private final BoletaService boletas;
    private final ComprasClient client;
    private final JsonMapper json;
    private final ValidarEntrega validarEntrega;

    public CompraService(OperacionCompraRepository operaciones, RegistroCompra registro, BoletaService boletas,
                         ComprasClient client, JsonMapper json, ValidarEntrega validarEntrega) {
        this.operaciones = operaciones;
        this.registro = registro;
        this.boletas = boletas;
        this.client = client;
        this.json = json;
        this.validarEntrega = validarEntrega;
    }

    public ResponseEntity<CompraResponse> comprar(UUID id, String principal, Entrega solicitud, Pago pago) {
        String correo = principal.toLowerCase(Locale.ROOT);
        var op = operaciones.findById(id).orElse(null);
        if (op == null) {
            var entrega = validarEntrega.normalizar(solicitud);
            validarEntrega.comprobarCobertura(entrega);
            client.verificarConfiguracion();
            try {
                registro.iniciar(id, correo, entrega, pago == null ? Pago.SIMULADO : pago);
            } catch (DataIntegrityViolationException error) {
                if (!operaciones.existsById(id)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "El cliente tiene otra compra en curso");
                }
            }
            op = cargar(id);
        }
        if (!correo.equals(op.getCorreo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identificador de operación en uso");
        }

        if (solicitud != null && !validarEntrega.normalizar(solicitud).equals(op.getEntrega())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La entrega del intento ya está registrada");
        }

        if (pago != null && pago != op.getPago()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El pago del intento ya está registrado");
        }

        if (op.getEstado() == Estado.INICIADA) {
            try {
                var detalle = prepararLineas(correo);
                registro.preparar(id, escribir(detalle), correo, op.getPago(), detalle);
            } catch (ResponseStatusException error) {
                if (error.getStatusCode().value() != 409) throw error;
                registro.rechazar(id, Estado.INICIADA, error.getReason());
            } catch (ReglaNegocioException error) {
                registro.rechazar(id, Estado.INICIADA, error.getMessage());
            } catch (RestClientException error) {
                return responder(HttpStatus.SERVICE_UNAVAILABLE, id, "INICIADA", null,
                        "Catálogo o carrito no disponible. Reintente con el mismo identificador");
            }
            op = cargar(id);
        }

        boolean emitidaEnSolicitud = false;
        if (op.getEstado() == Estado.PREPARADA) {
            var lineas = leer(op.getLineas());
            try {
                var descuento = client.consultar(id).orElseGet(() -> client.descontar(id, lote(correo, lineas)));
                switch (descuento) {
                    case RECHAZADA -> registro.rechazar(id, Estado.PREPARADA, "Stock insuficiente o ficha inexistente");
                    case DESCONTADA -> {
                        emitidaEnSolicitud = registro.confirmar(id, correo, lineas, op.getEntrega(), op.getPago());
                    }
                    case DEVUELTA -> {
                        return pendiente(id);
                    }
                }
            } catch (RestClientException | DataAccessException error) {
                return pendiente(id);
            }
            op = cargar(id);
        }

        if (op.getEstado() == Estado.RECHAZADA) {
            return responder(HttpStatus.CONFLICT, id, "RECHAZADA", null, op.getRechazo());
        }
        if (op.getEstado() == Estado.CONFIRMADA) {
            try {
                client.limpiar(correo, leer(op.getLineas()).stream()
                        .map(l -> new Referencia(l.id(), l.version())).toList());
                registro.finalizarLimpieza(id);
                op = cargar(id);
            } catch (RestClientException | DataAccessException error) {
                return responder(emitidaEnSolicitud ? HttpStatus.CREATED : HttpStatus.OK, id,
                        "LIMPIEZA_PENDIENTE", op.getBoletaId(), "La boleta está emitida. Reintente para limpiar el carrito");
            }
        }
        return responder(emitidaEnSolicitud ? HttpStatus.CREATED : HttpStatus.OK, id,
                "CONFIRMADA", op.getBoletaId(), null);
    }

    public ResponseEntity<?> anular(Long id, String responsable) {
        var boleta = boletas.buscar(id);
        if ("ANULADA".equals(boleta.getEstado())) return ResponseEntity.ok(boleta);
        var op = operaciones.findByBoletaId(id);
        registro.solicitarAnulacion(id);

        if (op.isPresent()) {
            var compra = op.get();
            try {
                var estado = client.consultar(compra.getId());
                if (estado.isEmpty() || estado.get() == EstadoInventario.RECHAZADA) return anulacionPendiente(id);
                if (estado.get() != EstadoInventario.DEVUELTA &&
                        client.devolver(compra.getId(), lote(compra.getCorreo(), leer(compra.getLineas())))
                                != EstadoInventario.DEVUELTA) {
                    return anulacionPendiente(id);
                }
            } catch (HttpClientErrorException.Conflict error) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Inventario no puede recibir la devolución");
            } catch (RestClientException error) {
                return anulacionPendiente(id);
            }
        }
        registro.finalizarAnulacion(id, responsable);
        return ResponseEntity.ok(boletas.buscar(id));
    }

    private ResponseEntity<?> anulacionPendiente(Long id) {
        return ResponseEntity.accepted().body(boletas.buscar(id));
    }

    private ResponseEntity<CompraResponse> pendiente(UUID id) {
        return responder(HttpStatus.ACCEPTED, id, "RECUPERACION_PENDIENTE", null,
                "Resultado pendiente. Reintente con el mismo identificador");
    }

    private ResponseEntity<CompraResponse> responder(HttpStatus status, UUID id, String estado, Long boletaId,
                                                      String mensaje) {
        return ResponseEntity.status(status)
                .body(new CompraResponse(id, estado, boletaId == null ? null : boletas.buscar(boletaId), mensaje));
    }

    private OperacionCompra cargar(UUID id) {
        return operaciones.findById(id).orElseThrow();
    }

    private List<Linea> prepararLineas(String correo) {
        var carrito = client.carrito(correo);
        if (carrito.isEmpty()) throw new ReglaNegocioException("El carrito está vacío");
        if (carrito.size() > 500) throw new ReglaNegocioException("El carrito supera el tamaño permitido");
        var lineas = new ArrayList<Linea>();
        int total = 0;
        for (var linea : carrito) {
            var producto = client.producto(linea.productoId()).orElseThrow(
                    () -> new ReglaNegocioException("Hay productos que ya no están disponibles"));
            int precio;
            try {
                precio = producto.precio().intValueExact();
            } catch (ArithmeticException error) {
                throw new ReglaNegocioException("El precio oficial debe ser un entero representable en pesos");
            }
            if (precio <= 0 || linea.cantidad() <= 0) throw new ReglaNegocioException("Precio o cantidad inválidos");
            total = CalculoBoleta.sumar(total, CalculoBoleta.subtotal(precio, linea.cantidad()));
            lineas.add(new Linea(linea.id(), linea.version(), linea.productoId(), linea.cantidad(),
                    producto.nombre(), precio));
        }
        return lineas;
    }

    private Lote lote(String correo, List<Linea> lineas) {
        return new Lote(correo, lineas.stream().map(l -> new Cantidad(l.productoId(), l.cantidad())).toList());
    }

    private String escribir(List<Linea> lineas) {
        try {
            return json.writeValueAsString(lineas);
        } catch (JacksonException error) {
            throw new IllegalStateException("No se pudo guardar el detalle de compra", error);
        }
    }

    private List<Linea> leer(String contenido) {
        try {
            return json.readValue(contenido, new TypeReference<List<Linea>>() {});
        } catch (JacksonException error) {
            throw new IllegalStateException("El detalle persistido de compra es inválido", error);
        }
    }
}
