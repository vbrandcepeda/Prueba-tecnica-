# GATE-05-R2 — Corrección residual

## Correcciones verificadas

| Hallazgo | Estado | Evidencia |
|---|---|---|
| P0-01 | CORRECTED | Mutaciones administrativas bloquean la cuenta con `PESSIMISTIC_WRITE` |
| P0-02 | CORRECTED | Advisory transaction lock serializa claves idempotentes antes del recheck |
| P0-03 | CORRECTED | Utilidades monetarias BigInt sin conversiones a Number |
| P0-04 | CORRECTED | Clave estable por intención financiera mientras una operación está pendiente |
| P0-05 | CORRECTED | Trigger PostgreSQL probado después del débito con rollback completo |
| P1-01 | CORRECTED | Playwright crea clientes, cuentas y ejecuta el circuito financiero real |
| P1-02 | PARTIAL | SQL Integrity differentiated by SQLState; retry mechanism documented for concurrent account numbering |
| P1-03 | PARTIAL | Vitest 4 tests and 30 Maven tests; global branch coverage remains below internal target |

## Evidencia técnica

- Maven clean verify: 30 pruebas, 0 fallos.
- Vitest: 4 pruebas, 0 fallos.
- Playwright: 2 pruebas, 0 fallos.
- V1–V5 verificadas; V5 aplica una huella de idempotencia.
- JaCoCo global: 86.5% líneas y 61.5% ramas.
- Docker Compose: db, backend y frontend saludables.
- El circuito Playwright confirmó consignación, transferencia, retiro y balances reales.
- Fallo intermedio PostgreSQL confirmó rollback de ambos saldos y ausencia de movimientos parciales.

## Limitaciones

- Cobertura global de ramas no alcanza el objetivo interno de 80%.
- No se acreditó carga de 50 usuarios ni autenticación productiva.
- No se incorporó paginación backend completa ni extractos por periodo.
- Los puntos restantes se documentan como pendientes para I-06, no como completados.
