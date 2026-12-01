# Trinity Banking Core

Proyecto de prueba técnica para una entidad financiera. El producto se construye de manera incremental: primero una fundación ejecutable y verificable, después los dominios de clientes, cuentas y operaciones financieras.

## Estado

I-01 está integrado y publicado como `v0.1.0` en el commit base `8591c9f`. I-02 — Gestión de clientes — está en desarrollo en `feature/I02-client-management`, con versión objetivo `v0.2.0`.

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

Los endpoints aparecen en Swagger (`/swagger-ui.html`) y OpenAPI (`/v3/api-docs`). La regla de no eliminar clientes con productos se completa con la FK restrictiva y el manejo de conflicto de I-03, cuando exista el módulo de productos.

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

El selector versionado permite relacionar requisitos, componentes, pruebas y evidencia. Los contratos HTTP están en `docs/api/REST-CONVENTIONS.md` y el diseño de Clientes en `docs/domain/CLIENTS-DESIGN.md`.

No se versionan secretos. El enunciado original se incluye únicamente como fuente interna de trazabilidad de esta prueba.
