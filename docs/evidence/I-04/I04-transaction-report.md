# I-04 — Motor transaccional y ACID

## Verificación local

- Rama: `feature/I04-transaction-engine`
- Base: `develop` validado en `da58b24` y publicado como `v0.3.0`.
- Migración: `V4__create_financial_transactions.sql`
- Motor financiero: consignaciones, retiros y transferencias.
- Persistencia: operaciones y movimientos PostgreSQL con precisión `NUMERIC(19,2)`.
- Concurrencia: bloqueo pesimista `PESSIMISTIC_WRITE` sobre la cuenta.
- Idempotencia: clave opcional con índice único parcial en PostgreSQL.

## Política financiera

- Las operaciones usan `BigDecimal` y escala monetaria de dos decimales.
- Solo se permiten montos mayores que cero.
- No se permiten transferencias hacia la misma cuenta.
- Las transferencias requieren cuentas existentes.
- Las cuentas inactivas o canceladas rechazan movimientos.
- Las cuentas de ahorros rechazan débitos que produzcan saldo negativo.
- El saldo y el saldo disponible se actualizan en la misma transacción.
- Los movimientos históricos son append-only; no existe API de eliminación o modificación.

## Evidencia ACID

| Propiedad | Evidencia |
|---|---|
| Atomicidad | Una transferencia hacia cuenta inexistente conserva el saldo origen y no crea movimientos |
| Consistencia | Saldos no negativos para ahorro y suma de saldos conservada en transferencias |
| Aislamiento | 12 retiros concurrentes sobre una misma cuenta producen exactamente 10 éxitos y 2 conflictos |
| Durabilidad | Operaciones confirmadas persisten en PostgreSQL; se verificará en el reinicio de Compose |
| Correlación | Una transferencia crea exactamente un débito y un crédito con el mismo `operationId` |
| Idempotencia | Repetir una operación con la misma clave no modifica saldos ni crea una segunda operación |

## Limitaciones

- No se declara durabilidad tras reinicio hasta repetir el circuito posterior al reinicio de Compose.
- No se acredita ACID por una sola anotación `@Transactional`; se exige evidencia real de bloqueo y persistencia.
- GMF no se calcula ni cobra en I-04; se conserva como atributo de I-03.
