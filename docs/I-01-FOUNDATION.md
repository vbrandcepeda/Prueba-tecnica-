# Trinity Banking Core | I-01 — Fundación estructural y ejecutable

> **TBC · TRINITY-I01-FOUNDATION · Revisión 1.3 · 2026-12-01**
> Estado: **I-01 EN CURSO: endurecimiento técnico y verificación final**. Documento rector con evidencia enlazada; no atribuye capacidades bancarias aún no implementadas.
> Repositorio autorizado: `C:\Users\Manuel\Desktop\Prueba tecnica\Prueba-tecnica-`.

### Registro de evolución 1.3 — desarrollo técnico continuo

Para una prueba técnica individual, I01-A, I01-B e I01-C se consolidan como los bloques de trabajo de una única fundación tecnológica. La continuidad depende de criterios técnicos comprobables —código funcional, pruebas aprobadas, repositorio consistente y pendientes conocidos—, no de autorizaciones administrativas entre bloques. La revisión humana se conserva para merges, cambios arquitectónicos sustanciales y entrega final. Esta regla reemplaza las referencias anteriores que exigían detener el desarrollo en cada gate.

**Estado acreditado al iniciar I01-B:** PR #1 integrado en `develop` con commit `0073cad`; el contenido revisado `9a1c9da` está incluido. La fundación conserva sus limitaciones: no hay clientes, cuentas ni transacciones implementados.

### Registro de evolución 1.1

La revisión humana aprobó que `I01-A` sea un *Walking Skeleton*: además del plano estructural debe incluir un backend Spring Boot mínimo, compilable, probado y con `GET /actuator/health`. No introduce reglas bancarias, persistencia, JWT ni frontend funcional. Esta decisión evita una fase documental aislada y conserva los gates B y C para integración y verificación reales.

### Registro de evolución 1.2

La decisión de ingeniería posterior consolida en `I01-A` la fundación tecnológica completa: PostgreSQL, JPA, Flyway, Docker Compose, OpenAPI y pruebas de integración. El objetivo es que el primer incremento acredite conectividad real API-base de datos y no solo salud del proceso. No incorpora entidades ni reglas bancarias. `I01-B` queda reservado para endurecer la reproducibilidad, CI, seguridad de configuración y verificación independiente de la misma base.

## 1. Propósito y alcance del producto

**Problema:** una entidad financiera necesita que sus trabajadores administren clientes, productos financieros y movimientos, preservando la integridad de los saldos y permitiendo consultar estados de cuenta.

**Solución:** aplicación web administrativa, API REST Java, monolito modular hexagonal, PostgreSQL y ejecución reproducible con Docker. El objetivo final es una entrega `v1.0.0` demostrable y sustentable, no un sistema bancario regulado listo para producción real.

Fuente normativa del ejercicio: [enunciado original de Trinity](reference/Prueba-Tecnica.pdf), páginas 1–3. Las decisiones adicionales de este documento son propuestas del proyecto, no requisitos atribuidos a Trinity.

### Alcance de I-01

Establecer una plataforma ejecutable, reproducible, verificable y documentada. No implementar aún clientes, cuentas, movimientos, autenticación JWT, frontend funcional ni despliegue público. Las vistas incluidas son objetivos visuales de la entrega final. No crear clases vacías para aparentar arquitectura ni pruebas vacías para aparentar cobertura.

## 2. Metodología y gobernanza

Desarrollo iterativo e incremental, Lean, delimitación estratégica de dominios (DDD), arquitectura de puertos y adaptadores, C4, ADR, pruebas orientadas a comportamiento, CI y Git Flow simplificado. La denominación interna EDIE (Evidence-Driven Incremental Engineering) agrupa estas prácticas; no es una certificación o estándar externo.

**Ciclo:** requisito → decisión → caso de uso → criterio de aceptación → implementación → prueba → evidencia → revisión humana → release.

| Fase | Rama | Tag | Resultado | Gate |
|---|---|---|---|---|
| I01-A | feature/I01-A-structural-bootstrap | v0.1.0-alpha.1 | Fundación tecnológica integrada | G-I01-A |
| I01-B | feature/I01-B-executable-foundation | v0.1.0-alpha.2 | Endurecimiento y verificación independiente | G-I01-B |
| I01-C | feature/I01-C-verified-foundation | v0.1.0 | Fundación verificada | G-I01-C |

