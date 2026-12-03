# GATE-05-R — Remediación integral

## Baseline

- Rama correctiva: `feature/GATE05-integral-remediation`
- Base: `develop` en `c4498c4`, etiqueta histórica `v0.5.0`.
- Evidencia inicial: 28 pruebas backend antes de remediación.
- Versión objetivo: `v0.5.1`.

## Correcciones P0

- Migración V5 agrega una huella criptográfica a claves de idempotencia.
- Una clave reutilizada con distinto tipo, cuenta, destino o monto devuelve `409 idempotency_conflict`.
- Las escrituras administrativas dejan intactos `balance` y `available_balance`.
- Las operaciones financieras usan escrituras específicas de saldo.
- Las cuentas siguen protegidas con bloqueo pesimista durante transacciones.
- Se añadió un test HTTP que reutiliza una clave con monto distinto y verifica que el saldo no cambia.
- Las pruebas existentes de rollback y concurrencia siguen aprobadas.

## Precisión y frontend

- `BigDecimal` se devuelve como texto decimal con dos decimales.
- El frontend ya no usa `Number` para sumar saldos; calcula centavos con `bigint`.
- Se añadió edición de clientes y acciones de cuentas: activar, inactivar, cancelar y GMF.
- Se añadieron Vitest, Testing Library y Playwright.
- El envío financiero deshabilita el botón mientras una operación está procesándose.

## Verificación real

| Control | Resultado |
|---|---|
| Maven clean verify | PASS; 29 pruebas, 0 fallos |
| JaCoCo | PASS; 87.8% líneas, 64.4% ramas |
| Vitest | PASS; 1 prueba |
| Playwright contra Compose | PASS; 1 prueba |
| Flyway | PASS; V1–V5 |
| Docker Compose | PASS; db, backend y frontend saludables |
| Health | PASS; `UP` |
| Frontend HTTP | PASS; 200 |

## Integración y versionamiento

- Pull Request #8 integrado con merge commit `a8eaefd75618813896f0d6c1b02b3cc8b19734ec`.
- El SHA integrado requiere una ejecución posterior en `develop` antes de acreditar `v0.5.1`.

## Limitaciones abiertas

- La cobertura de ramas no alcanza el objetivo interno de 80%; no se presenta como requisito obligatorio Trinity.
- La carga concurrente con 50 usuarios no fue acreditada por hardware o entorno.
- No se incorporó autenticación adicional; la prueba sigue ejecutándose en red local.
- No se inició I-07 ni se publicó una release final.
