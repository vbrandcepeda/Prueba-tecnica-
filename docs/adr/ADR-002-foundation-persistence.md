# ADR-002: Persistencia verificable desde la fundación

- Estado: aceptado para I01-A, revisión 1.2
- Fecha: 2026-11-30

## Contexto

La primera base debe validar temprano la conexión Java-PostgreSQL y el mecanismo de evolución DDL. Postergar esta integración dejaría el principal riesgo técnico para después de implementar negocio.

## Decisión

I01-A usa PostgreSQL 16.6, Spring Data JPA, Flyway, Docker Compose y Testcontainers 1.21.4. Flyway crea y administra el esquema `banking`; Hibernate solo valida futuras entidades, no genera DDL. La migración V1 establece el esquema sin crear entidades financieras ficticias.

## Consecuencias

El backend requiere una base de datos para iniciar fuera de pruebas. Docker Compose proporciona una ruta local reproducible, y Testcontainers verifica PostgreSQL real durante pruebas. Las tablas de clientes, cuentas y movimientos se crean únicamente cuando sus incrementos tengan comportamiento asociado.
