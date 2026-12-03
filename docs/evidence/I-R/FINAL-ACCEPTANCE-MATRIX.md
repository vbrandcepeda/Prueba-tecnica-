# Trinity — Matriz final de aceptación

| Requisito | Obligatorio | Backend/API | Frontend | Evidencia | Estado |
|---|---|---|---|---|---|
| Registrar cliente con atributos completos | Sí | `POST /api/v1/customers` | Registro y edición | JUnit, MockMvc, Playwright | PASS |
| Actualizar cliente | Sí | `PUT /api/v1/customers/{id}` | Edición | JUnit, Playwright | PASS |
| Eliminar cliente permitido | Sí | `DELETE /api/v1/customers/{id}` | Eliminación | JUnit | PASS |
| Mayoría de edad | Sí | Validación dominio/API | Validación HTML | JUnit | PASS |
| Identificación única | Sí | Restricción V2 y servicio | Mensaje HTTP | JUnit | PASS |
| Correo válido | Opcional | Bean Validation | Campo email | JUnit | PASS |
| Nombre y apellido mínimo 2 caracteres | Opcional | Bean Validation/dominio | Formulario | JUnit | PASS |
| Crear ahorro/corriente | Sí | `POST /api/v1/accounts` | Nueva cuenta | JUnit, Playwright | PASS |
| Vincular cuenta a cliente existente | Sí | FK V3 y validación | Titular | JUnit | PASS |
| Numeración única, diez dígitos y prefijos | Sí | Secuencia aleatoria controlada y UK | Tabla | JUnit | PASS |
| Estados activa/inactiva/cancelada | Sí | Activación, inactivación, cancelación | Acciones | JUnit | PASS |
| Cancelar solo con saldo cero | Sí | Dominio y restricción | Acción/rechazo | JUnit | PASS |
| Consignación | Sí | `POST /api/v1/transactions/deposits` | Consignación | JUnit, Playwright | PASS |
| Retiro | Sí | `POST /api/v1/transactions/withdrawals` | Retiro | JUnit, Playwright | PASS |
| Transferencia | Sí | `POST /api/v1/transactions/transfers` | Transferencia | JUnit, Playwright | PASS |
| Actualizar saldo y disponible | Sí | Caso de uso y SQL NUMERIC | Listado | JUnit | PASS |
| Movimientos débito/crédito | Sí | V4 y API | Historial | JUnit, Playwright | PASS |
| Extracto por cuenta | Obligación de estados de cuenta | `GET /api/v1/transactions/accounts/{id}/statement` | Estado de cuenta | JUnit | PASS |
| CRUD de transacciones | Sí; el PDF original pide CRUD de clientes, productos y transacciones | Crear: consignación/retiro/transferencia; lectura: lista, movimientos y estados de cuenta; sin lectura por ID, actualización convencional ni eliminación | `TransactionController`; pruebas de servicio/API | Verificación de endpoints | FAIL: cumplimiento literal incompleto |
| Historial inmutable y reversión auditable | Control adicional de integridad | `POST /{operationId}/reverse` crea una compensación; no elimina ni modifica la operación original | JUnit y PostgreSQL Testcontainers | Verificación de compensación | PASS como control contable; no sustituye el CRUD faltante |
| Idempotencia | Endurecimiento adicional | Advisory lock, huella, 409 | Clave estable | JUnit PostgreSQL | PASS |
| Concurrencia administrativa | Endurecimiento adicional | Pessimistic locking | Acciones | JUnit PostgreSQL | PARTIAL |
| Paginación de clientes | Endurecimiento adicional | `GET /customers/search`; filtrado y paginación en memoria | JUnit/MockMvc | Pruebas API | PASS funcional; no es paginación de base de datos |
| Paginación de cuentas y transacciones | No aparece en el PDF original | Los listados API no aceptan página/tamaño | Verificación de controladores | Inspección de rutas | NOT_IMPLEMENTED |
| Rendimiento | Compromiso interno | Benchmark financiero concurrente | Clientes, cuentas, transacciones, extractos y operaciones; 1/10/25/50 usuarios | `../I-FINAL/financial-benchmark.json` | PASS local; no acredita producción |
| Cobertura interna 85/80 | Compromiso interno | Crítica 97.63% líneas (453/464) / 92.25% ramas (131/142); global 93.83% / 86.11% | No aplica | JaCoCo `verify` | PASS |
| Seguridad integral | No confirmado | npm: 0 CVE reportados previamente; Maven: `commons-compress` 1.26.0 en test scope | Puertos loopback; sin autenticación productiva | Auditorías y Compose | PARTIAL; OSV reportó hallazgos en imágenes, sin detalle CVE/paquete y con subtotales inconsistentes |
| Correspondencia runtime-SHA | Sí para release final | Imágenes sin etiqueta de commit Git | Compose local | Inspección Docker / Git | NOT_VERIFIED |
| Reproducibilidad | Sí | Docker Compose y wrapper | Docker Compose/Nginx | Local y CI | PASS |
| JUnit | Sí | 50 backend | Vitest/RTL | Reportes | PASS |
| Git y Docker | Sí | GitHub Actions/Compose | Docker | CI de PR #13 | PASS; dos workflows `verify`, PR permanece en borrador |
| Frontend | Sí | API REST | React/TypeScript | Playwright | PASS |

