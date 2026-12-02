# Arquitectura final — Trinity Banking Core

## Vista de contexto

Trinity es un monolito modular para administración bancaria local. Un navegador React consume el backend Spring Boot a través de Nginx; el backend usa PostgreSQL mediante puertos y adaptadores JPA; Flyway versiona el esquema.

## Vista de contenedores

- `frontend`: React/TypeScript, Nginx y proxy `/api`.
- `backend`: Spring Boot 4, Java 21, controladores REST y casos de uso.
- `db`: PostgreSQL 16.
- `banking-postgres-data`: volumen persistente local.

## Módulos

- `customer`: dominio y CRUD de clientes.
- `account`: cuentas, estados y GMF.
- `transaction`: consignaciones, retiros, transferencias y compensaciones.
- `shared`: convenciones REST transversales.

## Dependencias

Las reglas financieras viven en `domain` y `application`. Los controladores conocen DTO/puertos; los adaptadores JPA implementan puertos de salida. HTTP y JPA no atraviesan hacia el dominio.

## Concurrencia

Las cuentas se bloquean de forma pesimista durante transferencias y mutaciones financieras/administrativas. Las claves idempotentes usan advisory locks PostgreSQL y huellas SHA-256.

## Persistencia

V1 crea el esquema base, V2 clientes, V3 cuentas, V4 operaciones y movimientos, V5 endurece idempotencia y V6 registra compensaciones.
