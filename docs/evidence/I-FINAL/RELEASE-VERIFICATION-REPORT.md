# Trinity — Verificación final de calidad

## Candidato y alcance

- Release publicado: `v0.9.0-rc.1`, SHA `50e2594a2d993dfb8f7c0d4f138821c89cb2477a`; no se movió ni reemplazó.
- Rama de trabajo: `feature/I06-I07-release-verification`; commit verificado `a0b5bd58986d89e3801f5de5a9a8e0d9834cad49`.
- PR #13 en borrador contra `develop`; no integrado ni publicado como release.
- Compose siguió activo. Imágenes que atendieron las pruebas: backend `sha256:647daf239bafbd1dad0699ce8e14db16aed96700aff501239467ecee8757edb1` y frontend `sha256:a493f3482a65ba8194bc77ffe8faa2accfe07c8ca8c696651499f11a77494b5f`.
- Las imágenes no contienen una etiqueta de SHA Git verificable. Por ello, que el runtime corresponda exactamente a un commit publicado queda **NOT_VERIFIED**.

## Calidad automatizada

| Control | Resultado |
|---|---|
| Maven `verify` | PASS; 50 pruebas, 0 fallos/errores |
| Cobertura global JaCoCo | 93.83% líneas (730/778), 86.11% ramas (155/180) |
| Dominio y aplicación críticos | 97.63% líneas (453/464), 92.25% ramas (131/142) |
| Servicios | 98.46% líneas (256/260), 95.35% ramas (82/86) |
| Controladores | 98.25% líneas (112/114), 90.00% ramas (18/20) |
| Vitest | PASS; 4 pruebas |
| Frontend lint y build | PASS |
| Playwright | Un resultado previo registra 2/2 PASS; el intento actual falló antes de navegar (`ERR_EMPTY_RESPONSE` en `127.0.0.1:5173`). La página compartida sigue accesible. |
| Clon limpio de baseline | PASS reportado para `v0.9.0-rc.1`; no acredita estos cambios locales posteriores |
| CI remoto | PASS en PR #13; ambos workflows `verify` posteriores al push completaron correctamente (runs 47007318041 y 47007356038) |
| API health / OpenAPI / frontend | Backend `UP`; browser compartido renderiza el frontend. La conexión HTTP del Playwright local al puerto 5173 no se completó. |
| Docker Compose | PASS; PostgreSQL y backend sanos; frontend respondió HTTP 200 |
| Datos sintéticos | Benchmark: limpieza completada según JSON. Hay clientes `Residual*` preexistentes en PostgreSQL; no se modificaron. Compose permanece activo. |

Se corrigió el benchmark para incluir el nivel de concurrencia en cada clave de idempotencia. La versión anterior reutilizaba claves entre niveles y podía contar respuestas idempotentes como operaciones nuevas. El E2E ahora espera la respuesta HTTP 201 de creación del cliente y usa identificación/correo únicos. En esta recuperación, el navegador Playwright local recibió `ERR_EMPTY_RESPONSE` antes de enviar peticiones o crear datos; no se reiniciaron los contenedores.

## Rendimiento financiero local

Comando reproducido: `python scripts\financial-benchmark.py --workers 1 10 25 50 --iterations 2`.

- 1.204 solicitudes completadas; 0 errores HTTP; 100 solicitudes por escenario al nivel de 50 usuarios.
- Cada operación financiera registró 172 éxitos acumulados por nivel de concurrencia (depósitos, retiros y transferencias, respectivamente).
- Invariantes: saldo total final `$1,000,000.00`; disponible igual al saldo contable; cierre de extracto igual al saldo; limpieza sintética completada.
- Throughput se calculó como solicitudes completadas / tiempo total de pared del escenario.

Resultados a 50 usuarios:

