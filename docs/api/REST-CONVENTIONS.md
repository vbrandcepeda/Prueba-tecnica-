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

Las rutas usarán sustantivos en plural y versión explícita: `/api/v1/customers`. Los identificadores se transportarán como UUID y las fechas en ISO-8601.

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

Los errores `customer_not_found` y `customer_already_exists` se emiten por los casos de uso de I-02. `customer_has_accounts` y su conflicto HTTP 409 se incorporarán en I-03, junto con la relación real a productos; no se declara una excepción ficticia antes de que exista ese caso de uso.
