package com.isil.edu.pe.spedidos.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Repositorio JDBC para la revisión y trazabilidad de pedidos.
 */
@Repository
public class PedidoRevisionJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public PedidoRevisionJdbcRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existePedido(long pedidoId) {
        String sql = "SELECT COUNT(*) FROM pedido WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, pedidoId);
        return count != null && count > 0;
    }

    public boolean estaRevisado(long pedidoId) {
        String sql = "SELECT revisado FROM pedido WHERE id = ?";
        Boolean revisado = jdbcTemplate.queryForObject(sql, Boolean.class, pedidoId);
        return Boolean.TRUE.equals(revisado);
    }

    public boolean existeRevision(long pedidoId) {
        String sql = "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, pedidoId);
        return count != null && count > 0;
    }

    public int marcarPedidoComoRevisado(long pedidoId) {
        String sql = "UPDATE pedido SET revisado = ? WHERE id = ? AND revisado = ?";
        return jdbcTemplate.update(sql, true, pedidoId, false);
    }

    public int insertarRevision(long pedidoId, String observacion, LocalDateTime fechaRevision) {
        String sql = "INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision) VALUES (?, ?, ?)";
        return jdbcTemplate.update(sql, pedidoId, observacion, Timestamp.valueOf(fechaRevision));
    }
}