| Escenario | Solicitudes | RPS | p50 | p95 | p99 | Errores |
|---|---:|---:|---:|---:|---:|---:|
| Búsqueda de clientes | 100 | 145.55 | 185.06 ms | 266.84 ms | 283.35 ms | 0 |
| Listado de cuentas | 100 | 169.99 | 212.38 ms | 336.98 ms | 357.29 ms | 0 |
| Listado de transacciones | 100 | 107.77 | 338.65 ms | 527.51 ms | 574.17 ms | 0 |
| Extracto por periodo | 100 | 164.67 | 219.30 ms | 382.06 ms | 422.34 ms | 0 |
| Consignación | 100 | 43.29 | 693.81 ms | 1,369.73 ms | 2,053.78 ms | 0 |
| Retiro | 100 | 60.13 | 575.83 ms | 1,037.29 ms | 1,502.69 ms | 0 |
| Transferencia | 100 | 42.18 | 1,007.59 ms | 1,225.71 ms | 1,280.01 ms | 0 |

Picos observados durante la prueba: backend 556.97% CPU / 465.00 MiB; PostgreSQL 58.50% / 54.38 MiB; frontend 0.00% / 8.31 MiB. El porcentaje de CPU de Docker puede superar 100% al agregarse sobre varios núcleos. Estas son mediciones de una ejecución local, no una proyección de producción. El JSON completo para los niveles 1, 10, 25 y 50 está en [financial-benchmark.json](./financial-benchmark.json).

## Seguridad y fidelidad

- `npm audit`: 0 vulnerabilidades conocidas en 166 dependencias, según evidencia previa.
- Maven: se identificaron dos advisories medianas de `commons-compress:1.24.0` en scope de test; se fijó `1.26.0` y la comprobación puntual posterior quedó limpia. No se reportaron CVE críticos/altos aplicables en ese análisis.
- Imágenes Docker: Trivy no está instalado en Windows y el intento previo expiró. Como alternativa acotada, se consultó OSV sobre las imágenes existentes, sin reconstruirlas: backend reportó 12 vulnerabilidades (5 altas, 1 media); frontend 159 (10 críticas, 62 altas, 59 medias, 13 bajas); PostgreSQL 88 (8 críticas, 43 altas, 21 medias, 11 bajas). Los subtotales no cuadran con los totales y el resultado no incluyó CVE ni paquetes afectados; por tanto, el análisis no es suficiente para remediar ni declarar las imágenes limpias. Gate de imágenes **FAIL/BLOCKED**.
- Puertos de Compose enlazados a `127.0.0.1`; no se desplegó públicamente. No hay autenticación productiva y la imagen frontend Nginx no define usuario no privilegiado: no apto para producción sin endurecimiento adicional.
- El PDF exige CRUD de transacciones. El API crea y lista operaciones, expone movimientos/extractos y permite reversión compensatoria, pero no ofrece lectura por ID, actualización convencional ni eliminación. **FAIL literal**; la reversión no es equivalente y no se añadieron mutaciones que rompan la inmutabilidad contable.
- Paginación de cuentas/transacciones no implementada. El E2E automatizado cubre navegación y el circuito financiero positivo, no sustituye todos los escenarios negativos ni la aceptación humana.

## Dictamen

| Criterio | Estado |
|---|---|
| Objetivos internos de cobertura 85/80 | PASS |
| Benchmark financiero local e invariantes | PASS |
| JUnit, Vitest, lint y build | PASS |
| Playwright E2E local | BLOCKED antes de navegar por `ERR_EMPTY_RESPONSE` |
| CI remoto del PR #13 | PASS; dos ejecuciones `verify` |
| Escaneo de imágenes Docker | FAIL/BLOCKED: OSV reportó hallazgos críticos/altos; faltan identificadores y paquetes para validarlos |
| CRUD literal de transacciones del PDF | FAIL |
| Correspondencia exacta del runtime con SHA publicado | NOT_VERIFIED |
| Aceptación humana | Pendiente |
| Release `v1.0.0` | No autorizado / no publicado |
| Producción bancaria real | NO-GO |

No se declara cierre definitivo: permanecen la brecha literal de CRUD, los hallazgos de imágenes sin detalle accionable, la regresión Playwright local bloqueada antes de navegar y la aceptación humana. CI del PR #13 pasó, pero no satisface esos gates funcionales/de seguridad. Se preserva `v0.9.0-rc.1`; `rc.2` no es apropiado mientras fallen estos gates y `v1.0.0` requiere aprobación humana expresa.
