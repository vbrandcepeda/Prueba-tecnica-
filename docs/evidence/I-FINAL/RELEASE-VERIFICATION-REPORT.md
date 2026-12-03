# Trinity — Verificación final de seguridad y aceptación

> Actualización al 2026-12-03: los datos de este informe describen la verificación histórica anterior a PR #14 y no acreditan el candidato I-07 actual. PR #14 se fusionó en `develop` en `0013b005e1f9b0d73aad45b880ce34fa47055ba2`; CI posterior al merge `47135417265` pasó. Los tags `v0.9.0-rc.2` y `v0.9.0-rc.3` se preservan. El trabajo I-07 requiere aún CI remoto, prueba desde clon limpio y regresión financiera aislada; D-01 y la aceptación humana siguen pendientes. No se autoriza `main` ni `v1.0.0`.

## Nota de vigencia

Las referencias a PR #13, SHA `e375440a188edb61644c2b09aa1dc9879b3fadb0`, conteos del entorno y candidato RC que aparecen abajo son evidencia histórica del corte previo; la [matriz de aceptación vigente](../I-R/FINAL-ACCEPTANCE-MATRIX.md) contiene el estado actual.

## Candidato y alcance

- Rama: `feature/I06-I07-release-verification`; PR #13 abierto contra `develop`, todavía en borrador.
- SHA remoto verificado: `e375440a188edb61644c2b09aa1dc9879b3fadb0`. Ambos checks `verify` aprobaron (runs `47110155924` y `47110161116`).
- `v0.9.0-rc.1` no se modificó. No se ha publicado `v0.9.0-rc.2`, integrado `main` ni publicado `v1.0.0`.
- Compose local permanece activo y enlazado a loopback. Los digests locales finales se listan en la sección de auditoría.

## Calidad automatizada

| Control | Resultado |
|---|---|
| Maven `clean verify` | PASS; 59 pruebas, 0 fallos/errores |
| Cobertura crítica comparable | 95.52% líneas (555/581), 86.76% ramas (177/204); mismo alcance de dominio/aplicación de cuentas, clientes y transacciones que la medición histórica |
| Cobertura global JaCoCo | 93.09% líneas (957/1,028), 81.88% ramas (226/276) |
| Paquete de seguridad | 91.84% líneas (90/98), 73.53% ramas (25/34); informado aparte y fuera del gate crítico histórico |
| Vitest | PASS; 4 pruebas |
| Frontend lint y build | PASS |
| Playwright financiero | PASS; 2/2 en Compose aislado con PostgreSQL |
| Autenticación API principal | Anónimo 401; sin CSRF 403; credencial inválida 401; login 204; sesión/lectura protegida 200; logout 204; sesión posterior 401 |
| Cookies | Sesión HttpOnly/SameSite=Lax; CSRF SameSite=Lax. `Secure=false` en HTTP loopback local |
| Backend y frontend locales | Health/API 200 en `127.0.0.1:8088`; frontend 200 en `127.0.0.1:5173` |
| PostgreSQL | 16.16 healthy en `127.0.0.1:5433`; migraciones V1–V8 |
| GitHub Actions `verify` | PASS; ambos checks para `e375440a188edb61644c2b09aa1dc9879b3fadb0` |

El Playwright aislado cubrió login/logout, cliente, cuentas, consignación, lectura individual, corrección vinculada, transferencia, retiro, reversión y conciliación. No escribió en la base principal.

## Conservación de datos y privilegios

- Se creó un respaldo custom-format previo a la migración y se restauró en un PostgreSQL aislado. Los conteos y hashes por fila de clientes, cuentas, operaciones y movimientos coincidieron con el origen.
- La migración de roles se ejecutó dos veces en la copia restaurada; ambas ejecuciones fueron seguras y no alteraron datos. Después se aplicó V8 desde V7 con `banking_migrator`.
- La base principal se migró tras verificar restauración y correspondencia de credenciales. El volumen `prueba-tecnica-_banking-postgres-data` se conservó; se creó además un respaldo custom-format postmigración.
- Conteos principales después del cambio: 12 clientes, 20 cuentas, 24 operaciones y 33 movimientos. Los hashes de campos originales coinciden; V8 añadió `initiated_by='legacy'` a las 24 operaciones históricas.
- `banking_runtime` no es superusuario, propietario ni miembro de otros roles; no tiene `CREATE` en base/esquema y no puede crear roles, modificar operaciones/movimientos ni escribir en el historial Flyway. El arranque del backend con runtime funcionó en una copia restaurada y en la base principal.

## Rendimiento financiero local

El benchmark guardado se ejecutó antes de la autenticación y de medir las rutas de corrección. No se repitió carga contra la base de aceptación humana.

- 28 escenarios, 1,204 solicitudes HTTP 200, 0 errores; concurrencia máxima 50.
- Operaciones registradas: 172 consignaciones, 172 retiros y 172 transferencias.
- Invariantes: saldo total esperado `$1,000,000.00`, disponible igual al saldo contable y cierre de extracto igual al saldo.
- A 50 usuarios, p95 observado: 266.84–1,369.73 ms; throughput: 42.18–169.99 solicitudes/s.
- Son mediciones locales, no una proyección de producción, ni un benchmark de las nuevas rutas autenticadas.

El JSON completo está en [financial-benchmark.json](./financial-benchmark.json).

## Seguridad de dependencias e imágenes

- La revisión Maven previa de las nuevas dependencias Spring Security no reportó avisos (`[]`); `npm audit` reportó 0 vulnerabilidades en la revisión previa. Los manifiestos y lockfiles no cambiaron después.
- OSV no reportó vulnerabilidades para las imágenes locales finales:
  - Backend: `sha256:aafb0bb16ee0929175ff39f4f69857e45fb4d98482c2c80f99745d7c8c36f971`
  - Frontend: `sha256:3e4094ef46d8d40368e3e772ed2fec79b045e6f680f1c129ef9f764e92a01522`
  - PostgreSQL: `sha256:f94cb2aa80404b199c6fda42c262252d24e63f69d6eabeacad90464b9c009c52`
- Grype no está instalado. OSV no entregó inventario por paquete, identificadores CVE, versión corregida o aplicabilidad al no encontrar avisos. No se repitió el escaneo Trivy bloqueado.
- La auditoría de imágenes es **parcial**: no se afirma certificación integral ni ausencia universal de vulnerabilidades.
- Los runs CI `47109338616` y `47109347988` fallaron en la primera solicitud al frontend durante su arranque. Sus logs imprimieron credenciales aleatorias efímeras del stack de pruebas; no eran credenciales locales ni de producción y el teardown Compose terminó correctamente en ambos runs. El workflow ahora registra máscaras antes de exportarlas al entorno y reintenta errores transitorios de readiness; los dos checks del SHA actual pasan.

## Fidelidad, gates y dictamen

- D-01: corrección por compensación/sustitución y reversión auditable preservan los movimientos confirmados. La equivalencia con CRUD convencional sigue **pendiente de aprobación humana**; no se declara aprobada ni se introducen tipos financieros adicionales.
- Los objetivos internos de cobertura crítica 85/80, Maven, frontend, Playwright y permisos se verificaron localmente.
- CI del PR #13: ambos checks `verify` aprobaron sobre `e375440a188edb61644c2b09aa1dc9879b3fadb0`.
- Aceptación humana pendiente. No integrar en `main` ni publicar `v1.0.0` sin GO humano expreso.
- La versión candidata `v0.9.0-rc.2` solo procede después de completar los gates protegidos y acreditar el SHA definitivo.
