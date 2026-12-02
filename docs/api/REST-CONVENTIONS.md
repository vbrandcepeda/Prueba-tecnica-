# Convenciones REST

Estas convenciones entran en vigor para los primeros recursos reales de I-02. La fundación no crea controladores simulados solo para demostrar errores.

## Recursos y respuestas

| Situación | Código | Respuesta |
|---|---:|---|
| Consulta o actualización correcta | 200 | JSON del recurso |
| Creación correcta | 201 | JSON del recurso y encabezado `Location` |
| Eliminación correcta | 204 | Sin cuerpo |
| Entrada inválida | 400 | `application/problem+json` |
| Recurso inexistente | 404 | `application/problem+json` |
| Conflicto de regla o estado | 409 | `application/problem+json` |
| Autenticación/autorización futura | 401 / 403 | `application/problem+json` |

Las rutas usan sustantivos en plural y versión explícita: `/api/v1/customers` y `/api/v1/accounts`. Los identificadores se transportan como UUID y las fechas en ISO-8601. Las transiciones de estado son acciones explícitas (`/activate`, `/inactivate`, `/cancel`), no mutaciones genéricas de saldo.

## Errores uniformes

La infraestructura incluye `ApiExceptionHandler` para JSON inválido y Bean Validation. Devuelve el estándar RFC 9457 `ProblemDetail` y añade dos propiedades estables:

```json
{
  "type": "urn:trinity:error:validation_error",
  "title": "Bad Request",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "code": "validation_error",
  "violations": [{ "field": "email", "message": "must be a well-formed email address" }]
}
```

Los errores `customer_not_found`, `customer_already_exists`, `customer_has_accounts`, `account_not_found`, `account_number_conflict` y `account_state_conflict` se emiten por casos de uso reales. Los saldos no son atributos actualizables en I-03; cualquier operación monetaria llegará en I-04 y conservará el mismo contrato de errores.