```mermaid
flowchart LR
 A[Diseño A] --> GA{G-I01-A}
 GA -->|Aprobado| B[Construcción B]
 B --> GB{G-I01-B}
 GB -->|Aprobado| C[Verificación C]
 C --> GC{G-I01-C}
 GC -->|Aprobado| D[v0.1.0 en main]
 D --> E[I-02 Clientes]
```

Cada gate exige evidencia real y revisión humana. Un FAIL, BLOCKED o NOT_RUN obligatorio impide el cierre; N/A requiere justificación y no puede sustituir una prueba aplicable. Los tags son anotados y apuntan a commits revisados, no a cambios sin commit. No mover tags publicados ni fabricar historial.

## 3. Arquitectura objetivo

### C1 — Contexto
```mermaid
flowchart LR
 U[Trabajador de la entidad financiera] -->|Administra clientes y cuentas| T[Trinity Banking Core]
 T -->|Consulta y registra movimientos| U
```

### C2 — Contenedores
```mermaid
flowchart LR
 U[Operador] --> F[Frontend React y TypeScript - futuro]
 F -->|HTTP REST JSON| B[Backend Java Spring Boot]
 B -->|JDBC / JPA| P[(PostgreSQL 16)]
```

### C3 — Componentes y dependencias
```mermaid
flowchart TD
 T[Transacciones] -->|Puerto de cuentas| A[Cuentas]
 A -->|Puerto de consulta de cliente| C[Clientes]
 T --> S[Contratos compartidos mínimos]
 A --> S
 C --> S
```

La consulta de dependencias cliente-cuenta para eliminar clientes deberá coordinarse en aplicación sin introducir un ciclo de módulos; la FK restrictiva será la última barrera de integridad.

```mermaid
flowchart LR
 HTTP[Controller REST] --> IN[Puerto de entrada]
 IN --> APP[Servicio de aplicación]
 APP --> DOM[Entidad de dominio]
 APP --> OUT[Puerto de persistencia]
 JPA[Adaptador JPA] -. implementa .-> OUT
 JPA --> DB[(PostgreSQL)]
```

| Capa | Responsabilidad | Restricción |
|---|---|---|
| domain/entity | Invariantes y comportamiento | Sin dependencia de Spring MVC ni JPA |
| application/service | Casos de uso y coordinación | Depende de dominio y puertos, no de repositorios concretos |
| application/port | Contratos de entrada y salida | No referencia infraestructura |
| infrastructure/controller | HTTP, DTO, validación de formato | No accede directamente a persistencia |
| infrastructure/persistence | Entidades JPA, repositorios, mapeo | Implementa contratos internos |
| config | Composición e inyección | Sin reglas financieras |

C4 nivel código se completa por módulo cuando exista implementación. Spring puede delimitar transacciones en la capa de aplicación mediante una configuración/adaptador o una anotación justificada por ADR; no se declara un dominio puro si importa infraestructura.

### Modelo relacional conceptual (futuro)
```mermaid
erDiagram
 CLIENTE ||--o{ CUENTA : posee
 CUENTA ||--o{ MOVIMIENTO : registra
 OPERACION ||--|{ MOVIMIENTO : agrupa
 CLIENTE {
   uuid id PK
   string tipo_identificacion
   string numero_identificacion
   string nombres
   string apellido
   string correo
   date fecha_nacimiento
   timestamp fecha_creacion
   timestamp fecha_modificacion
 }
 CUENTA {
   uuid id PK
   uuid cliente_id FK
   string numero_cuenta UK
   string tipo
   string estado
   decimal saldo
   decimal saldo_disponible
   boolean exenta_gmf
   timestamp fecha_creacion
   timestamp fecha_modificacion
 }
 OPERACION {
   uuid id PK
   string tipo
   decimal monto
   timestamp fecha
 }
 MOVIMIENTO {
   uuid id PK
   uuid cuenta_id FK
   uuid operacion_id FK
   string naturaleza
   decimal monto
   decimal saldo_resultante
   timestamp fecha
 }
```

