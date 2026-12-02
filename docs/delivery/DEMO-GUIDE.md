# Guía de demostración

## Inicio

```powershell
docker compose up --build -d --wait
```

Abrir:

- Frontend: `http://127.0.0.1:5173`
- Swagger: `http://127.0.0.1:8088/swagger-ui.html`
- Health: `http://127.0.0.1:8088/actuator/health`

## Circuito recomendado

1. Registrar dos clientes adultos.
2. Crear una cuenta ahorro y una cuenta corriente.
3. Consignar COP 1.000.000 en ahorro.
4. Transferir COP 300.000 al corriente.
5. Retirar COP 100.000 del corriente.
6. Verificar COP 700.000 / COP 200.000.
7. Consultar movimientos y extracto.
8. Intentar un retiro mayor al disponible.
9. Intentar eliminar un cliente con cuentas.
10. Intentar cancelar una cuenta con saldo.
11. Reiniciar Compose y verificar persistencia.

## Detención

```powershell
docker compose down
```
