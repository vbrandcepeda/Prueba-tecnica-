# Guía de sustentación

## SOLID

- SRP: dominio, casos de uso, controlador y adaptador tienen responsabilidades separadas.
- DIP: los casos de uso dependen de puertos, no de repositorios JPA concretos.
- OCP: los flujos financieros se coordinan mediante casos de uso y puertos; el dominio de cuenta conserva sus invariantes.

## ACID

- Atomicidad: una transferencia debita, acredita y crea movimientos dentro de una transacción.
- Consistencia: restricciones SQL y reglas de ahorro impiden saldos negativos.
- Aislamiento: `PESSIMISTIC_WRITE` y advisory locks serializan conflictos e idempotencia.
- Durabilidad: PostgreSQL conserva operaciones confirmadas y el volumen conserva datos.

## API y persistencia

- REST versionado `/api/v1`.
- DTO separados de entidades JPA.
- Flyway mantiene migraciones inmutables V1–V8: esquema, clientes, cuentas, operaciones/movimientos, idempotencia, compensaciones y privilegios.
- Correcciones y reversiones agregan registros compensatorios vinculados; no mutan ni eliminan operaciones confirmadas. La decisión D-01 sobre equivalencia CRUD requiere aceptación humana.

## Seguridad

- Spring Security autentica al operador configurado fuera del código; BCrypt almacena la contraseña en memoria del proceso.
- Sesiones HTTP con protección CSRF; endpoints administrativos requieren `OPERATOR`.
- Los roles PostgreSQL de migración y runtime están separados; el runtime no puede modificar el historial financiero.
- `.env` está ignorado por Git. La rotación de demostración cambia solo la contraseña del operador y reiniciar únicamente `backend` invalida las sesiones existentes.

## Docker y CI

- Docker Compose ejecuta PostgreSQL, backend y frontend localmente con puertos enlazados a loopback.
- GitHub Actions verifica Maven/Testcontainers, frontend, Compose, Playwright y scripts PowerShell 5.1.
- Los puertos están enlazados a loopback y no hay despliegue público real.

## Estado de entrega

PR #14 y su CI posterior al merge están acreditados en `develop`. La aceptación humana y D-01 continúan pendientes; no se declara que `main` o `v1.0.0` estén aprobados.
