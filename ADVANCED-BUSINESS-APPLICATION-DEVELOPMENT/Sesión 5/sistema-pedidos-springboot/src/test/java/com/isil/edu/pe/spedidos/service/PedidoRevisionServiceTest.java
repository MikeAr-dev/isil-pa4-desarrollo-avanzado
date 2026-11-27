package com.isil.edu.pe.spedidos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.isil.edu.pe.spedidos.exception.PedidoException;
import com.isil.edu.pe.spedidos.repository.PedidoRevisionJdbcRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PedidoRevisionServiceTest {

    @Mock
    private PedidoRevisionJdbcRepository revisionRepository;

    @InjectMocks
    private PedidoRevisionService pedidoRevisionService;

    @Test
    void revisarPedido_debeConfirmarAmbasEscriturasCuandoPedidoExisteYPendiente() {
        // Arrange
        long pedidoId = 10L;
        String observacion = "Pedido verificado correctamente";
        when(revisionRepository.existePedido(pedidoId)).thenReturn(true);
        when(revisionRepository.estaRevisado(pedidoId)).thenReturn(false);
        when(revisionRepository.existeRevision(pedidoId)).thenReturn(false);
        when(revisionRepository.marcarPedidoComoRevisado(pedidoId)).thenReturn(1);
        when(revisionRepository.insertarRevision(eq(pedidoId), eq(observacion), any(LocalDateTime.class)))
                .thenReturn(1);

        // Act
        pedidoRevisionService.revisarPedido(pedidoId, observacion);

        // Assert
        InOrder orden = inOrder(revisionRepository);
        orden.verify(revisionRepository).marcarPedidoComoRevisado(pedidoId);
        orden.verify(revisionRepository)
                .insertarRevision(eq(pedidoId), eq(observacion), any(LocalDateTime.class));
    }

    @Test
    void revisarPedido_debePropagarExcepcionCuandoFallaLaSegundaEscritura() {
        // Arrange
        long pedidoId = 15L;
        String observacion = "Falla al insertar trazabilidad";
        when(revisionRepository.existePedido(pedidoId)).thenReturn(true);
        when(revisionRepository.estaRevisado(pedidoId)).thenReturn(false);
        when(revisionRepository.existeRevision(pedidoId)).thenReturn(false);
        when(revisionRepository.marcarPedidoComoRevisado(pedidoId)).thenReturn(1);
        when(revisionRepository.insertarRevision(eq(pedidoId), eq(observacion), any(LocalDateTime.class)))
                .thenThrow(new RuntimeException("Error simulado al insertar en pedido_revision"));

        // Act & Assert
        assertThrows(
                RuntimeException.class,
                () -> pedidoRevisionService.revisarPedido(pedidoId, observacion));
        verify(revisionRepository).marcarPedidoComoRevisado(pedidoId);
    }

    @Test
    void revisarPedido_debeRechazarCuandoPedidoYaFueRevisado() {
        // Arrange
        long pedidoId = 20L;
        when(revisionRepository.existePedido(pedidoId)).thenReturn(true);
        when(revisionRepository.estaRevisado(pedidoId)).thenReturn(true);

        // Act & Assert
        PedidoException ex = assertThrows(
                PedidoException.class,
                () -> pedidoRevisionService.revisarPedido(pedidoId, "Segunda revisión"));
        assertEquals("El pedido con ID 20 ya fue revisado anteriormente.", ex.getMessage());
        verify(revisionRepository, never()).marcarPedidoComoRevisado(pedidoId);
        verify(revisionRepository, never()).insertarRevision(any(Long.class), any(), any());
    }

    @Test
    void revisarPedido_debeRechazarCuandoObservacionEstaVaciaOIdInvalido() {
        // Arrange & Act & Assert
        assertThrows(
                PedidoException.class,
                () -> pedidoRevisionService.revisarPedido(0L, "Observación válida"));
        assertThrows(
                PedidoException.class,
                () -> pedidoRevisionService.revisarPedido(1L, "   "));
        verify(revisionRepository, never()).marcarPedidoComoRevisado(any(Long.class));
    }
}
