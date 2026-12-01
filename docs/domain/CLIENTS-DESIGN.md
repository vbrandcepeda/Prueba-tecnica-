# Diseño de I-02 — Gestión de clientes

## Responsabilidad

Registrar y administrar clientes adultos. El módulo no administra productos ni movimientos; en I-03 se añadirá la relación con cuentas y la prohibición de eliminar un cliente con productos asociados.

## Datos y reglas

| Dato | Regla inicial |
|---|---|
| `id` | UUID técnico generado por el sistema |
| Tipo y número de identificación | Obligatorios; la combinación será única |
| Nombres y apellidos | Obligatorios, mínimo dos caracteres |
| Correo | Validación de formato cuando se suministre |
| Fecha de nacimiento | Persona de 18 años o más al crear y actualizar |
| Creado / última modificación | Auditados por la aplicación |

## Casos de uso y contratos

| Caso | Método y ruta | Resultado |
|---|---|---|
| Crear | `POST /api/v1/customers` | 201 o 400/409 |
| Consultar uno | `GET /api/v1/customers/{id}` | 200 o 404 |
| Listar | `GET /api/v1/customers` | 200 |
| Actualizar | `PUT /api/v1/customers/{id}` | 200 o 400/404/409 |
| Eliminar | `DELETE /api/v1/customers/{id}` | 204 o 404; 409 desde I-03 si tiene cuentas |

## Pruebas que habilitan I-02

- Dominio: mayoría de edad, identificación única conceptual y cambios válidos.
- Aplicación: coordinación de puertos y respuestas de no encontrado/conflicto.
- Persistencia: migración, unicidad y fechas.
- HTTP: códigos, `ProblemDetail` y formato JSON.
- Integración: PostgreSQL Testcontainers y migración Flyway V2 para clientes.