Propuesta: dinero mediante BigDecimal y NUMERIC con precisión y escala explícitas; nunca float/double. Numeración como texto de diez dígitos con unicidad y prefijo validado. FK sin eliminación en cascada de cuentas. Transferencia atómica con movimientos correlacionados, orden de bloqueo consistente o control optimista con reintentos acotados. Todo esto pertenece a incrementos futuros.

## 4. Selector maestro de alcance

El selector es un registro versionado, no una aplicación adicional. Debe permitir filtrar por requisito, componente, incremento, entregable, prioridad, estado y evidencia. No confundir estado de trabajo (NOT_STARTED, IN_PROGRESS, READY_FOR_REVIEW, VERIFIED, BLOCKED, DELIVERED) con resultado de prueba (PASS, FAIL, BLOCKED, NOT_RUN, N/A).

| Componente | Alcance | Incremento |
|---|---|---|
| CMP-01 | Clientes | I-02 |
| CMP-02 | Cuentas | I-03 |
| CMP-03 | Transacciones | I-04 |
| CMP-04 | Frontend | I-05 |
| CMP-05 | Persistencia | I-01–I-04 |
| CMP-06 | Infraestructura | I-01–I-07 |
| CMP-07 | Calidad y seguridad | Transversal |

### Matriz de trazabilidad inicial

M = obligatorio explícito; O = opcional explícito; E = tema de evaluación del encabezado; P = decisión propuesta. Todas las filas están NOT_STARTED salvo validación futura. IDs internos, no oficiales.

| ID | Clase | Requisito / criterio verificable | Incremento | Prueba objetivo |
|---|---|---|---|---|
| RF-CLI-01 | M | Crear cliente con id, tipo y número de identificación, nombres, apellido, correo, nacimiento y fechas | I-02 | CLI-01 alta completa |
| RF-CLI-02 | M | Actualizar datos y calcular última modificación | I-02 | CLI-02 actualización |
| RF-CLI-03 | M | Eliminar cliente permitido | I-02 | CLI-03 eliminación |
| RF-CLI-04 | M | No crear ni mantener menores de edad; verificar también al actualizar nacimiento | I-02 | CLI-04 límites de edad |
| RF-CLI-05 | M | Impedir eliminación con productos vinculados | I-03 | CLI-05 FK y servicio |
| RF-CLI-06 | M | Fecha de creación automática | I-02 | CLI-06 fecha |
| RF-CLI-07 | O | Correo válido | I-02 | CLI-07 formato |
| RF-CLI-08 | O | Nombres y apellido de mínimo dos caracteres | I-02 | CLI-08 longitud |
| RF-ACC-01 | M | Solo ahorro o corriente | I-03 | ACC-01 tipos |
| RF-ACC-02 | M | Cuenta vinculada a cliente existente | I-03 | ACC-02 FK |
| RF-ACC-03 | M | Atributos: id, tipo, número, estado, saldo, exenta GMF, fechas, titular | I-03 | ACC-03 contrato |
| RF-ACC-04 | M | Ahorro nunca negativo | I-03/04 | ACC-04 restricción |
| RF-ACC-05 | M | Activar e inactivar ambas clases | I-03 | ACC-05 estados |
| RF-ACC-06 | M | Número automático, único, diez dígitos, 53 ahorro y 33 corriente | I-03 | ACC-06 unicidad y prefijos |
| RF-ACC-07 | M | Ahorro activa por defecto | I-03 | ACC-07 estado inicial |
| RF-ACC-08 | M | Cancelar solo con saldo cero | I-03 | ACC-08 cancelación |
| RF-ACC-09 | M | Fecha de creación automática | I-03 | ACC-09 fecha |
| RF-ACC-10 | M | Actualizar saldo tras transacción exitosa | I-04 | TX-01 saldo |
| RF-TXN-01 | M | Solo consignación, retiro y transferencia | I-04 | TX-02 tipos |
| RF-TXN-02 | M | Actualizar saldo y saldo disponible | I-04 | TX-03 saldos |
| RF-TXN-03 | M | Transferencia entre cuentas existentes | I-04 | TX-04 existencia |
| RF-TXN-04 | M | Crédito destino y débito origen | I-04 | TX-05 doble movimiento y rollback |
| RF-TXN-05 | M | Consultar estados de cuenta y movimientos | I-04 | TX-06 consultas |
| RF-API-01 | M | CRUD clientes, productos, transacciones y REST; aclarar mutación histórica | I-02–04 | API contratos |
| RNF-01 | M | Backend Java | I-01 | compilación Java 21 |
| RNF-02 | M | Hexagonal preferible o MVC | I-01–07 | ADR y pruebas de dependencias |
| RNF-03 | M | SQL admitido; PostgreSQL elegido | I-01 | integración real |
| RNF-04 | M | entity/service/controller/repository | I-01–04 | inspección y reglas |
| RNF-05 | M | JUnit con cobertura Service y Controller | I-02–04 | reportes por capa |
| RNF-06 | M | Git, un repositorio GitHub, commits y push | I-01–07 | historial remoto |
| EV-01 | E | Componentes y Docker | I-01/05 | arranque integrado |
| EV-02 | E | SOLID, patrones, ACID | I-02–04 | código y sustentación |
| EV-03 | E | DDL y DML | I-01–04 | migraciones y operaciones |
| EV-04 | E | Servicios nube utilizados | I-07 | informar uso real o ninguno |
| EV-05 | E | Frontend | I-05 | recorrido UI |
| EV-06 | E | Administración de ramas preferible | I-01–07 | PR y tags |

