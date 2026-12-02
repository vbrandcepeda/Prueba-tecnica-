# I-05 — Frontend administrativo

## Estado

- Rama: `feature/I05-administrative-frontend`
- Base: `develop` integrado en `3af2dd2`, publicado como `v0.4.0`.
- Frontend: React 19 y TypeScript con Vite.
- Contenedor: Nginx 1.27 y proxy `/api` al backend.
- Puerto local: `http://127.0.0.1:5173`.

## Verificaciones realizadas

| Control | Resultado |
|---|---|
| Frontend lint | PASS |
| Frontend build | PASS |
| Backend Maven verify | PASS; 28 pruebas |
| Docker Compose | PASS; db, backend y frontend saludables |
| Health backend | PASS; `status: UP` |
| Frontend HTTP | PASS; HTTP 200 |
| Proxy API desde Nginx | PASS; `/api/v1/customers`, cuentas y transacciones |
| Circuito navegador | PASS; cliente, dos cuentas, consignación, transferencia y retiro |

## Datos sintéticos y persistencia

El circuito de prueba registró el cliente sintético Ana Perez, una cuenta ahorro y una cuenta corriente:

- Consignación: COP 1.000.000.
- Transferencia ahorro → corriente: COP 300.000.
- Retiro corriente: COP 100.000.
- Saldo ahorro: COP 700.000.
- Saldo corriente: COP 200.000.
- Saldo total: COP 900.000.

Después de reiniciar los contenedores, las cuentas conservaron COP 700.000 y COP 200.000 y el historial conservó las tres operaciones confirmadas. El volumen PostgreSQL no fue eliminado.

## Corrección encontrada durante E2E

El envío del primer formulario intentaba llamar `event.currentTarget.reset()` después de una llamada asíncrona. React ya había liberado el objeto del evento. Se conservó la referencia al elemento `formElement` antes de esperar la API; el circuito pudo continuar.

## Entregables

- Dashboard administrativo.
- Gestión real de clientes.
- Gestión real de cuentas.
- Consignaciones, retiros y transferencias.
- Historial de operaciones.
- Confirmación de eliminación.
- Estados de carga, éxito y error.
- Diseño adaptable.
- Integración Docker Compose.
- Proxy restrictivo `/api`.

## GATE-05

I-05 queda preparado para revisión humana. Antes de iniciar I-06, el responsable debe revisar el circuito completo, comprobar los rechazos financieros visibles y decidir GO/NO-GO. I-06 e I-07 no se iniciaron.
