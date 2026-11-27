package com.isil.edu.pe.spedidos.client.reportes.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PedidoRevisionResponse(
        Long pedidoId,
        String cliente,
        String productoCodigo,
        String productoNombre,
        BigDecimal total,
        LocalDateTime fechaPedido,
        boolean revisado,
        String estadoRevision,
        String observacion,
        LocalDateTime fechaRevision
) {
}
