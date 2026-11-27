package com.isil.edu.pe.spedidos.client.reportes;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@ExtendWith(MockitoExtension.class)
class PedidoReporteRestClientTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec requestHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private PedidoReporteRestClient cliente;

    @BeforeEach
    void setUp() {
        cliente = new PedidoReporteRestClient(
                restClient, "http://localhost:8083/pedidos-reportes-service/api/v1/pedidos");
    }

    @Test
    void obtenerEstadisticasRevision_debeLanzarExcepcionControladaCuandoServicioEstaCaido() {
        // Arrange
        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.accept(any())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(any(Class.class)))
                .thenThrow(new ResourceAccessException("Connection refused"));

        // Act & Assert
        PedidoReporteNoDisponibleException ex = assertThrows(
                PedidoReporteNoDisponibleException.class,
                () -> cliente.obtenerEstadisticasRevision());
        assertTrue(ex.getMessage().contains("8083"));
    }
}
