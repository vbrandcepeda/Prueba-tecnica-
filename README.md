# Trinity Banking Core

Proyecto de prueba técnica para una entidad financiera. El producto se construye de manera incremental: primero una fundación ejecutable y verificable, después los dominios de clientes, cuentas y operaciones financieras.

## Estado

El repositorio inicia con su gobierno técnico y el incremento `TRINITY-I01-FOUNDATION`. No se deben presentar funciones bancarias como implementadas hasta que sus pruebas y evidencias existan.

## Arquitectura objetivo

- Monolito modular en Java.
- Spring Boot, PostgreSQL y Docker Compose.
- Puertos y adaptadores cuando exista lógica de dominio real.
- Migraciones controladas por Flyway a partir de I01-B.

## Desarrollo

La guía del incremento activo está en `docs/I-01-FOUNDATION.md`. El selector versionado permite relacionar requisitos, componentes, pruebas y evidencia.

No se versionan secretos ni el enunciado original de la prueba hasta confirmar que se puede compartir.
