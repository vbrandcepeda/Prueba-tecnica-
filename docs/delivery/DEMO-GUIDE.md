# Guía de demostración

## Inicio

```powershell
.\scripts\generate-local-credentials.ps1
docker compose up --build -d
```

El script conserva valores existentes y solo genera credenciales ausentes en `.env`, que está ignorado por Git. Para recuperar las credenciales del operador, ejecuta `.\scripts\show-demo-credentials.ps1` en una terminal local y no compartas ni captures la salida.

Para rotar exclusivamente la contraseña del operador, sin imprimirla ni cambiar las credenciales de PostgreSQL:

```powershell
.\scripts\generate-local-credentials.ps1 -RotateDemoOperatorPassword
docker compose up -d --no-deps --force-recreate backend
```

La recreación del backend carga la nueva contraseña e invalida las sesiones activas. No reinicia Docker ni la base de datos y no elimina el volumen persistente. El flujo automatizado prueba la rotación con valores ficticios y confirma que la salida no contiene la contraseña.

Verifica:

```powershell
docker compose ps
curl.exe http://127.0.0.1:8088/actuator/health
curl.exe -I http://127.0.0.1:5173/
```

Inicia sesión con las credenciales locales de operador.

## URLs

- Frontend: `http://127.0.0.1:5173`
- Swagger: `http://127.0.0.1:8088/swagger-ui.html`
- Health: `http://127.0.0.1:8088/actuator/health`

Swagger y las rutas de clientes/cuentas/transacciones requieren una sesión autenticada. Inicia sesión en el frontend desde el mismo host, abre Swagger, obtiene un token con `GET /api/auth/csrf` y autoriza `csrfToken` con ese valor antes de ejecutar solicitudes que modifican datos. El navegador envía la cookie de sesión `HttpOnly`; el endpoint health público solo devuelve el estado general.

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

## Pruebas automatizadas aisladas

Las pruebas Playwright financieras crean y conservan historial financiero; ejecútalas únicamente contra un Compose de prueba con volumen desechable, nunca contra el entorno de aceptación humana. El benchmark financiero también requiere un entorno desechable y el argumento `--confirm-disposable-database`; no borra filas por SQL.

## Detención

```powershell
docker compose down
```
