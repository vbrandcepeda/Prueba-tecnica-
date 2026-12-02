# Diseño de I-03 — Cuentas financieras

## Límite del módulo

Account administra el ciclo de vida administrativo de productos financieros. Account consulta al cliente mediante `ManageCustomersUseCase`; Customer pregunta por productos mediante `CustomerAccountReferenceChecker`. Ningún módulo accede al adaptador JPA del otro y no existe dependencia circular.

## Modelo y persistencia

`banking.accounts` se crea en Flyway V3 con UUID, FK restrictiva a `customers`, número único, tipo, estado, `NUMERIC(19,2)` para saldo/disponible, bandera GMF y auditoría. La unicidad SQL es la garantía final frente a concurrencia; el servicio además reintenta si una generación colisiona.

## Interpretaciones explícitas

| Tema | Decisión de I-03 | Motivo |
|---|---|---|
| Saldo inicial | `0.00` | El enunciado no define consignación inicial; esa operación es I-04. |
| Estado inicial | `ACTIVE` para ahorro y corriente | Ahorro activo es requisito; para corriente se adopta el mismo estado hasta que exista una regla distinta. |
| Saldo disponible | Igual al saldo | No hay reservas ni sobregiros definidos. |
| Sobregiro | No definido | No se inventa una política financiera. |
| Reactivación cancelada | No permitida | Cancelar representa cierre del producto. |
| Cambios administrativos | Solo GMF | Tipo, titular, número y saldos son invariantes u otras responsabilidades. |

## Estados

```text
ACTIVE <-> INACTIVE
ACTIVE/INACTIVE --saldo 0--> CANCELLED
CANCELLED --x--> ACTIVE
```

I-04 añadirá consignaciones, retiros y transferencias con transacciones ACID; será el único módulo autorizado para alterar saldos.
