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
| CRUD de transacciones | Sí; el PDF original pide CRUD de clientes, productos y transacciones | Crear y consultar lista/detalle; corregir mediante compensación y sustitución vinculadas; reversar mediante compensación. No hay `UPDATE` ni `DELETE` físico del movimiento confirmado | `TransactionController`; pruebas unitarias, API y PostgreSQL | JUnit, PostgreSQL Testcontainers y Playwright | PARTIAL: implementación auditable; equivalencia con CRUD convencional pendiente de aprobación D-01 |
| Corrección financiera auditable | Control de integridad para cubrir la intención de actualización sin mutar el historial | `POST /{operationId}/corrections` registra motivo, compensación y sustitución del mismo tipo; vínculo único con la operación original | Transacción atómica, bloqueo de cuentas, idempotencia y restricción única | JUnit, PostgreSQL Testcontainers y Playwright aislado 2/2 | IMPLEMENTED; equivalencia con CRUD convencional requiere aprobación D-01 |
| Historial inmutable y reversión auditable | Control adicional de integridad para cubrir la intención de eliminación sin borrar el historial | `POST /{operationId}/reverse` crea una compensación con motivo; no elimina ni modifica la operación original | Idempotencia y vínculo único de compensación | JUnit, PostgreSQL Testcontainers y Playwright aislado 2/2 | IMPLEMENTED; equivalencia con eliminación convencional requiere aprobación D-01 |
| Idempotencia | Endurecimiento adicional | Advisory lock, huella, 409 | Clave estable | JUnit PostgreSQL | PASS |
| Concurrencia administrativa | Endurecimiento adicional | Pessimistic locking | Acciones | JUnit PostgreSQL | PARTIAL |
| Paginación de clientes | Endurecimiento adicional | `GET /customers/search`; filtrado y paginación en memoria | JUnit/MockMvc | Pruebas API | PASS funcional; no es paginación de base de datos |
| Paginación de cuentas y transacciones | No aparece en el PDF original | Los listados API no aceptan página/tamaño | Verificación de controladores | Inspección de rutas | NOT_IMPLEMENTED |
| Rendimiento | Compromiso interno | Benchmark financiero concurrente | 28 escenarios, 1,204 respuestas HTTP 200, 0 errores; p95 266.84–1,369.73 ms y throughput 42.18–169.99 req/s a 50 usuarios | `../I-FINAL/financial-benchmark.json` | PASS local con reconciliación financiera; no acredita producción |
| Cobertura interna 85/80 | Compromiso interno | Crítica 95.45% líneas (546/572) / 86.76% ramas (177/204); global 93.08% (847/910) líneas / 83.06% (201/242) ramas | No aplica | JaCoCo `clean verify` | PASS |
| Seguridad integral | No confirmado | npm: 0 vulnerabilidades reportadas previamente; OSV Maven: 155 dependencias sin hallazgos; paquetes Alpine comparados con secdb oficial y vulnerabilidades corregidas | Puertos loopback; endpoints financieros sin autenticación; rol runtime conserva `CREATE` en base para Flyway V1 | Auditoría Alpine secdb por digest; npm/OSV; revisión de código y Compose | PARTIAL; imágenes actuales sin candidatos de CVE en secdb, autenticación pendiente |
| Correspondencia runtime-SHA | Sí para release final | Imágenes locales reconstruidas y digests capturados; aún no vinculadas a SHA remoto mediante CI | Compose local | Inspección Docker / Git | NOT_VERIFIED |
| Reproducibilidad | Sí | Docker Compose y wrapper | Docker Compose/Nginx | Local y CI | PASS |
| JUnit | Sí | 56 pruebas backend | 4 pruebas Vitest/RTL | `mvnw clean verify`, `npm test` | PASS |
| Git y Docker | Sí | GitHub Actions/Compose | Docker | CI de PR #13 | PASS reportado en baseline previo; cambios locales aún requieren push y CI sobre SHA actual; PR permanece en borrador |
| Frontend | Sí | API REST | React/TypeScript | Playwright | PASS |

## Diferencia entre CRUD convencional y CRUD financiero auditable

El PDF pide CRUD de transacciones y limita las operaciones creadas a consignación, retiro y transferencia, pero no especifica cómo deben editarse o eliminarse movimientos ya confirmados. En un CRUD convencional, `UPDATE` modifica una fila y `DELETE` la elimina. En este sistema, la consulta individual completa `READ`; la corrección crea una compensación y una sustitución vinculadas, con motivo y el mismo tipo permitido; la reversión crea una compensación auditable. Los movimientos confirmados permanecen inmutables y no se agregan tipos de operación fuera del PDF. Esta diferencia se documenta como una interpretación segura del requisito, no como equivalencia aprobada: la decisión D-01 y la aceptación del evaluador siguen pendientes.

