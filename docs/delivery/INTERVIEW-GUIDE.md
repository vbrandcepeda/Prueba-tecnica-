# Guía de sustentación

## SOLID

- SRP: dominio, casos de uso, controlador y adaptador tienen responsabilidades separadas.
- DIP: los casos de uso dependen de puertos, no de repositorios JPA concretos.
- OCP: nuevas operaciones se coordinan sin modificar el dominio de cuenta.

## ACID

- Atomicidad: una transferencia debita, acredita y crea movimientos dentro de una transacción.
- Consistencia: restricciones SQL y reglas de ahorro impiden saldos negativos.
- Aislamiento: PESSIMISTIC_WRITE y advisory locks serializan conflictos.
- Durabilidad: PostgreSQL conserva operaciones confirmadas y el volumen conserva datos.

## API y persistencia

- REST versionado `/api/v1`.
- DTO separados de entidades JPA.
- Flyway conserva migraciones aplicadas.
- V1–V6 representan la evolución del modelo financiero.

## Docker y CI

- Docker Compose crea base, backend y frontend.
- GitHub Actions verifica backend, frontend, Compose y E2E.
- Los puertos están enlazados a loopback y no hay despliegue público real.
