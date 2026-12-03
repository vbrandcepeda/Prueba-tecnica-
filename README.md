# Trinity Banking Core

Proyecto de prueba técnica para una entidad financiera. El producto se construye de manera incremental: primero una fundación ejecutable y verificable, después los dominios de clientes, cuentas y operaciones financieras.

## Estado

El tag `v0.9.0-rc.3` se conserva. PR #14 quedó integrado en `develop` (`0013b005e1f9b0d73aad45b880ce34fa47055ba2`) y su CI posterior al merge pasó (run `47135417265`). I-07 continúa con la limpieza, documentación y validación del candidato final. La decisión D-01 sobre CRUD financiero y la aceptación humana siguen pendientes; no se declara `v1.0.0` ni se integra en `main` sin esos gates.

## Arquitectura objetivo

- Monolito modular en Java.
- Spring Boot, PostgreSQL, Flyway y Docker Compose.
- Puertos y adaptadores para los módulos funcionales.
- Migraciones controladas por Flyway; I-02 agrega V2 sin modificar V1.

## Gestión de clientes (I-02)

La API CRUD está disponible en `/api/v1/customers`:

| Método | Ruta | Resultado |
|---|---|---|
| `POST` | `/api/v1/customers` | Crea y devuelve el cliente con `Location` |
| `GET` | `/api/v1/customers/{id}` | Consulta un cliente por UUID |
| `GET` | `/api/v1/customers` | Lista clientes |
| `PUT` | `/api/v1/customers/{id}` | Actualiza un cliente |
| `DELETE` | `/api/v1/customers/{id}` | Elimina un cliente |

El cuerpo de creación y actualización contiene `identificationType`, `identificationNumber`, `firstNames`, `lastName`, `email` (opcional) y `birthDate` (`YYYY-MM-DD`). Se rechazan menores de edad, identificaciones duplicadas y nombres/apellidos de menos de dos caracteres. El correo se valida cuando se proporciona. `id`, `createdAt` y `updatedAt` son generados por el sistema.

Los endpoints aparecen en Swagger (`/swagger-ui.html`) y OpenAPI (`/v3/api-docs`). La eliminación se bloquea con HTTP 409 cuando el cliente ya tiene cuentas vinculadas; PostgreSQL también la protege mediante FK restrictiva.

## Gestión de cuentas (I-03)

| Método | Ruta | Resultado |
|---|---|---|
| `POST` | `/api/v1/accounts` | Crea cuenta de ahorro o corriente para un cliente existente |
| `GET` | `/api/v1/accounts/{id}` | Consulta una cuenta |
| `GET` | `/api/v1/accounts/customer/{customerId}` | Lista las cuentas del cliente |
| `GET` | `/api/v1/accounts` | Lista todas las cuentas para la interfaz administrativa |
| `PUT` | `/api/v1/accounts/{id}` | Actualiza únicamente la exención GMF |
| `POST` | `/api/v1/accounts/{id}/activate` | Activa una cuenta inactiva |
| `POST` | `/api/v1/accounts/{id}/inactivate` | Inactiva una cuenta activa |
| `POST` | `/api/v1/accounts/{id}/cancel` | Cancela solo con saldo cero |

Los números son únicos, tienen diez dígitos y usan el prefijo `53` para ahorro y `33` para corriente. Los saldos usan `BigDecimal`/`NUMERIC(19,2)` y no pueden modificarse mediante la API administrativa: solo las operaciones financieras validadas registran movimientos y alteran saldos.

## Transacciones financieras (I-04)

| Método | Ruta | Resultado |
|---|---|---|
| `POST` | `/api/v1/transactions/deposits` | Consigna fondos |
| `POST` | `/api/v1/transactions/withdrawals` | Retira fondos |
| `POST` | `/api/v1/transactions/transfers` | Transfiere entre dos cuentas |
| `GET` | `/api/v1/transactions` | Lista operaciones |
| `GET` | `/api/v1/transactions/accounts/{accountId}/movements` | Consulta movimientos |
| `POST` | `/api/v1/transactions/{operationId}/corrections` | Registra una corrección compensatoria y vinculada |
| `POST` | `/api/v1/transactions/{operationId}/reverse` | Registra una reversión auditable |

Las solicitudes usan `amount` con hasta dos decimales y pueden incluir `idempotencyKey`. Las operaciones confirmadas se conservan como registros append-only; sus correcciones y reversiones se registran mediante compensaciones vinculadas, sin sobrescribir ni borrar el historial. La equivalencia de estos flujos con CRUD convencional sigue pendiente de aprobación D-01.

## Seguridad local

Las rutas administrativas requieren una sesión autenticada de operador y CSRF. Las contraseñas se generan y guardan solo en `.env` (ignorado por Git). Para configurar valores ausentes, usa `.\scripts\generate-local-credentials.ps1`; para rotar exclusivamente la contraseña del operador usa el procedimiento de [demostración](docs/delivery/DEMO-GUIDE.md). No compartas la salida de `.\scripts\show-demo-credentials.ps1`.

## Frontend administrativo (I-05)

La interfaz React/TypeScript está disponible en `http://127.0.0.1:5173`.

- Dashboard con clientes, cuentas activas, saldo total y operaciones.
- Registro y eliminación de clientes.
- Creación de cuentas de ahorro y corriente.
- Consignaciones, retiros y transferencias.
- Historial real de operaciones.
- Validaciones visibles, mensajes de éxito/error y confirmación antes de eliminar.
- Diseño adaptable y navegación administrativa coherente con los prototipos SVG.

Nginx sirve el build frontend y proxifica `/api` hacia el backend dentro de Compose. No se usan datos simulados como sustituto de las operaciones.

## Arranque local

Requiere Docker Desktop activo. Desde la raíz:

```powershell
.\scripts\generate-local-credentials.ps1
docker compose up --build -d --wait
Invoke-RestMethod http://localhost:8088/actuator/health
```

La respuesta esperada es `status: UP`. Swagger estará disponible en `http://localhost:8088/swagger-ui.html`.

Para detener el entorno conservando los datos locales:

```powershell
docker compose down
```

Para verificar backend y PostgreSQL en pruebas automatizadas:

```powershell
.\backend\mvnw.cmd -f .\backend\pom.xml clean verify
```

En Linux y GitHub Actions el equivalente es `./backend/mvnw -f backend/pom.xml clean verify`. El pipeline también construye Compose, consulta Health/OpenAPI y ejecuta las pruebas Playwright aisladas. Para el frontend, ejecuta `npm ci`, `npm run lint`, `npm test` y `npm run build` desde `frontend`. Windows CI verifica todos los scripts PowerShell con el parser 5.1 y prueba la rotación sin imprimir credenciales.

## Desarrollo

El selector versionado permite relacionar requisitos, componentes, pruebas y evidencia. Los contratos HTTP están en `docs/api/REST-CONVENTIONS.md` y el diseño de Clientes en `docs/domain/CLIENTS-DESIGN.md`.

No se versionan secretos. El enunciado original se incluye únicamente como fuente interna de trazabilidad de esta prueba.
