# I01-A Bootstrap Report

- Incremento: `TRINITY-I01-A — Structural Bootstrap`
- Rama: `feature/I01-A-structural-bootstrap`
- Candidato evaluado: `6b18923e12e46ee5719060ba0fed8673afea5405`
- Fecha: 2026-11-30
- Resultado: implementación técnica verificada; gate pendiente de revisión humana.

## Entorno observado

| Elemento | Resultado |
|---|---|
| Java | `21.0.9` LTS |
| Docker Engine | Cliente y servidor `29.8.1` |
| Docker Compose | `v5.5.1` |
| Spring Boot | `4.2.0` |
| PostgreSQL | `16.6-alpine` |
| Flyway | `12.11.0` |
| Testcontainers | `1.21.4` |
| Maven | Wrapper, distribución `3.10.2` |

## Ejecuciones reales

| ID | Comando / acción | Resultado observado |
|---|---|---|
| A-T01 | `backend\\mvnw.cmd clean verify -q` | Exit code `0`; compilación y tres pruebas aprobadas. |
| A-T02 | `BankingCoreApplicationTests.contextLoads` | Contexto Spring, JPA y Tomcat en puerto aleatorio iniciados contra PostgreSQL real. |
| A-T03 | `BankingCoreApplicationTests.healthEndpointReportsUpOverHttp` | HTTP `200` y cuerpo con `{"status":"UP"}`. |
| A-T04 | `BankingCoreApplicationTests.flywayAppliesTheFoundationMigrationToPostgreSql` | La migración V1 fue aplicada por Flyway dentro de Testcontainers. |
| A-T05 | `docker compose up -d --wait`; consultas a health, OpenAPI y Swagger | API y PostgreSQL saludables; `/actuator/health` `UP`; `/v3/api-docs` y `/swagger-ui.html` con HTTP `200`. |
| A-T06 | `docker exec ... psql ... flyway_schema_history` | Historial de Flyway: `1|1|true`. |
| A-T07 | Inspección de contenedor backend | Usuario `banking` (UID `100`), no root; puertos publicados solo en `127.0.0.1:8088` y `127.0.0.1:5433`. |
| A-T08 | Parseo de `docs/selector.yaml` con PyYAML | Selector válido, 36 requisitos y estado de I01-A `IN_PROGRESS`. |
| A-T09 | Búsqueda de patrones de secretos y archivos `.env` versionados | Sin coincidencias ni archivos de entorno rastreados. |

## Corrección aplicada durante la verificación

El metadato del generador de Spring presentó `4.2.0.RELEASE`, pero Maven Central publica el parent como `4.2.0`. La primera compilación falló por esa coordenada; el POM se corrigió y se documentó en `ADR-001`. Al integrar persistencia, Boot 4 requirió `spring-boot-starter-flyway` y Testcontainers 1.21.4; las primeras resoluciones fallidas se corrigieron antes de la ejecución verde.

## Límites explícitos

- No hay clientes, cuentas, movimientos, autenticación ni frontend funcional.
- La advertencia de Mockito por agente dinámico no falló las pruebas; no se usa mocking en I01-A. Se reevaluará al incorporar pruebas de dominio.
- No se creó tag, no se integró a `develop` y no se hizo push remoto.

## Dictamen

**GO técnico para I01-B, condicionado a revisión humana de G-I01-A.** La base compila, prueba PostgreSQL y Flyway, y demuestra salud HTTP real por Docker Compose. Las capacidades de negocio no se declaran implementadas.
