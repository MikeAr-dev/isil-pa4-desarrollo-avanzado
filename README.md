# Sistema de Pedidos y Supervisión Operativa (PA4 - Desarrollo Avanzado de Aplicaciones Empresariales)

Evolución integral de la arquitectura empresarial multi-servicio basada en **Spring Boot**, **Spring MVC**, **Spring Security**, **Spring JDBC (`JdbcTemplate`)**, **REST (`RestClient`)** y **MySQL**, incorporando el flujo transaccional de revisión operativa de pedidos y su integración con el servicio independiente de reportes.

---

## 1. Arquitectura de Servicios

El ecosistema está compuesto por tres aplicaciones independientes que colaboran sobre una base de datos relacional compartida (`pedidosdb`):

| Servicio | Puerto | Context Path | Responsabilidad Principal |
| :--- | :---: | :--- | :--- |
| **`sistema-pedidos-springboot`** | `8081` | `/sistema-pedidos` | Aplicación web principal (Spring MVC + JSP + Spring Security). Gestiona el registro de pedidos, la supervisión operativa, transacciones locales JDBC (`@Transactional`) y consumo REST. |
| **`inventario-service`** | `8082` | `/inventario-service` | Microservicio proveedor del catálogo de productos, precios vigentes y disponibilidad de stock. |
| **`pedidos-reportes-service`** | `8083` | `/pedidos-reportes-service` | Servicio REST de lectura y analítica (Spring JDBC). Expone consultas filtradas por estado de revisión y estadísticas consolidadas en formato JSON. |

### Flujo de Interacción
1. **Registro de Pedidos:** `Navegador -> Spring Security (CSRF) -> PedidoController -> PedidoService -> RestClient (8082) -> MySQL (pedido)`
2. **Revisión Operativa (Escritura Transaccional):** `Navegador -> Spring Security (CSRF) -> SupervisionPedidoController -> PedidoRevisionService (@Transactional) -> PedidoRevisionJdbcRepository -> MySQL (UPDATE pedido + INSERT pedido_revision)`
3. **Consulta de Trazabilidad y Estadísticas:** `SupervisionPedidoController / PedidoReporteWebController -> PedidoReporteRestClient -> HTTP (8083) -> PedidoApiController -> PedidoReporteService -> PedidoReporteJdbcRepository -> MySQL`

---

## 2. Requisitos Previos

* **Java JDK:** Versión 17 o superior (compatible con Spring Boot 4.x).
* **Apache Maven:** Versión 3.9+ (o Maven Wrapper `./mvnw`).
* **Base de Datos:** MySQL Server 8.0+ ejecutándose en `localhost:3306`.
* **Navegador Web / Cliente HTTP:** Chrome, Edge, Brave, Postman o `curl`.

---

## 3. Configuración de Base de Datos (MySQL)

Antes de iniciar los servicios, asegúrate de crear la base de datos `pedidosdb` y aplicar la evolución del esquema para soportar la revisión operativa y su trazabilidad:

```sql
CREATE DATABASE IF NOT EXISTS pedidosdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE pedidosdb;

-- 1. Evolución de la tabla pedido
ALTER TABLE pedido
  ADD COLUMN revisado BOOLEAN NOT NULL DEFAULT FALSE;

-- 2. Nueva tabla de trazabilidad de revisiones con integridad referencial y unicidad
CREATE TABLE IF NOT EXISTS pedido_revision (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  pedido_id BIGINT NOT NULL UNIQUE,
  observacion VARCHAR(255) NOT NULL,
  fecha_revision DATETIME NOT NULL,
  CONSTRAINT fk_pedido_revision_pedido
    FOREIGN KEY (pedido_id) REFERENCES pedido(id)
    ON DELETE RESTRICT
    ON UPDATE CASCADE
);
```

---

## 4. Externalización de Credenciales y Variables de Entorno

Las credenciales de base de datos y las URLs de integración no están codificadas en duro en el repositorio; se inyectan mediante variables de entorno con valores por defecto seguros para entorno local:

| Variable de Entorno | Descripción | Valor por Defecto / Ejemplo |
| :--- | :--- | :--- |
| `DB_URL` | Cadena de conexión JDBC hacia MySQL | `jdbc:mysql://localhost:3306/pedidosdb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Lima` |
| `DB_USERNAME` | Usuario de conexión a MySQL | `root` |
| `DB_PASSWORD` | Contraseña de conexión a MySQL *(definir localmente)* | `<tu_password_mysql>` |
| `INVENTARIO_API_BASE_URL` | URL base de `inventario-service` | `http://localhost:8082/inventario-service/api/v1/productos` |
| `PEDIDO_REPORTES_API_BASE_URL` | URL base de `pedidos-reportes-service` | `http://localhost:8083/pedidos-reportes-service/api/v1/pedidos` |

