# ADR-001: Runtime y stack del bootstrap

- Estado: aceptado para I01-A
- Fecha: 2026-11-30

## Contexto

El producto requiere un backend Java y el entorno local dispone de Java 21. El generador oficial de Spring disponible durante I01-A ofrece Spring Boot 4.2.0 como versión estable y soporta Java 21.

## Decisión

Usar Java 21, Maven Wrapper y Spring Boot 4.2.0 para el backend. El metadato del generador lo identifica como `4.2.0.RELEASE`, pero el artefacto publicado en Maven Central usa la coordenada `4.2.0`; el POM usa esta última. La revisión 1.2 incorpora en I01-A Spring Web, Actuator, Spring Boot Test, PostgreSQL, JPA, Flyway, Docker, OpenAPI y Testcontainers para probar la conectividad real antes de iniciar negocio.

## Consecuencias

El repositorio no depende de una instalación global de Maven. Toda dependencia posterior debe ser compatible con Spring Boot 4.2.0 y quedar fijada en el POM. La elección sustituye la referencia propuesta a "Spring Boot 3.x" del documento original y queda registrada para no presentarla como una condición anterior.
