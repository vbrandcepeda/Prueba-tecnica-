# Informe final de excelencia

## Baseline y candidato

- Baseline histórico: `0fa7fa895dd7bf6c18df65d40a54fbf3ffc83163`; PR #11 integrado.
- Cierre de seguridad trabajado sobre `feature/I06-I07-release-verification` y PR #13 contra `develop`.
- El PR #13 continúa abierto en borrador hasta que el SHA actualizado y sus verificaciones queden acreditados.
- `v0.9.0-rc.1` no se modifica; `v0.9.0-rc.2` queda pendiente de gates y `v1.0.0` requiere aprobación humana expresa.

## Evidencia local

- Backend: Maven `clean verify`, 59/59 pruebas aprobadas; Testcontainers usa PostgreSQL.
- Cobertura crítica comparable (dominio/aplicación de cuentas, clientes y transacciones): 95.52% líneas y 86.76% ramas, superior al gate interno 85/80. Global: 93.09% líneas y 81.88% ramas.
- Frontend: lint, 4/4 pruebas Vitest y build aprobados.
- Playwright aislado: 2/2; incluye login/logout, cliente, cuentas, consignación, consulta, corrección compensatoria, transferencia, retiro y reversión con saldos conciliados.
- Sesión de operador con BCrypt, autorización server-side, CSRF, cookie HttpOnly/SameSite=Lax y puertos loopback.
- PostgreSQL 16.16: migración V8 y roles de administración, migración y runtime separados. `banking_runtime` no tiene privilegios DDL ni permisos para modificar operaciones, movimientos o historial de Flyway.
- Respaldo pre-migración restaurado y comparado por hashes; volumen principal conservado. Conteos finales: 12 clientes, 20 cuentas, 24 operaciones y 33 movimientos.
- El frontend, backend y PostgreSQL permanecen operativos localmente para aceptación humana.

## Seguridad y limitaciones

- OSV no reportó vulnerabilidades para los digests locales. Grype no está instalado; OSV no proporcionó un inventario detallado de paquetes/CVE ni aplicabilidad. El resultado es parcial y no constituye una certificación integral.
- La auditoría Maven de las nuevas dependencias Spring Security no reportó avisos; `npm audit` reportó 0 vulnerabilidades en la revisión previa. No se modificaron manifiestos/lockfiles posteriormente.
- El benchmark guardado (28 escenarios, 1,204 HTTP 200, 0 errores) precede a la autenticación y corrección; no acredita el rendimiento de esas nuevas rutas.
- La corrección y reversión preservan el historial mediante compensación auditable. La equivalencia con CRUD convencional sigue pendiente de aprobación D-01; no se declara aprobada.
- No se realizó despliegue público ni se declara certificación de producción bancaria. La aceptación humana sigue pendiente y no se autoriza `v1.0.0` ni integración en `main`.
