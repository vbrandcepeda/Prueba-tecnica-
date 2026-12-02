# Verificación independiente de release

## Baseline

- SHA verificable: `50e2594a2d993dfb8f7c0d4f138821c89cb2477a`
- Tag: `v0.9.0-rc.1`
- PR #12: integrado y con CI verde.
- Clon limpio: `clean-clone` desde `develop`, mismo SHA.

## Evidencia ejecutada

| Control | Resultado |
|---|---|
| Maven clean verify | PASS; 34 pruebas, 0 fallos |
| Vitest | PASS; 4 pruebas |
| Playwright | PASS; 2 pruebas financieras/navegación |
| Docker Compose | PASS; db/backend/frontend sanos |
| Health | PASS; `UP` |
| OpenAPI | PASS; HTTP 200 |
| Clon limpio | PASS; npm ci/build/test y Maven verify |
| Audit npm productivo | PASS; 0 vulnerabilidades |
| Ports | PASS; PostgreSQL/backend/frontend enlazados a 127.0.0.1 |

## Cobertura

### Global

- Líneas: 83.42%
- Ramas: 52.22%

### Dominios críticos

- Líneas: 84.82%
- Ramas: 59.15%

La línea crítica queda a 0.18 puntos porcentuales del objetivo interno de 85%. Las ramas críticas quedan por debajo del objetivo interno de 80%.

## Rendimiento local

Lecturas concurrentes de health, no operaciones financieras:

| Usuarios | Solicitudes | Errores | p50 | p95 | p99 | RPS |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 5 | 0 | 58.84 ms | 332.14 ms | 332.14 ms | 9.41 |
| 10 | 50 | 0 | 103.08 ms | 299.95 ms | 330.96 ms | 8.03 |
| 25 | 125 | 0 | 166.25 ms | 387.21 ms | 400.47 ms | 5.47 |
| 50 | 250 | 0 | 481.89 ms | 1044.16 ms | 1133.67 ms | 1.97 |

No se acreditó carga financiera masiva ni rendimiento para producción.

## Fidelidad pendiente

- Cobertura de ramas críticas por aumentar.
- Paginación financiera completa: no acreditada.
- Carga financiera concurrente no acreditada.
- Seguridad profesional/autenticación no acreditada.
- Pruebas de corrección transaccional adicionales recomendadas.

## Dictamen

- Prueba humana exploratoria: GO.
- Circuito financiero demostrado: GO.
- Candidato para aceptación humana formal: CONDICIONADO.
- Producción bancaria real: NO-GO.
- Release v1.0.0: pendiente de aprobación humana y corrección de límites críticos restantes.
