# ADR-002: Persistencia verificable desde la fundación

- Estado: aceptado para I01-A, revisión 1.2
- Fecha: 2026-11-30

## Contexto

La primera base debe validar temprano la conexión Java-PostgreSQL y el mecanismo de evolución DDL. Postergar esta integración dejaría el principal riesgo técnico para después de implementar negocio.

## Decisión

I01-A usa PostgreSQL 16.16, Spring Data JPA, Flyway, Docker Compose y Testcontainers 1.21.4. Flyway crea y administra el esquema `banking`; Hibernate solo valida futuras entidades, no genera DDL. La migración V1 establece el esquema sin crear entidades financieras ficticias.

La decisión inicial daba propiedad del esquema y permiso `CREATE` a nivel de base al usuario de aplicación para que Flyway ejecutara V1. Ese arreglo histórico permitía crear esquemas adicionales y queda sustituido por la separación actual de roles que se detalla a continuación.

## Resolución de mínimo privilegio

La administración de PostgreSQL, las migraciones y la operación normal usan roles separados:

- `trinity_admin` administra la base y se conserva fuera del proceso backend.
- `banking_migrator` es propietario del esquema y los objetos de Flyway; lo utiliza únicamente el servicio de migración de Compose.
- `banking_runtime` tiene conexión, `USAGE` del esquema y DML necesario para la aplicación, pero no es propietario, no hereda roles y no tiene `CREATE` en base ni esquema.

V8 añade atribución del operador y privilegios de runtime. Flyway history y las tablas `financial_operations` y `financial_movements` son de solo lectura para runtime; la aplicación inserta registros nuevos en lugar de actualizar/eliminar los existentes. Un bloqueo advisory serializa correcciones/reversiones sin conceder `UPDATE` sobre el historial.

En bases nuevas, `10-create-application-role.sql` crea los roles antes de ejecutar Flyway. El servicio `migrate` aplica V1–V8 y el backend runtime depende de su terminación exitosa y deshabilita Flyway. El contenedor backend no recibe la credencial del migrador.

En volúmenes existentes, respaldar y verificar la restauración antes de cualquier intervención. Ejecutar `scripts/migrate-existing-postgres-role.sql` con permisos de superusuario y credenciales locales configuradas, y luego iniciar Compose para que `migrate` aplique V8. El script valida la base y los nombres de roles, transfiere propiedad de objetos, revoca DDL y permisos heredados, es repetible y no modifica filas ni volúmenes. El rol bootstrap original queda sin inicio de sesión; el administrador separado mantiene la propiedad de la base.

Compose requiere credenciales locales fuera del repositorio. `scripts/generate-local-credentials.ps1` crea los valores ausentes sin sobrescribir los existentes; `scripts/show-demo-credentials.ps1` imprime las credenciales de operador solo en la terminal local.

## Consecuencias

El backend requiere una base de datos para iniciar fuera de pruebas. Docker Compose proporciona una ruta local reproducible, y Testcontainers verifica PostgreSQL real durante pruebas. Las tablas de clientes, cuentas y movimientos se crean únicamente cuando sus incrementos tengan comportamiento asociado.
