package com.isil.edu.pe.spedidos.client.reportes;

import com.isil.edu.pe.spedidos.client.reportes.dto.*;

import java.util.List;

public interface PedidoReporteClient {

  ResumenPedidosResponse obtenerResumen();

  List<PedidoReporteResponse> buscarPorCliente(String cliente);

  List<ProductoVendidoResponse> listarProductosMasVendidos();

  List<PedidoRevisionResponse> listarRevisionesPorEstado(String estado);

  EstadisticasRevisionResponse obtenerEstadisticasRevision();

}
