# Límites de arquitectura para módulos reales

Trinity es un monolito modular. El objetivo es conservar reglas bancarias independientes de HTTP, JPA y PostgreSQL sin convertir la fundación en una colección de interfaces vacías.

```text
HTTP controller -> input port / use case -> domain -> output port
                                                ^
JPA adapter ------------------------------------|
```

| Zona | Puede conocer | No puede conocer |
|---|---|---|
| `client.domain` | Java y reglas de negocio | Spring, JPA, HTTP |
| `client.application` | Dominio y puertos | MVC y repositorio JPA concreto |
| `client.infrastructure.api` | DTO, Bean Validation, caso de uso | `EntityManager` |
| `client.infrastructure.persistence` | JPA, mapeo y puerto de salida | Controladores |
| `shared.api` | Convenciones HTTP transversales | Reglas de cliente/cuenta |

La regla se comprobará con pruebas estructurales cuando I-02 cree paquetes reales. Antes de ello, una prueba ArchUnit sería vacía y no demostraría diseño.
