package com.isil.edu.pe.pedidos.reportes.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PedidoRevisionItemDto(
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