## Decisión

La corrección y reversión financieras se consideran implementadas como flujos auditables tras las pruebas de integración y E2E aislado 2/2. No se declara equivalencia con CRUD convencional hasta que el evaluador apruebe D-01. El benchmark financiero local previo pasó con invariantes y 0 errores, pero la aceptación humana sigue pendiente. Las imágenes actuales no tienen candidatos de CVE en los feeds Alpine v3.24; esto no resuelve la falta de autenticación ni equivale a una certificación de producción. No se declara GO de producción.

## Evidencia final automatizada

- Backend: 56 pruebas aprobadas por `mvnw clean verify`; migraciones V1–V7 aplicadas en PostgreSQL Testcontainers.
- Cobertura global JaCoCo: 93.08% líneas (847/910), 83.06% ramas (201/242).
- Cobertura crítica (dominio/aplicación de cuentas, clientes y transacciones): 95.45% líneas (546/572), 86.76% ramas (177/204). Ambos gates siguen por encima de 85%/80%.
- Frontend: 4 pruebas Vitest aprobadas; lint y build de producción aprobados.
- Playwright: 2/2 aprobadas sobre imágenes actuales y un proyecto Compose aislado. Incluye consignación, consulta individual, corrección vinculada, transferencia, retiro, reversión y conciliación de saldos. No escribió en la base principal.
- Aplicación principal: frontend HTTP 200 desde Windows en `http://127.0.0.1:5173/`; backend Health `UP` en `http://127.0.0.1:8088/actuator/health`.
- Base principal: servicio DB recreado con el mismo volumen `prueba-tecnica-_banking-postgres-data`; conteos antes/después idénticos: 12 clientes, 20 cuentas, 24 operaciones y 33 movimientos.
- Benchmark financiero guardado: 28 escenarios, 1,204 respuestas HTTP 200, 0 errores; p95 266.84–1,369.73 ms y throughput 42.18–169.99 req/s con 50 usuarios. Saldo esperado `$1,000,000`, saldo disponible y extracto reconciliados.
- Imágenes de runtime reconstruidas y comparadas con feeds de seguridad Alpine v3.24: backend `sha256:e07487b3d4645b1aca29203b6f88c3236e7bb4d8cfd982c955c223a17f850061`, frontend `sha256:cb4dcb908ba66dbd801c533b3b0dbe01f922eac32c4e7361f7129779ab9634c6` y PostgreSQL `sha256:8b8c2559c797ff70510d45c6195683e960458e1d0b19ee12049cc9719f5fb990`. El feed no reportó paquetes instalados por debajo de una versión de corrección.
- Se corrigieron los paquetes Alpine con actualizaciones de base y `apk upgrade`; la imagen PostgreSQL actualizada inició y superó una prueba SQL desechable antes de reemplazar únicamente el contenedor DB principal.
- La migración de roles probada en una base desechable revoca membresías heredadas del rol runtime, conserva filas y permite escrituras como `banking_runtime`. La prueba de integración verifica que el rol no tenga membresías.
- Dependencias de aplicación: `npm audit` reportó 0 vulnerabilidades y OSV para las 155 dependencias Maven resueltas no encontró avisos; esos escaneos preceden al cambio de Dockerfiles, que no alteró manifiestos ni lockfiles.
- Riesgo pendiente: los endpoints que modifican transacciones no requieren autenticación/autorización. La aplicación queda enlazada a loopback, pero esto no sustituye un control de acceso y bloquea un GO de producción.
- Riesgo residual de privilegios: el rol runtime conserva `CREATE` en la base porque Flyway V1 ejecuta `CREATE SCHEMA`; sin ese permiso, PostgreSQL rechaza la migración aunque el esquema ya exista. El privilegio también permite crear esquemas adicionales.
- CI del PR #13: los checks PASS reportados corresponden al SHA previo; los cambios actuales todavía no se han enviado ni validado en CI remoto. El PR sigue en borrador y no se ha integrado.
- Extracto por cuenta: implementado y probado.
- Concurrencia idempotente y cancelación concurrente: probadas con PostgreSQL.
- Rollback intermedio: probado mediante fallo SQL controlado.
- Docker Compose sigue activo; PostgreSQL/backend saludables y el browser compartido muestra el frontend. El Playwright local no pudo conectar al puerto publicado.
- Escaneo alternativo OSV: backend 12 hallazgos, frontend 159, PostgreSQL 88; incluye críticos/altos, pero faltan CVE y paquetes afectados y los subtotales no cuadran. Gate de imágenes bloqueado.
- CI del PR #13: ambos workflows `verify` posteriores al push finalizaron en PASS (runs 47007318041 y 47007356038); el PR sigue en borrador, sin merge.
- Aceptación humana: pendiente; no publicar `v1.0.0` sin aprobación expresa.
