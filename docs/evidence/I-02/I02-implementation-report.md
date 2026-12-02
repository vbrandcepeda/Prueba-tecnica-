# I-02 — Gestión de clientes

## Resultado

- Rama: `feature/I02-client-management`
- Base integrada: `8591c9f` (`v0.1.0`)
- Commit de pruebas y funcionalidad: `be97152023dfe40ccd241f554d36f1a61b95e2f3`
- Verificación local: `.\backend\mvnw.cmd -f .\backend\pom.xml clean verify` — PASS
- Resultado Maven: 16 pruebas, 0 fallos, 0 errores, 0 omitidas.
- PostgreSQL: Testcontainers con `postgres:16.6-alpine`; Flyway aplicó V1 y V2, y Hibernate validó el mapeo JPA.

## Comprobaciones

| Capa | Evidencia |
|---|---|
| Dominio | 5 pruebas: mayoría de edad al límite, rechazo de menores en creación y actualización, correo, longitud y actualización atómica |
| Aplicación | 4 pruebas: CRUD, identificación duplicada, conflicto de identificación en actualización y recursos inexistentes |
| HTTP y persistencia | 7 pruebas de integración: CRUD y códigos HTTP, fechas automáticas, validaciones/ProblemDetail, unicidad PostgreSQL, migraciones y OpenAPI |
| Contrato OpenAPI | `GET /v3/api-docs` responde 200 e incluye `/api/v1/customers` |
| Migraciones | V1 permanece intacta; Flyway aplica `V2__create_customers.sql` |

## Entrega funcional

Se implementaron los endpoints `POST`, `GET /{id}`, `GET`, `PUT /{id}` y `DELETE /{id}` en `/api/v1/customers`. La API crea el UUID y las fechas, exige la combinación de tipo/número de identificación única, valida nombres y apellido, correo opcional y mayoría de edad. Los errores siguen `ProblemDetail`.

El flujo aplica arquitectura hexagonal: el controlador valida y adapta HTTP; el caso de uso coordina reglas y transacción; el puerto de salida desacopla la aplicación; y el adaptador Spring Data/JPA persiste en PostgreSQL. La unicidad se valida antes de guardar y se respalda con una restricción de base de datos para cubrir concurrencia.

## Requerimientos y límites

- Satisfechos en I-02: `RF-CLI-01` a `RF-CLI-04`, `RF-CLI-06` a `RF-CLI-08`.
- Diferido a I-03: `RF-CLI-05`. Todavía no existen productos/cuentas ni FK asociada; por tanto, el bloqueo de eliminación por producto no se simula. I-03 debe agregar la FK restrictiva, traducir el conflicto a HTTP 409 (`customer_has_accounts`) y probarlo contra PostgreSQL.
- CI remoto: [run 46893484587](https://github.com/vbrandcepeda/Prueba-tecnica-/actions/runs/46893484587) aprobado sobre `a161eb2c9304022f455d71170308e0f0c0051eb3`. El job `verify` aprobó Maven/Testcontainers, Docker Compose, Health y OpenAPI. El artefacto `surefire-reports-a161eb2c9304022f455d71170308e0f0c0051eb3` fue cargado, no está expirado y contiene los reportes JUnit. No se hizo merge ni se creó el tag `v0.2.0`.

## Conceptos para sustentar

- **POO y encapsulamiento:** `Customer` protege sus invariantes; una actualización inválida no deja el objeto parcialmente mutado.
- **SOLID:** el dominio no importa Spring/JPA/HTTP; los puertos separan el caso de uso de sus adaptadores y permiten probar la aplicación sin PostgreSQL.
- **Repository y DI:** `CustomerRepository` es el contrato de salida; Spring inyecta el adaptador JPA en el servicio.
- **DDL/DML:** Flyway versiona el DDL de V2; el adaptador ejecuta las operaciones CRUD como DML mediante JPA.
- **Integridad:** la aplicación da errores legibles y PostgreSQL conserva la unicidad aun ante solicitudes concurrentes.
- **Calidad:** pruebas unitarias validan reglas aisladas; MockMvc y Testcontainers ejercitan el contrato HTTP, las migraciones y persistencia real.
