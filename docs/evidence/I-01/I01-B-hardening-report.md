# I-01 — Evidencia de endurecimiento técnico

Fecha de verificación: 2026-12-01. Rama de trabajo: `feature/I01-B-foundation-hardening`, creada desde `origin/develop` integrado (`0073cad`).

## Resultados reales

| Control | Comando / comprobación | Resultado |
|---|---|---|
| Integración previa | PR #1 y `git merge-base --is-ancestor 9a1c9da origin/develop` | PASS; el SHA revisado está integrado en `0073cad` |
| Compilación y pruebas | `backend/mvnw.cmd -f backend/pom.xml clean verify` | PASS; 4 pruebas, 0 fallos, 0 errores |
| PostgreSQL de pruebas | Testcontainers `postgres:16.6-alpine` | PASS |
| Flyway | Consulta de `banking.flyway_schema_history` | PASS |
| Esquema de Hibernate | Propiedad efectiva `hibernate.default_schema=banking` | PASS |
| Error HTTP transversal | Bean `ApiExceptionHandler` registrado | PASS |
| Stack integrado | Imagen reconstruida y servicios Compose inspeccionados | PASS; los servicios de Trinity iniciaron y se validaron por HTTP |
| Salud HTTP | `GET /actuator/health` | PASS; `UP` |
| Contrato OpenAPI | `GET /v3/api-docs` | PASS; HTTP 200 |

## Decisiones y limitaciones

- `V1__initialize_banking_schema.sql` no se modifica: ya está integrado. Flyway conserva `create-schemas: true` para poder inicializar su historial; por ello PostgreSQL informa de forma no bloqueante que el esquema `banking` ya existe al ejecutar V1.
- No existen entidades JPA todavía. La configuración de esquema se acredita en la propiedad efectiva; la primera comprobación de mapeo real llegará con la entidad Cliente y la migración V2 en I-02.
- El manejador de errores cubre JSON ilegible y Bean Validation. Los errores de negocio se añaden junto a los casos de uso que los producen.
- GitHub Actions está versionado; su ejecución remota quedará acreditada después de publicar la rama, sin inventar un resultado local de GitHub.
- Durante la reconstrucción local se solaparon dos invocaciones de Compose y una informó que el nombre del contenedor de PostgreSQL ya estaba en uso. La inspección confirmó que ese contenedor pertenecía a este mismo proyecto y que backend/base quedaron activos; se validaron los endpoints y se ejecutó `docker compose down` conservando el volumen. No se eliminó ningún contenedor ajeno.