### Decisiones pendientes del negocio

| ID | Pregunta | Propuesta provisional | Momento límite |
|---|---|---|---|
| D-01 | CRUD de movimientos históricos | Inmutabilidad y reversión auditada; confirmar con evaluador antes de sustituir UPDATE/DELETE | I-04 |
| D-02 | Saldo disponible vs contable | Igual si no existen retenciones ni cupos; documentar fórmula | I-04 |
| D-03 | Sobregiro corriente | No inventar límite; acordar política explícita | I-03 |
| D-04 | Cuenta inactiva/cancelada | Definir operaciones y reactivación permitidas | I-03 |
| D-05 | Estado inicial corriente | Proponer activa y justificar | I-03 |
| D-06 | GMF | Indicador booleano; cálculo de impuesto no solicitado | I-03 |
| D-07 | Edad, fechas y zona | Reloj controlable, fecha civil y límite exacto de 18 años; definir zona | I-02 |
| D-08 | Nube, JWT, cobertura mínima | No asumir exigencia; seguridad antes de exposición pública; reportar cobertura real | I-06/07 |

La implementación financiera usa consulta individual y compensaciones vinculadas para preservar el historial. Esto no se declara equivalente a `UPDATE`/`DELETE` convencional hasta que D-01 sea aceptado por el evaluador.

## 5. Estructura de repositorio y stack

```text
Prueba-tecnica-/
├── .github/workflows/ci.yml
├── backend/
│   ├── .mvn/  mvnw  mvnw.cmd  pom.xml
│   ├── Dockerfile  .dockerignore
│   └── src/
│       ├── main/java/com/trinity/bankingcore/
│       │   ├── BankingCoreApplication.java
│       │   ├── config/  shared/
│       │   └── client/  account/  transaction/  [objetivo]
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── application-docker.yml
│       │   └── db/migration/V1__initialize_database.sql
│       └── test/
├── frontend/README.md
├── docs/
│   ├── requirements/  architecture/  adr/  quality/
│   ├── roadmap/  evidence/I-01/  delivery/
│   └── I-01-FOUNDATION.md
├── docker-compose.yml  .env.example
├── .gitignore  .gitattributes  .editorconfig
└── README.md
```

Cada dominio futuro tendrá `domain/entity`, `application/service`, `application/port/{in,out}`, `infrastructure/controller/dto`, `infrastructure/persistence/{entity,repository,adapter}`. Crear paquetes cuando tengan código real.

| Tecnología | Uso |
|---|---|
| Java 21, Spring Boot 4.2.0, Maven Wrapper | Backend y compilación |
| Spring Web, Validation, Data JPA | REST, validación, persistencia |
| PostgreSQL 16, Flyway (incluido módulo PostgreSQL compatible) | SQL y migraciones |
| Actuator, Springdoc OpenAPI | Salud y documentación |
| JUnit, Mockito, Testcontainers, JaCoCo, ArchUnit | Calidad; reglas no vacías |
| Docker Compose, Dockerfile multi-stage, GitHub Actions | Reproducibilidad y CI |
| React, TypeScript | Frontend futuro |

