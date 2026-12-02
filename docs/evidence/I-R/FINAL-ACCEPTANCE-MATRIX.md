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
| No crear ni eliminar historial financiero | Inmutabilidad financiera | Sin endpoints DML de movimientos | Sin edición histórica | Diseño | PASS |
| Idempotencia | Endurecimiento adicional | Advisory lock, huella, 409 | Clave estable | JUnit PostgreSQL | PASS |
| Concurrencia administrativa | Endurecimiento adicional | Pessimistic locking | Acciones | JUnit PostgreSQL | PARTIAL |
| Rendimiento | No confirmado | Sin carga | Sin paginación masiva | Pendiente | NOT_VERIFIED |
| Seguridad integral | No confirmado | Revisión limitada | Sin autenticación productiva | Pendiente | PARTIAL |
| Reproducibilidad | Sí | Docker Compose y wrapper | Docker Compose/Nginx | Local y CI | PASS |
| JUnit | Sí | 30 backend | Vitest/RTL | Reportes | PASS |
| Git y Docker | Sí | GitHub Actions/Compose | Docker | CI | PASS |
| Frontend | Sí | API REST | React/TypeScript | Playwright | PASS |

## Decisión

GATE-05-R2 cubre los defectos críticos y la mayoría de los requisitos obligatorios. Persisten rendimiento, carga de 50 usuarios, autenticación productiva y paginación masiva como mejoras no acreditadas; no se declaran como GO de producción.

## Evidencia final automatizada

- Backend: 33 pruebas Maven aprobadas.
- Frontend: 4 pruebas Vitest aprobadas.
- Playwright: 2 pruebas aprobadas, incluido el circuito financiero real.
- Total acreditado: 39 pruebas.
- Extracto por cuenta: implementado y probado.
- Concurrencia idempotente y cancelación concurrente: probadas con PostgreSQL.
- Rollback intermedio: probado mediante fallo SQL controlado.
