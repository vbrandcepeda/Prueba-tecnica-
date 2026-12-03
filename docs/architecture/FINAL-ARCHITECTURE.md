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

Flyway aplica migraciones acumulativas e inmutables:

- V1: esquema bancario base.
- V2: clientes.
- V3: cuentas.
- V4: operaciones y movimientos financieros.
- V5: endurecimiento de idempotencia.
- V6–V7: correcciones y vínculos compensatorios auditables.
- V8: separación de privilegios de migración y runtime.

## Seguridad de aplicación

El operador se configura mediante variables locales fuera del repositorio. Spring Security usa BCrypt, sesiones HTTP y protección CSRF; los endpoints administrativos requieren rol `OPERATOR`. Las credenciales de runtime PostgreSQL son independientes de las de migración, y el rol de aplicación no puede modificar el historial financiero confirmado.

## Límites de aceptación

La corrección y reversión conservan el historial mediante compensaciones; no son `UPDATE` ni `DELETE` físicos. La equivalencia con CRUD convencional queda sujeta a la decisión humana D-01. El entorno es una aplicación local de demostración, no un servicio bancario regulado ni un despliegue de producción.
