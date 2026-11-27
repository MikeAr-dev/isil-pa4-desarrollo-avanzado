package com.isil.edu.pe.spedidos.service;

import com.isil.edu.pe.spedidos.exception.PedidoException;
import com.isil.edu.pe.spedidos.repository.PedidoRevisionJdbcRepository;
import java.time.LocalDateTime;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio transaccional para revisar pedidos y registrar su trazabilidad en MySQL.
 */
@Service
public class PedidoRevisionService {

    private final PedidoRevisionJdbcRepository revisionRepository;

    public PedidoRevisionService(PedidoRevisionJdbcRepository revisionRepository) {
        this.revisionRepository = revisionRepository;
    }

    @Transactional
    public void revisarPedido(long pedidoId, String observacion) {
        if (pedidoId <= 0) {
            throw new PedidoException("El ID del pedido debe ser mayor que cero.");
        }
        if (observacion == null || observacion.isBlank()) {
            throw new PedidoException("La observación de revisión es obligatoria.");
        }

        String observacionLimpia = observacion.trim();

        if (!revisionRepository.existePedido(pedidoId)) {
            throw new PedidoException("No se encontró el pedido con ID: " + pedidoId);
        }

        if (revisionRepository.estaRevisado(pedidoId) || revisionRepository.existeRevision(pedidoId)) {
            throw new PedidoException("El pedido con ID " + pedidoId + " ya fue revisado anteriormente.");
        }

        int actualizados = revisionRepository.marcarPedidoComoRevisado(pedidoId);
        if (actualizados != 1) {
            throw new PedidoException("No fue posible actualizar el estado de revisión del pedido con ID: " + pedidoId);
        }

        try {
            int insertados = revisionRepository.insertarRevision(pedidoId, observacionLimpia, LocalDateTime.now());
            if (insertados != 1) {
                throw new PedidoException("No fue posible registrar la trazabilidad de revisión para el pedido con ID: " + pedidoId);
            }
        } catch (DuplicateKeyException ex) {
            throw new PedidoException("Ya existe una revisión registrada para el pedido con ID: " + pedidoId, ex);
        }
    }
}