Fijar versiones compatibles verificadas en el POM y las imágenes antes de construir. No usar latest. Registrar versiones efectivas en evidencia; no inventar compatibilidad ni reportes. ADR mínimos: arquitectura, stack, persistencia, pruebas, estrategia Git y seguridad local. Cada ADR incluye contexto, alternativas, decisión, consecuencias y estado.

## 6. Diseño visual del producto final

Prototipos estáticos originales basados en la dirección visual acordada (azul marino, blanco, gris claro, tablas y navegación lateral). Datos ficticios, sin logotipos oficiales ni integración real. No son las imágenes externas exactas de la conversación anterior. Se entregan SVG locales para evitar enlaces rotos y facilitar edición.

### 6.1 Panel administrativo
![Panel administrativo](assets/01-dashboard.svg)

Indicadores, navegación y movimientos recientes. El panel resume operaciones reales únicamente cuando el backend esté integrado.

### 6.2 Clientes
![Gestión de clientes](assets/02-clientes.svg)

Búsqueda, tabla, registro, edición y eliminación controlada. Mostrar errores de mayoría de edad y de productos vinculados.

### 6.3 Cuentas
![Productos financieros](assets/03-cuentas.svg)

Titular, número, tipo, estado, saldo y acciones permitidas. No permitir editar el saldo directamente.

### 6.4 Transacciones
![Motor transaccional](assets/04-transacciones.svg)

Selección de operación, monto y cuentas; historial con débito/crédito, confirmación y mensajes de error. Mostrar resultados confirmados por la API, no asumir éxito en el frontend.

Accesibilidad objetivo: navegación por teclado, etiquetas explícitas, foco visible, contraste, estados no dependientes exclusivamente del color, formularios con errores asociados y diseño responsive. Estas vistas se implementarán en I-05; I-01 solo conserva su referencia visual.

## 7. TAG 01 — Structural Bootstrap

**Rama:** `feature/I01-A-structural-bootstrap`. **Tag:** `v0.1.0-alpha.1`.

Preflight: comprobar `git status`, `git remote -v`, `git branch -a`, `git log --oneline --all`, `git rev-parse --show-toplevel`, Java, Docker y espacio disponible. Un repositorio sin commits puede devolver error en git log; registrarlo. No sobrescribir archivos existentes.

| ID | Trabajo | Entregable |
|---|---|---|
| A01 | Diagnóstico inicial y fuente primaria | preflight.md |
| A02 | Requisitos completos y prioridades | traceability.md |
| A03 | Ambigüedades | assumptions.md |
| A04 | C1–C3 y modelo relacional | architecture/ |
| A05 | Reglas de dependencias y dominios | dependency-rules.md |
| A06 | ADR de tecnologías y alternativas | adr/ |
| A07 | Estrategia de calidad y gates | quality/ |
| A08 | Roadmap y reglas Git | roadmap/ |
| A09 | Referencias UI y entregables | assets/ y delivery/ |
| A10 | Revisión humana y evidencia | evidence/I-01/A.md |
| A11 | Backend Spring Boot mínimo con Maven Wrapper, Web, Actuator y JUnit | compilación y árbol `backend/` |
| A12 | Contexto y salud HTTP reales | pruebas y `GET /actuator/health` |

Gate A: fuente revisada, trazabilidad completa, decisiones pendientes visibles, diagramas coherentes, stack justificado, backend compilable, PostgreSQL real, Flyway V1, Docker Compose, OpenAPI, pruebas de integración y salud HTTP comprobada. No se exige lógica bancaria.

## 8. TAG 02 — Executable Foundation

**Prerrequisito:** A aprobado. **Rama:** `feature/I01-B-executable-foundation`. **Tag:** `v0.1.0-alpha.2`.

En la revisión 1.2, los componentes tecnológicos B01-B08 pasan a I01-A. I01-B valida reproducibilidad desde clon limpio, CI, configuración segura, límites de red, arquitectura aplicable y correcciones de hallazgos sin incorporar negocio.