## Decisión

La reversión queda acreditada como compensación contable y no como actualización/eliminación convencional. El requisito literal de CRUD de transacciones sigue incompleto; requiere decisión de alcance antes de declarar aceptación. El benchmark financiero local pasó con invariantes y 0 errores, pero la aceptación humana sigue pendiente. El análisis OSV reportó hallazgos críticos/altos en las imágenes, sin datos suficientes para validarlos o remediarlos. No se declara GO de producción.

## Evidencia final automatizada

- Backend: 50 pruebas aprobadas por `mvnw verify`.
- Cobertura global JaCoCo: 93.83% líneas (730/778), 86.11% ramas (155/180).
- Cobertura crítica (dominio/aplicación): 97.63% líneas (453/464), 92.25% ramas (131/142).
- Servicios: 98.46% líneas / 95.35% ramas; controladores: 98.25% / 90.00%.
- Frontend: 4 pruebas Vitest aprobadas; lint y build aprobados.
- Playwright: el informe previo registra 2/2 aprobadas; el intento actual se bloqueó antes de abrir la aplicación (`ERR_EMPTY_RESPONSE`). No se generaron nuevos datos E2E; los clientes `Residual*` preexistentes se conservaron.
- Total confirmado en esta recuperación: 54 (50 JUnit + 4 Vitest); el E2E 2/2 es evidencia previa y el intento actual quedó bloqueado antes de navegar.
- Benchmark financiero: 1,204 solicitudes, 0 errores HTTP; 172 depósitos, 172 retiros y 172 transferencias exitosas acumuladas en los cuatro niveles.
- Extracto por cuenta: implementado y probado.
- Concurrencia idempotente y cancelación concurrente: probadas con PostgreSQL.
- Rollback intermedio: probado mediante fallo SQL controlado.
- Docker Compose sigue activo; PostgreSQL/backend saludables y el browser compartido muestra el frontend. El Playwright local no pudo conectar al puerto publicado.
- Escaneo alternativo OSV: backend 12 hallazgos, frontend 159, PostgreSQL 88; incluye críticos/altos, pero faltan CVE y paquetes afectados y los subtotales no cuadran. Gate de imágenes bloqueado.
- CI del PR #13: ambos workflows `verify` posteriores al push finalizaron en PASS (runs 47007318041 y 47007356038); el PR sigue en borrador, sin merge.
- Aceptación humana: pendiente; no publicar `v1.0.0` sin aprobación expresa.
