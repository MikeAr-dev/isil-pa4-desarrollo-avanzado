package com.isil.edu.pe.pedidos.reportes.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.repository.PedidoReporteJdbcRepository;
import com.isil.edu.pe.pedidos.reportes.service.impl.PedidoReporteServiceImpl;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PedidoReporteServiceRevisionTest {

    @Mock
    private PedidoReporteJdbcRepository jdbcRepository;

    @InjectMocks
    private PedidoReporteServiceImpl service;

    @Test
    void listarRevisionesPorEstado_debeConsultarFalseCuandoEstadoEsPendiente() {
        // Arrange & Act
        service.listarRevisionesPorEstado("PENDIENTE");

        // Assert
        verify(jdbcRepository).listarPedidosConRevisionPorEstado(false);
    }

    @Test
    void listarRevisionesPorEstado_debeLanzarExcepcionCuandoEstadoEsInvalido() {
        // Arrange & Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> service.listarRevisionesPorEstado("DESCONOCIDO"));
    }

    @Test
    void obtenerEstadisticasRevision_debeRetornarDatosDelRepositorio() {
        // Arrange
        EstadisticasRevisionDto esperado = new EstadisticasRevisionDto(
                4L, 2L, 2L, new BigDecimal("50.00"));
        when(jdbcRepository.obtenerEstadisticasRevision()).thenReturn(esperado);

        // Act
        EstadisticasRevisionDto resultado = service.obtenerEstadisticasRevision();

        // Assert
        assertEquals(esperado, resultado);
        verify(jdbcRepository).obtenerEstadisticasRevision();
    }
}