| ID | Trabajo | Evidencia |
|---|---|---|
| B01 | Reproducibilidad desde clon limpio | registro independiente |
| B02 | CI con build, pruebas y análisis | ejecución asociada a SHA |
| B03 | Revisión de puertos, usuario y secretos | informe de seguridad local |
| B04 | Corrección de hallazgos de I01-A | commits y evidencia |

### Contrato operativo

```mermaid
flowchart LR
 H[Host localhost] -->|8088:8080| B[Backend no root]
 H -->|5433:5432| P[(PostgreSQL)]
 B -->|db:5432 por red interna| P
 P --> V[(Volumen persistente)]
```

Prerrequisitos del arranque: Docker con Compose, daemon activo, puertos disponibles y acceso inicial a dependencias/imágenes. `docker compose up --build` debe funcionar sin edición manual; valores locales ficticios documentados, sobreescribibles por entorno. No usar los valores de desarrollo en producción. Bind de puertos a 127.0.0.1; backend escucha dentro del contenedor. PostgreSQL saludable antes de iniciar aplicación, health check de backend con herramienta realmente presente en su imagen, Actuator limitado a salud sin detalles sensibles.

| Servicio | Dirección |
|---|---|
| API base | http://localhost:8088 (puede responder 404 sin controlador) |
| Salud | http://localhost:8088/actuator/health |
| Swagger | http://localhost:8088/swagger-ui/index.html |
| OpenAPI | http://localhost:8088/v3/api-docs |
| PostgreSQL | localhost:5433; internamente db:5432 |

V1 define el esquema `banking`. Coordinar la creación de esquemas de Flyway con `default-schema`, `schemas` y el esquema por defecto de Hibernate; la migración debe ejecutarse de forma idempotente respecto a la creación inicial del esquema, sin crear tablas ficticias. `ddl-auto: validate`, `open-in-view: false`. Flyway administra cambios; no editar migraciones aplicadas.

Gate B: compilación, contenedores saludables, V1 aplicada, health UP, OpenAPI y Swagger accesibles, configuración segura, evidencia local real y revisión humana. No declarar ACID financiero ni cobertura de capas inexistentes.

## 9. TAG 03 — Verified Foundation

**Prerrequisito:** B aprobado. **Rama:** `feature/I01-C-verified-foundation`. **Tag estable:** `v0.1.0`.

| ID | Trabajo | Evidencia |
|---|---|---|
| C01 | JUnit y contexto | reportes Maven |
| C02 | PostgreSQL real con Testcontainers | integración ejecutada |
| C03 | Flyway V1 y reinicio | historial y logs |
| C04 | ArchUnit | reglas aplicables, no vacías |
| C05 | JaCoCo | cobertura real; sin umbral artificial |
| C06 | GitHub Actions | run asociado al SHA |
| C07 | Build y smoke Docker | ejecución reproducible |
| C08 | Persistencia y reinicio | evidencia del volumen e historial |
| C09 | Seguridad | revisión de secretos, puertos y privilegios |
| C10 | README desde clon limpio | comandos reproducidos |
| C11 | Sustentación y cierre | acta y decisión humana |

CI desde los primeros cambios ejecutables; C consolida y verifica el pipeline, no difiere todas las pruebas hasta el final. Job Java 21 con `clean verify`, pruebas de integración ejecutadas por Failsafe o configuración equivalente, publicación de reportes y build/smoke Docker. No omitir tests de integración silenciosamente si Docker no está disponible. Permisos mínimos del workflow, dependencias de acciones controladas y sin secretos en logs.

### Comandos objetivo (PowerShell)

```powershell
# Desde raíz
Push-Location backend
.\mvnw.cmd clean verify
Pop-Location
docker compose config --quiet
docker compose up --build -d --wait
docker compose ps
Invoke-RestMethod http://localhost:8088/actuator/health
Invoke-RestMethod http://localhost:8088/v3/api-docs
(Invoke-WebRequest -UseBasicParsing http://localhost:8088/swagger-ui/index.html).StatusCode
docker compose exec -T db pg_isready -U trinity -d trinity_banking
docker compose exec -T db psql -U trinity -d trinity_banking -c 'SELECT version, success FROM banking.flyway_schema_history;'
docker compose down
docker compose up -d --wait
# Repetir consulta de historial y verificar identidad/retención del volumen
docker compose down
```

