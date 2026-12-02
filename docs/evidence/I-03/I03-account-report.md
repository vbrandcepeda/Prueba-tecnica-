# I-03 — Gestión de cuentas financieras

Rama: `feature/I03-account-management`. Base: `develop` integrado en `9ce9e60`; I-02 está versionado con la etiqueta anotada `v0.2.0`.

## Implementación

- Dominio `account` con tipos SAVINGS/CHECKING, estados ACTIVE/INACTIVE/CANCELLED y saldos `BigDecimal`.
- Flyway V3 con FK restrictiva, unicidad, prefijos, tipos, estados, importes `NUMERIC(19,2)` e índice por cliente.
- API REST para crear, consultar, listar por cliente, cambiar GMF y transicionar estados; no hay endpoint administrativo de saldo.
- Número de diez dígitos generado con `SecureRandom`, verificación previa, reintento por colisión y restricción única de PostgreSQL.
- Customer bloquea la eliminación cuando Account declara productos vinculados; la FK conserva la misma integridad como última barrera.

## Validación local

`backend/mvnw.cmd -f backend/pom.xml clean verify` aprobó **25 pruebas**, con 0 fallos, 0 errores y 0 omitidas.

`docker compose up --build --detach --wait` dejó backend y PostgreSQL en estado `healthy`; `GET /actuator/health` devolvió `UP`, `GET /v3/api-docs` devolvió HTTP 200 y declaró `/api/v1/accounts`. El entorno se detuvo con `docker compose down`, preservando el volumen local.

| Capa | Cobertura acreditada |
|---|---|
| Dominio | Prefijos, números, saldo inicial, estados y cancelación con saldo cero |
| Aplicación | Reintento de colisión y cliente inexistente |
| HTTP / integración | Creación de ambos tipos, GMF, listado, transiciones, ProblemDetail, FK, bloqueo de borrado y OpenAPI |
| PostgreSQL | Flyway V1–V3, Hibernate, unicidad de identificación y número de cuenta |

## Límites para I-04

No se implementaron consignaciones, retiros, transferencias, sobregiro ni modificación de saldos. La restricción de saldo no negativo de ahorro se aplica en la base; los cambios monetarios y su atomicidad pertenecen al motor transaccional.