### Ejemplo de configuración en terminal (PowerShell / Windows)
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="tu_password_local"
```

### Ejemplo de configuración en terminal (Linux / macOS / Git Bash)
```bash
export DB_USERNAME="root"
export DB_PASSWORD="tu_password_local"
```

---

## 5. Orden de Arranque de los Servicios

Para evitar errores de conexión durante el inicio, levanta los componentes en el siguiente orden:

1. **MySQL Server** (puerto `3306` con esquema `pedidosdb` actualizado).
2. **`inventario-service`** (puerto `8082`):
   ```bash
   cd "Sesión 5/inventario-service"
   mvn spring-boot:run
   ```
3. **`pedidos-reportes-service`** (puerto `8083`):
   ```bash
   cd "Sesión 12/pedidos-reportes-service"
   mvn spring-boot:run
   ```
4. **`sistema-pedidos-springboot`** (puerto `8081`):
   ```bash
   cd "Sesión 5/sistema-pedidos-springboot"
   mvn spring-boot:run
   ```

---

## 6. Usuarios y roles de laboratorio

| Usuario | Contraseña de laboratorio | Rol | Permisos principales |
| :--- | :--- | :--- | :--- |
| `operador` | `OperadorDemo2026!` | `ROLE_OPERADOR` | Registrar pedidos y ejecutar revisiones (`POST /supervision/pedidos/{id}/revisar`) con protección CSRF activa |
| `consulta` | `ConsultaDemo2026!` | `ROLE_CONSULTA` | Consultar vistas y reportes permitidos; bloqueado en escrituras protegidas (`403 Forbidden`) |
---

## 7. Rutas Web y Endpoints REST

### A. Rutas Web en `sistema-pedidos-springboot` (`http://localhost:8081/sistema-pedidos`)
* `GET /login` — Formulario de autenticación.
* `GET /pedidos` — Listado de pedidos y formulario de registro.
* `POST /pedidos` — Creación de pedido (requiere rol `OPERADOR` y token CSRF).
* `GET /supervision/pedidos` — Panel de supervisión operativa, resumen estadístico y filtro de trazabilidad (`PENDIENTE` / `REVISADO`).
* `POST /supervision/pedidos/{id}/revisar` — Ejecuta la revisión transaccional (`UPDATE pedido` + `INSERT pedido_revision`) siguiendo el patrón **PRG (Post-Redirect-Get)**.
* `GET /reportes/pedidos` — Vista web de reportes consolidados.

### B. Endpoints REST en `pedidos-reportes-service` (`http://localhost:8083/pedidos-reportes-service/api/v1/pedidos`)
* `GET /revisiones?estado=PENDIENTE` — Lista los pedidos pendientes de revisión.
* `GET /revisiones?estado=REVISADO` — Lista los pedidos revisados junto con su observación y fecha de revisión.
* `GET /estadisticas/revisiones` — Devuelve el resumen estadístico global de revisiones.

#### Ejemplos de Respuesta JSON

**1. `GET /pedidos-reportes-service/api/v1/pedidos/revisiones?estado=REVISADO`**
```json
[
  {
    "pedidoId": 14,
    "cliente": "Rosa",
    "productoCodigo": "MON-001",
    "productoNombre": "Monitor",
    "total": 5100.00,
    "revisado": true,
    "estadoRevision": "REVISADO",
    "observacion": "Pedido verificado conforme con inventario",
    "fechaRevision": "2026-11-26T22:05:14"
  }
]
```

**2. `GET /pedidos-reportes-service/api/v1/pedidos/estadisticas/revisiones`**
```json
{
  "totalPedidos": 14,
  "totalRevisados": 1,
  "totalPendientes": 13,
  "porcentajeRevisado": 7.14
}
```

**3. Error de validación (`GET /pedidos-reportes-service/api/v1/pedidos/revisiones?estado=INVALIDO` - HTTP `400 Bad Request`)**
```json
{
  "error": "El parámetro 'estado' debe ser PENDIENTE o REVISADO."
}
```

---

## 8. Ejecución de Pruebas Automatizadas

Ambos proyectos Spring Boot cuentan con pruebas automatizadas implementadas con **JUnit 5**, **Mockito** y **H2 en memoria** aplicando el patrón **AAA (Arrange - Act - Assert)**:

### Ejecutar pruebas en `sistema-pedidos-springboot`
```bash
cd "Sesión 5/sistema-pedidos-springboot"
mvn test
```
*Cobertura principal:*
* `PedidoRevisionServiceTest`: Verifica el commit cuando ambas escrituras tienen éxito, la propagación de excepciones ante fallos en la segunda escritura, el rechazo de revisiones duplicadas y validaciones de entrada.
* `PedidoRevisionRollbackIntegrationTest`: Prueba de integración con base de datos embebida H2 y `DataSourceTransactionManager` que demuestra el **rollback real** del `UPDATE` en `pedido` cuando falla el `INSERT` en `pedido_revision`.
* `PedidoReporteRestClientTest`: Valida la captura controlada de fallos HTTP/red (`PedidoReporteNoDisponibleException`) cuando `pedidos-reportes-service` (`8083`) no está disponible.
* `PedidoSecurityIntegrationTest`: Comprueba restricciones por rol y validación de tokens CSRF.

### Ejecutar pruebas en `pedidos-reportes-service`
```bash
cd "Sesión 12/pedidos-reportes-service"
mvn test
```
*Cobertura principal:*
* `PedidoReporteServiceRevisionTest`: Valida el filtrado por estado (`PENDIENTE` / `REVISADO`), rechazo de estados inválidos y cálculo de estadísticas de revisión.

---

## 9. Limitaciones Conocidas y Alcance Técnico

1. **Consistencia Eventual entre Servicios:** `sistema-pedidos-springboot` y `pedidos-reportes-service` comparten la instancia de MySQL (`pedidosdb`), pero se comunican vía HTTP REST síncrono (`RestClient`) sin mensajería asíncrona ni transacciones distribuidas (2PC).
2. **Degradación Controlada:** Si `pedidos-reportes-service` (`8083`) se encuentra detenido o inaccesible, la vista `/supervision/pedidos` degrada suavemente la sección de estadísticas/trazabilidad mostrando un mensaje informativo al usuario, manteniendo operativa la revisión local de pedidos sin exponer trazas técnicas (`stacktraces`).
3. **Autenticación en Laboratorio:** Los usuarios de prueba (`operador` y `consulta`) están configurados en memoria mediante Spring Security para fines académicos y de demostración.