Los comandos presuponen los nombres propuestos `db`, `trinity`, `trinity_banking` y esquema `banking`; ajustar al contrato efectivo documentado. `docker compose down` conserva volúmenes; nunca usar `down -v` en datos existentes sin autorización. Para probar arranque limpio, usar un proyecto Compose aislado con puertos libres y volumen nuevo. Eliminar únicamente recursos de prueba propios autorizados.

### Matriz de aceptación final I-01

| ID | Control | Evidencia requerida | Estado inicial |
|---|---|---|---|
| G01 | Requisitos y ADR | revisión del documento | NOT_RUN |
| G02 | Java 21 y wrapper | versiones, build | NOT_RUN |
| G03 | Contexto Spring | reporte JUnit | NOT_RUN |
| G04 | PostgreSQL real | integración | NOT_RUN |
| G05 | Flyway V1 | historial success | NOT_RUN |
| G06 | Reinicio sin migración duplicada | historial antes/después | NOT_RUN |
| G07 | Health | 200 y UP | NOT_RUN |
| G08 | OpenAPI | 200 y JSON válido | NOT_RUN |
| G09 | Swagger | 200 y apertura efectiva | NOT_RUN |
| G10 | Compose limpio | build y servicios sanos | NOT_RUN |
| G11 | Persistencia | volumen e historial conservados | NOT_RUN |
| G12 | Usuario no root y bind local | inspección | NOT_RUN |
| G13 | Sin secretos reales | revisión del árbol e historial | NOT_RUN |
| G14 | CI | run verde para SHA evaluado | NOT_RUN |
| G15 | Arquitectura | pruebas aplicables y revisión; módulos ausentes N/A justificado | NOT_RUN |
| G16 | README reproducible | arranque desde clon limpio | NOT_RUN |
| G17 | Git y evidencia | SHA, PR, árbol limpio, tag tras aprobación | NOT_RUN |
| G18 | Comprensión humana | demostración y revisión | NOT_RUN |

Gate C: todos los controles aplicables en PASS, limitaciones registradas, aprobación humana, integración autorizada a main y tag anotado. Si no se dispone de GitHub remoto o Docker, declarar BLOCKED y no cerrar falsamente.

## 10. Estrategia Git

Si el repositorio realmente carece de commits, crear commit raíz `chore: initialize repository metadata` en main; crear develop y rama A. Cada rama nace desde develop actualizado. Integrar A y B a develop tras su gate y etiquetar los commits de integración. C se integra a develop; después de validar el candidato, integrar a main, comprobar el SHA final y crear `v0.1.0`. Push y PR con autorización humana; conservar avance real en remoto para cumplir Trinity.

```mermaid
flowchart TD
 M[main: raíz] --> D[develop]
 D --> A[feature/I01-A]
 A --> DA[develop: alpha.1]
 DA --> B[feature/I01-B]
 B --> DB[develop: alpha.2]
 DB --> C[feature/I01-C]
 C --> DC[develop: candidato]
 DC --> R[main: v0.1.0]
```

Commits orientativos: `docs: define requirements and architecture`, `build: bootstrap Java application`, `build: add Docker development environment`, `build: configure Flyway baseline`, `feat: configure health and OpenAPI`, `test: verify foundation integration`, `ci: automate verification`, `docs: record acceptance evidence`. No crear commits artificiales. No push, merge, tags ni cambios remotos sin autorización correspondiente.

## 11. Entregables finales y roadmap

| ID | Entregable de v1.0.0 | Ruta objetivo | I-01 aporta |
|---|---|---|---|
| ENT-01 | Requisitos y trazabilidad | docs/requirements/ | matriz inicial |
| ENT-02 | Arquitectura y ADR | docs/architecture/; docs/adr/ | diseño y reglas |
| ENT-03 | Backend financiero REST | backend/ | plataforma ejecutable |
| ENT-04 | Base de datos financiera | backend/src/main/resources/db/migration/ | V1 y motor |
| ENT-05 | Frontend administrativo | frontend/ | referencia visual |
| ENT-06 | Infraestructura dockerizada | docker-compose.yml | backend y DB |
| ENT-07 | Pruebas y cobertura | backend/src/test/ | calidad de fundación |
| ENT-08 | Git y CI | .github/workflows/; historial | ramas, tags, pipeline |
| ENT-09 | Expediente de evidencias | docs/evidence/ | expediente I-01 |
| ENT-10 | Manual y sustentación | README.md; docs/delivery/ | arranque y guía inicial |

