<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Supervisión de Pedidos - ISIL</title>
    <c:url var="cssUrl" value="/assets/css/app.css"/>
    <link rel="stylesheet" href="${cssUrl}">
</head>
<body>
<div class="contenedor">
    <header class="cabecera">
        <div>
            <p class="eyebrow">Spring MVC · Spring JDBC · Transaccionalidad Local</p>
            <h1>Supervisión y revisión de pedidos</h1>
            <p class="subtitulo">
                Actualiza el estado de revisión y registra la trazabilidad en MySQL dentro de una sola transacción.
            </p>
        </div>

        <div class="acciones-cabecera">
            <c:url var="pedidosUrl" value="/pedidos"/>
            <a href="${pedidosUrl}" class="boton-link boton-link-secundario">
                <span aria-hidden="true">←</span>
                Volver a pedidos
            </a>

            <c:url var="reporteUrl" value="/reportes/pedidos"/>
            <a href="${reporteUrl}" class="boton-link boton-link-primario">
                Ver reportes
            </a>

            <c:url var="logoutUrl" value="/logout"/>
            <form method="post" action="${logoutUrl}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                <button type="submit">Cerrar sesión</button>
            </form>
        </div>
    </header>

    <section class="tarjeta">
        <c:if test="${not empty error}">
            <div class="alerta error">
                <c:out value="${error}"/>
            </div>
        </c:if>

        <c:if test="${not empty revisadoId}">
            <div class="alerta exito">
                Pedido #<c:out value="${revisadoId}"/> marcado como revisado y registrado en trazabilidad.
            </div>
        </c:if>

        <h2>Pedidos para supervisión</h2>
        <div class="tabla-scroll">
            <table>
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Cliente</th>
                    <th>Producto</th>
                    <th>Total</th>
                    <th>Estado de revisión</th>
                    <th>Acción de revisión</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="pedido" items="${pedidos}">
                    <tr>
                        <td><c:out value="${pedido.id}"/></td>
                        <td><c:out value="${pedido.cliente}"/></td>
                        <td><c:out value="${pedido.productoNombre}"/></td>
                        <td>
                            S/
                            <fmt:formatNumber
                                    value="${pedido.total}"
                                    minFractionDigits="2"
                                    maxFractionDigits="2"/>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${pedido.revisado}">
                                    <strong>REVISADO</strong>
                                </c:when>
                                <c:otherwise>
                                    <span>PENDIENTE</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${pedido.revisado}">
                                    <span>Ya revisado</span>
                                </c:when>
                                <c:otherwise>
                                    <c:url var="revisarUrl" value="/supervision/pedidos/${pedido.id}/revisar"/>
                                    <form method="post" action="${revisarUrl}">
                                        <input type="hidden"
                                               name="${_csrf.parameterName}"
                                               value="${_csrf.token}">
                                        <input type="text"
                                               name="observacion"
                                               maxlength="255"
                                               placeholder="Observación de revisión"
                                               required>
                                        <button type="submit">Marcar revisado</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>

                <c:if test="${empty pedidos}">
                    <tr>
                        <td colspan="6" class="sin-datos">No hay pedidos registrados para supervisar.</td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </section>
    <section class="tarjeta">
            <h2>Resumen estadístico de revisión (pedidos-reportes-service)</h2>

            <c:if test="${not empty avisoReportes}">
                <div class="alerta error">
                    <c:out value="${avisoReportes}"/>
                </div>
            </c:if>

            <c:if test="${reportesDisponibles and not empty estadisticasRevision}">
                <div class="tabla-scroll">
                    <table>
                        <thead>
                        <tr>
                            <th>Total pedidos</th>
                            <th>Total revisados</th>
                            <th>Total pendientes</th>
                            <th>% Revisado</th>
                        </tr>
                        </thead>
                        <tbody>
                        <tr>
                            <td><c:out value="${estadisticasRevision.totalPedidos}"/></td>
                            <td><c:out value="${estadisticasRevision.totalRevisados}"/></td>
                            <td><c:out value="${estadisticasRevision.totalPendientes}"/></td>
                            <td>
                                <fmt:formatNumber value="${estadisticasRevision.porcentajeRevisado}"
                                                  minFractionDigits="2" maxFractionDigits="2"/>%
                            </td>
                        </tr>
                        </tbody>
                    </table>
                </div>
            </c:if>
        </section>

        <section class="tarjeta">
            <h2>Trazabilidad por estado de revisión</h2>

            <c:url var="supervisionUrl" value="/supervision/pedidos"/>
            <form method="get" action="${supervisionUrl}">
                <label>
                    Estado
                    <select name="estadoFiltro">
                        <option value="REVISADO" ${estadoFiltro eq 'REVISADO' ? 'selected' : ''}>REVISADO</option>
                        <option value="PENDIENTE" ${estadoFiltro eq 'PENDIENTE' ? 'selected' : ''}>PENDIENTE</option>
                    </select>
                </label>
                <button type="submit">Consultar estado</button>
            </form>

            <c:if test="${reportesDisponibles}">
                <div class="tabla-scroll">
                    <table>
                        <thead>
                        <tr>
                            <th>Pedido ID</th>
                            <th>Cliente</th>
                            <th>Producto</th>
                            <th>Total</th>
                            <th>Estado</th>
                            <th>Observación</th>
                            <th>Fecha revisión</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="item" items="${revisionesFiltradas}">
                            <tr>
                                <td><c:out value="${item.pedidoId}"/></td>
                                <td><c:out value="${item.cliente}"/></td>
                                <td><c:out value="${item.productoNombre}"/></td>
                                <td>
                                    S/
                                    <fmt:formatNumber value="${item.total}"
                                                      minFractionDigits="2" maxFractionDigits="2"/>
                                </td>
                                <td><c:out value="${item.estadoRevision}"/></td>
                                <td><c:out value="${empty item.observacion ? '-' : item.observacion}"/></td>
                                <td><c:out value="${empty item.fechaRevision ? '-' : item.fechaRevision}"/></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty revisionesFiltradas}">
                            <tr>
                                <td colspan="7" class="sin-datos">
                                    No hay pedidos en estado <c:out value="${estadoFiltro}"/>.
                                </td>
                            </tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </c:if>
        </section>
</div>
</body>
</html>
