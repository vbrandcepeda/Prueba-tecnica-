# Trinity Banking Core

Proyecto de prueba técnica para una entidad financiera. El producto se construye de manera incremental: primero una fundación ejecutable y verificable, después los dominios de clientes, cuentas y operaciones financieras.

## Estado

`I01-A` está integrado en `develop`. `I-01` continúa con endurecimiento técnico: coherencia Hibernate–Flyway, contratos HTTP, CI y reproducibilidad. No se deben presentar funciones bancarias como implementadas hasta que sus pruebas y evidencias existan.

## Arquitectura objetivo

- Monolito modular en Java.
- Spring Boot, PostgreSQL, Flyway y Docker Compose.
- Puertos y adaptadores cuando exista lógica de dominio real.
- Migraciones controladas por Flyway a partir de I01-B.

## Arranque local

Requiere Docker Desktop activo. Desde la raíz:

```powershell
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

En Linux y GitHub Actions el equivalente es `./backend/mvnw -f backend/pom.xml clean verify`. El pipeline también construye Compose y consulta Health/OpenAPI.

## Desarrollo

La guía del incremento activo está en `docs/I-01-FOUNDATION.md`. El selector versionado permite relacionar requisitos, componentes, pruebas y evidencia. Los contratos HTTP están en `docs/api/REST-CONVENTIONS.md` y el diseño que habilita Clientes en `docs/domain/CLIENTS-DESIGN.md`.

No se versionan secretos. El enunciado original se incluye únicamente como fuente interna de trazabilidad de esta prueba.