| Incremento | Versión | Capacidad |
|---|---|---|
| I-01 | v0.1.0 | Fundación verificada |
| I-02 | v0.2.0 | Clientes |
| I-03 | v0.3.0 | Cuentas y reglas referenciales |
| I-04 | v0.4.0 | Motor transaccional, ACID y consultas |
| I-05 | v0.5.0 | Frontend integrado |
| I-06 | v0.9.0 | Calidad integral y seguridad |
| I-07 | v1.0.0 | Entrega final y sustentación |

## 12. Expediente de evidencia y selector legible por máquina

Mantener `docs/evidence/I-01/{A,B,C}.md`, `acceptance-report.md`, `known-limitations.md` e `interview-guide.md`. Reportes grandes como artefactos CI, no como logs masivos en Git. Cada prueba registra SHA, ambiente, fecha, comando, código de salida, resultado observado, referencia al artefacto y limitación. Si se modifica código tras la prueba, volver a verificar el candidato final.

El archivo [selector.yaml](selector.yaml) aporta el registro inicial de componentes, tags, gates y entregables. Es un formato propuesto; no implica integración con un selector existente. Los estados iniciales no son evidencias.

Plantilla de evidencia:

```yaml
criterion: G05
requirement: RNF-03
component: CMP-05
increment: I-01
sha: null
executed_at: null
command: null
exit_code: null
observed: null
artifact: null
result: NOT_RUN
reviewer: null
```

## 13. Sustentación y entrega

La aceptación humana requiere poder explicar y modificar el código sin depender del agente. Preguntas iniciales: ¿por qué monolito modular y hexagonal?, ¿qué es un puerto y adaptador?, ¿DIP frente a DI?, ¿imagen frente a contenedor?, ¿puerto interno frente a publicado?, ¿DDL frente a DML?, ¿Flyway frente a Hibernate?, ¿JUnit unitario frente a integración?, ¿CI frente a CD?, ¿por qué salud UP no demuestra reglas de negocio?, ¿por qué una transacción de Spring no garantiza por sí sola el aislamiento adecuado?

Demostración final: arrancar desde clon limpio; registrar adulto y rechazar menor; crear ahorro y corriente; consignar; transferir y consultar débito/crédito; rechazar retiro inválido y eliminación de cliente con cuenta; comprobar cancelación con saldo cero; mostrar pruebas de rollback, concurrencia, cobertura y CI; explicar decisiones y limitaciones. No afirmar despliegue en nube si no se realizó. Verificar las reglas de Trinity respecto al uso de asistencia de IA y declarar su uso cuando corresponda.

## 14. Mandato de ejecución al agente

1. Leer este documento y el PDF original; comprobar workspace y Git sin modificar nada inicialmente.
2. Ejecutar exclusivamente I01-A, registrar fuentes, decisiones, diagramas, matriz y riesgos. Solicitar revisión humana antes de integrar o etiquetar.
3. Tras aprobación explícita de A, ejecutar I01-B respetando ADR y comandos de verificación. No implementar negocio ni frontend funcional.
4. Tras aprobación explícita de B, ejecutar I01-C; revisar independientemente en lo posible, identificar pruebas no ejecutadas y corregir fallos dentro del alcance.
5. Entregar por fase rama, SHA, cambios, comandos, resultados, evidencias, riesgos, decisiones y dictamen GO/NO-GO. No reportar PASS sin ejecución.
6. Detenerse tras cada gate. No comenzar I-02 sin autorización. La publicación de ramas, merges y tags requiere autorización correspondiente.

**Dictamen inicial:** GO para revisar y comenzar el diseño A; NO-GO para declarar I-01 verificado o iniciar I-02. El repositorio local no ha sido inspeccionado desde esta sesión. No hay resultados de ejecución ni tags acreditados. Las tecnologías, nombres, referencias visuales, gates y roadmap son decisiones propuestas y sujetas a revisión.
