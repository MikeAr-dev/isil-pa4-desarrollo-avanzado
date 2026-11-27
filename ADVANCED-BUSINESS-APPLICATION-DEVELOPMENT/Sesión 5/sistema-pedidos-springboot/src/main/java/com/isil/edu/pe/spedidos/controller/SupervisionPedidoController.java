package com.isil.edu.pe.spedidos.controller;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteNoDisponibleException;
import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticasRevisionResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.exception.PedidoException;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import com.isil.edu.pe.spedidos.service.PedidoService;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/supervision/pedidos")
public class SupervisionPedidoController {

    private static final Logger log = LoggerFactory.getLogger(SupervisionPedidoController.class);

    private final PedidoService pedidoService;
    private final PedidoRevisionService pedidoRevisionService;
    private final PedidoReporteClient pedidoReporteClient;

    public SupervisionPedidoController(
            PedidoService pedidoService,
            PedidoRevisionService pedidoRevisionService,
            PedidoReporteClient pedidoReporteClient) {
        this.pedidoService = pedidoService;
        this.pedidoRevisionService = pedidoRevisionService;
        this.pedidoReporteClient = pedidoReporteClient;
    }

    @GetMapping
    public String mostrarSupervision(
            @RequestParam(name = "revisadoId", required = false) Long revisadoId,
            @RequestParam(name = "errorMensaje", required = false) String errorMensaje,
            @RequestParam(name = "estadoFiltro", required = false) String estadoFiltro,
            Model model) {

        model.addAttribute("pedidos", pedidoService.listarPedidos());

        if (revisadoId != null) {
            model.addAttribute("revisadoId", revisadoId);
        }
        if (errorMensaje != null && !errorMensaje.isBlank()) {
            model.addAttribute("error", errorMensaje);
        }

        cargarDatosReportes(estadoFiltro, model);
        return "supervision-pedidos";
    }

    @PostMapping("/{id}/revisar")
    public String revisarPedido(
            @PathVariable("id") long id,
            @RequestParam(name = "observacion", required = false) String observacion,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        try {
            pedidoRevisionService.revisarPedido(id, observacion);
            redirectAttributes.addAttribute("revisadoId", id);
            return "redirect:/supervision/pedidos";
        } catch (PedidoException e) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            redirectAttributes.addAttribute("errorMensaje", e.getMessage());
            return "redirect:/supervision/pedidos";
        } catch (RuntimeException e) {
            log.error("Error inesperado al revisar el pedido con ID {}", id, e);
            redirectAttributes.addAttribute(
                    "errorMensaje",
                    "No se pudo completar la revisión del pedido en este momento.");
            return "redirect:/supervision/pedidos";
        }
    }

    private void cargarDatosReportes(String estadoFiltro, Model model) {
        try {
            EstadisticasRevisionResponse estadisticas = pedidoReporteClient.obtenerEstadisticasRevision();
            model.addAttribute("estadisticasRevision", estadisticas);

            if (estadoFiltro != null && !estadoFiltro.isBlank()) {
                String normalizado = estadoFiltro.trim().toUpperCase();
                List<PedidoRevisionResponse> filtrados =
                        pedidoReporteClient.listarRevisionesPorEstado(normalizado);
                model.addAttribute("revisionesFiltradas", filtrados);
                model.addAttribute("estadoFiltro", normalizado);
            } else {
                List<PedidoRevisionResponse> revisados =
                        pedidoReporteClient.listarRevisionesPorEstado("REVISADO");
                model.addAttribute("revisionesFiltradas", revisados);
                model.addAttribute("estadoFiltro", "REVISADO");
            }
            model.addAttribute("reportesDisponibles", true);
        } catch (PedidoReporteNoDisponibleException e) {
            log.warn("pedidos-reportes-service no disponible al cargar supervisión: {}", e.getMessage());
            model.addAttribute("reportesDisponibles", false);
            model.addAttribute(
                    "avisoReportes",
                    "El servicio de reportes y estadísticas no está disponible en este momento.");
        }
    }
}
