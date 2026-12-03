# Trinity — Matriz final de aceptación

| Requisito | Obligatorio | Backend/API | Frontend | Evidencia | Estado |
|---|---|---|---|---|---|
| Registrar cliente con atributos completos | Sí | `POST /api/v1/customers` | Registro y edición | JUnit, MockMvc, Playwright | PASS |
| Actualizar cliente | Sí | `PUT /api/v1/customers/{id}` | Edición | JUnit, Playwright | PASS |
| Eliminar cliente permitido | Sí | `DELETE /api/v1/customers/{id}` | Eliminación | JUnit | PASS |
| Mayoría de edad | Sí | Validación dominio/API | Validación HTML | JUnit | PASS |
| Identificación única | Sí | Restricción V2 y servicio | Mensaje HTTP | JUnit | PASS |
| Autenticación de operador, sesiones y CSRF | Control de seguridad autorizado | Sesión Spring Security, BCrypt, endpoints administrativos protegidos | Inicio/cierre de sesión, sesión expirada | JUnit, API local y Playwright aislado | PASS |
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
| Mínimo privilegio PostgreSQL | Control de seguridad autorizado | `banking_migrator` es propietario de esquema/objetos; `banking_runtime` tiene DML necesario, no es superusuario/propietario ni puede crear esquemas, roles o modificar historial financiero/Flyway | No aplica | Migración repetible, permisos positivos/negativos en base restaurada y activa | PASS |
| Conservación de base de datos existente | Obligatorio durante la migración | Respaldo custom-format verificado y restaurado en PostgreSQL aislado; hashes íntegros por fila antes/después; V8 atribuyó 24 operaciones previas a `legacy` | No aplica | `pg_restore --list`, conteos y hashes de clientes, cuentas, operaciones y movimientos | PASS |
| Concurrencia administrativa | Endurecimiento adicional | Pessimistic locking | Acciones | JUnit PostgreSQL | PARTIAL |
| Paginación de clientes | Endurecimiento adicional | `GET /customers/search`; filtrado y paginación en memoria | JUnit/MockMvc | Pruebas API | PASS funcional; no es paginación de base de datos |
| Paginación de cuentas y transacciones | No aparece en el PDF original | Los listados API no aceptan página/tamaño | Verificación de controladores | Inspección de rutas | NOT_IMPLEMENTED |
| Rendimiento | Compromiso interno | Benchmark financiero concurrente previo a autenticación/corrección: 28 escenarios, 1,204 respuestas HTTP 200, 0 errores; p95 266.84–1,369.73 ms y throughput 42.18–169.99 req/s a 50 usuarios | `../I-FINAL/financial-benchmark.json` | PASS local con reconciliación financiera; no mide el costo de autenticación/corrección ni acredita producción |
| Cobertura interna 85/80 | Compromiso interno | Alcance comparable (dominio/aplicación de cuentas, clientes y transacciones): 95.52% líneas (555/581) / 86.76% ramas (177/204); global 93.09% (957/1,028) líneas / 81.88% (226/276) ramas | No aplica | JaCoCo `clean verify`; reporte en `backend/target/site/jacoco` | PASS; los objetivos críticos 85/80 se mantienen |
| Seguridad integral | No confirmado | `npm audit`: 0 avisos previamente reportados; revisión Maven de las nuevas dependencias Spring Security: sin avisos conocidos; OSV no reportó CVE en las imágenes finales | Sesión de operador, autorización de API y CSRF; puertos loopback; runtime sin `CREATE` ni permisos de modificación del historial | `appmod-scan-docker-image` (OSV) y comprobaciones de permisos; Grype no está instalado | PARTIAL; OSV no entrega inventario por paquete cuando no encuentra avisos y no es una certificación exhaustiva |
| Auditoría de imágenes por digest | Sí para el candidato local | Backend `sha256:aafb0bb16ee0929175ff39f4f69857e45fb4d98482c2c80f99745d7c8c36f971`; frontend `sha256:3e4094ef46d8d40368e3e772ed2fec79b045e6f680f1c129ef9f764e92a01522`; PostgreSQL `sha256:f94cb2aa80404b199c6fda42c262252d24e63f69d6eabeacad90464b9c009c52` | No aplica | OSV por imagen | PASS limitado: no se reportaron vulnerabilidades; no se obtuvo lista de paquetes, CVE corregibles o aplicabilidad |
| Correspondencia runtime-SHA | Sí para release final | Imágenes locales reconstruidas y digests capturados; aún no vinculadas a SHA remoto mediante CI | Compose local | Inspección Docker / Git | NOT_VERIFIED |
| Reproducibilidad | Sí | Docker Compose y wrapper | Docker Compose/Nginx | Local y CI | PASS |
| JUnit | Sí | 59 pruebas backend | 4 pruebas Vitest/RTL | `mvnw clean verify`, `npm test` | PASS |
| Git y Docker | Sí | GitHub Actions/Compose | Docker | CI de PR #13 | PASS; dos checks `verify` para `e375440a188edb61644c2b09aa1dc9879b3fadb0`; PR sigue en borrador |
| Frontend y circuito E2E | Sí | API REST | React/TypeScript, autenticación y circuito financiero | Playwright en Compose aislado | PASS 2/2; no se escribieron datos en la base principal |

## Diferencia entre CRUD convencional y CRUD financiero auditable

