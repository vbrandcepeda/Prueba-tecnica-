# ADR-003: Corrección financiera mediante compensación auditable

- Estado: Propuesta para aceptación humana; no se declara equivalencia aprobada con CRUD convencional
- Fecha: 2026-12-03
- Decisión asociada: D-01 de la matriz de aceptación

## Contexto

El PDF solicita CRUD de transacciones y limita las operaciones financieras a consignación, retiro y transferencia. No define cómo modificar o eliminar movimientos ya confirmados. Actualizar o borrar filas confirmadas rompe la trazabilidad del saldo y los extractos.

## Decisión propuesta

- La consulta individual por identificador completa la lectura de una operación.
- La reversión registra una operación de compensación con motivo y vínculo al original; no elimina el movimiento confirmado.
- La corrección registra una compensación y una operación sustituta del mismo tipo permitido, ambas vinculadas a la operación original y al motivo.
- No se modifican ni eliminan físicamente operaciones o movimientos confirmados, y no se introducen nuevos tipos financieros.
- La compensación y sustitución ocurren en una transacción ACID. Se serializa la corrección por operación, se bloquean las cuentas afectadas, se impide una segunda compensación y el rechazo por saldo insuficiente revierte el conjunto.
- Las claves de idempotencia hacen seguras las repeticiones de solicitudes.

## Consecuencias y límite de aprobación

La implementación es una interpretación financiera auditable de las intenciones de actualización y eliminación, no una mutación CRUD convencional. Las pruebas de PostgreSQL y el circuito Playwright acreditan el comportamiento técnico; la equivalencia semántica con el requisito literal sigue pendiente de aprobación del evaluador durante la aceptación humana.
