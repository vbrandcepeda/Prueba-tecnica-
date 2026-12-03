# ADR-002: Persistencia verificable desde la fundación

- Estado: aceptado para I01-A, revisión 1.2
- Fecha: 2026-11-30

## Contexto

La primera base debe validar temprano la conexión Java-PostgreSQL y el mecanismo de evolución DDL. Postergar esta integración dejaría el principal riesgo técnico para después de implementar negocio.

## Decisión

I01-A usa PostgreSQL 16.16, Spring Data JPA, Flyway, Docker Compose y Testcontainers 1.21.4. Flyway crea y administra el esquema `banking`; Hibernate solo valida futuras entidades, no genera DDL. La migración V1 establece el esquema sin crear entidades financieras ficticias.

El usuario de bootstrap/administración está separado del rol de ejecución. La base sigue siendo propiedad del administrador; el rol de aplicación no es superusuario ni puede crear roles, bases de datos o replicación. Es propietario del esquema `banking` y tiene permiso `CREATE` a nivel de base para que Flyway ejecute `CREATE SCHEMA IF NOT EXISTS` en V1; esto permite crear otros esquemas, pero no alterar objetos fuera de los que posee ni administrar la base. Compose requiere `POSTGRES_ADMIN_PASSWORD` y `BANKING_APP_PASSWORD` como secretos externos; el workflow CI los genera de forma efímera. Las bases nuevas y las pruebas crean el esquema a nombre del rol de aplicación. Para volúmenes existentes, ejecutar `scripts/migrate-existing-postgres-role.sql` como superusuario y contra la base configurada después de recrear PostgreSQL con las variables de Compose actualizadas. El script valida la base, es repetible, transfiere únicamente objetos del esquema `banking` y no modifica filas ni volúmenes. El superusuario bootstrap original debe conservar su atributo `SUPERUSER` en PostgreSQL, por lo que el script le deshabilita el inicio de sesión y crea el administrador `trinity_admin` independiente.

## Consecuencias

El backend requiere una base de datos para iniciar fuera de pruebas. Docker Compose proporciona una ruta local reproducible, y Testcontainers verifica PostgreSQL real durante pruebas. Las tablas de clientes, cuentas y movimientos se crean únicamente cuando sus incrementos tengan comportamiento asociado.