El PDF pide CRUD de transacciones y limita las operaciones creadas a consignación, retiro y transferencia, pero no especifica cómo deben editarse o eliminarse movimientos ya confirmados. En un CRUD convencional, `UPDATE` modifica una fila y `DELETE` la elimina. En este sistema, la consulta individual completa `READ`; la corrección crea una compensación y una sustitución vinculadas, con motivo y el mismo tipo permitido; la reversión crea una compensación auditable. Los movimientos confirmados permanecen inmutables y no se agregan tipos de operación fuera del PDF. Esta diferencia se documenta como una interpretación segura del requisito, no como equivalencia aprobada: la decisión D-01 y la aceptación del evaluador siguen pendientes.

## Decisión

La corrección y reversión financieras se consideran implementadas como flujos auditables tras las pruebas de integración y E2E aislado 2/2. No se declara equivalencia con CRUD convencional hasta que el evaluador apruebe D-01. La autenticación por sesión y la separación de credenciales de migración/runtime están implementadas y verificadas. OSV no reportó vulnerabilidades para los digests locales; Grype no está disponible y el resultado OSV no contiene inventario detallado, por lo que la auditoría de imágenes sigue siendo parcial. El benchmark guardado precede a la autenticación/corrección y no mide su costo. La aceptación humana sigue pendiente; no se declara GO de producción.

## Evidencia final automatizada

- Backend: `mvnw clean verify` PASS, 59/59 pruebas, 0 fallos/errores; JaCoCo generado.
- Cobertura crítica comparable: 95.52% líneas (555/581) y 86.76% ramas (177/204); cobertura global: 93.09% líneas (957/1,028) y 81.88% ramas (226/276). Seguridad se informa aparte: 91.84% líneas (90/98) y 73.53% ramas (25/34), fuera del alcance crítico histórico.
- Frontend: lint PASS, 4/4 pruebas Vitest PASS y build de producción PASS.
- Autenticación en la API principal: anónimo 401, escritura sin CSRF 403, credenciales incorrectas 401, login válido 204, sesión y lectura protegida 200, logout 204 y sesión posterior 401. Cookie de sesión HttpOnly/SameSite=Lax; cookie CSRF SameSite=Lax. `Secure=false` corresponde al uso local sobre HTTP loopback.
- Playwright: 2/2 PASS en un Compose aislado con PostgreSQL; incluye autenticación, consignación, consulta, corrección vinculada, transferencia, retiro, reversión y conciliación. No modificó la base principal.
- Aplicación principal: frontend HTTP 200 en `http://127.0.0.1:5173/`; backend health HTTP 200 en `http://127.0.0.1:8088/actuator/health`; PostgreSQL saludable en `127.0.0.1:5433`.
- Respaldo y migración: backup pre-migración custom-format restaurado en PostgreSQL aislado con hashes íntegros; migración de roles repetida dos veces sin cambios de filas; V8 aplicada desde V7 con `banking_migrator`. Un segundo backup verificado fue creado tras la migración.
- Datos principales: volumen `prueba-tecnica-_banking-postgres-data` conservado. Clientes/cuentas/operaciones/movimientos: 12/20/24/33. Los hashes de contenido coinciden antes y después; la única transformación funcional de V8 es `initiated_by='legacy'` para las 24 operaciones previas.
- Permisos principales: runtime no es superusuario/propietario, no tiene `CREATE` de base/esquema ni membresías; puede leer e insertar datos permitidos; no puede crear roles/esquemas ni modificar operaciones, movimientos o `flyway_schema_history`. Esquema propiedad de `banking_migrator`.
- Benchmark guardado previo a seguridad: 28 escenarios, 1,204 respuestas HTTP 200, 0 errores; p95 266.84–1,369.73 ms y throughput 42.18–169.99 req/s con 50 usuarios. Invariantes y reconciliación PASS. No mide la nueva autenticación/corrección.
- Auditoría de imágenes locales: OSV no reportó vulnerabilidades para backend `sha256:aafb0bb16ee0929175ff39f4f69857e45fb4d98482c2c80f99745d7c8c36f971`, frontend `sha256:3e4094ef46d8d40368e3e772ed2fec79b045e6f680f1c129ef9f764e92a01522` y PostgreSQL `sha256:f94cb2aa80404b199c6fda42c262252d24e63f69d6eabeacad90464b9c009c52`. Grype no está instalado; OSV no entregó inventario por paquete/CVE cuando no detectó avisos. Auditoría parcial, no certificación integral.
- Dependencias: `npm audit` previamente reportó 0 vulnerabilidades; la evaluación Maven de las nuevas dependencias Spring Security reportó `[]`. No se modificaron manifiestos/lockfiles luego de esos análisis.
- PR #13: abierto en borrador contra `develop`; SHA `e375440a188edb61644c2b09aa1dc9879b3fadb0`; ambos checks remotos `verify` PASS (runs `47110155924` y `47110161116`).
- CI: los runs previos `47109338616` y `47109347988` fallaron durante el readiness del frontend y expusieron en logs únicamente credenciales aleatorias del stack efímero. El teardown terminó correctamente; el workflow ahora oculta dichas credenciales y reintenta errores transitorios.
- Decisión D-01 sobre la equivalencia entre CRUD financiero auditable y CRUD convencional: pendiente de aprobación humana. No se declara equivalencia.
- Aceptación humana pendiente. No integrar en `main` ni publicar `v1.0.0` sin GO expreso.
