package cl.duoc.ferreteria_boletas.dto;

import cl.duoc.ferreteria_boletas.model.Boleta;
import java.util.UUID;

public record CompraResponse(UUID operacionId, String estado, Boleta boleta, String mensaje) {}
