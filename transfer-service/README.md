# 🏦 Transfer Service

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-Resource_Server-6DB33F?logo=springsecurity&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-HS256-000000?logo=jsonwebtokens&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Spring_Data-JPA-6DB33F?logo=spring&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200?logo=flyway&logoColor=white)
![MapStruct](https://img.shields.io/badge/MapStruct-1.6.3-E34F26)
![H2](https://img.shields.io/badge/H2-In--Memory-1021FF?logo=databricks&logoColor=white)
![Jetty](https://img.shields.io/badge/Jetty-Servlet-FC390E?logo=eclipsejetty&logoColor=white)
![JUnit5](https://img.shields.io/badge/JUnit-5-25A162?logo=junit5&logoColor=white)

Servicio de negocio del sistema **Bank Transfers**. Expone la consulta de saldo y la transferencia entre cuentas, aplica las reglas de negocio del desafío (comisión, límite diario, saldos no negativos), consulta el tipo de cambio USD → CAD en [Frankfurter](https://frankfurter.dev/) y protege todos sus endpoints con el JWT emitido por el [`authorization-server`](../authorization-server/README.md).

---

## 📑 Contenido

- [Arquitectura](#️-arquitectura)
- [Stack Tecnológico](#️-stack-tecnológico)
- [Estructura del Proyecto](#-estructura-del-proyecto)
- [Endpoints](#-endpoints)
- [Reglas de Negocio](#-reglas-de-negocio)
- [Diagramas de Secuencia](#-diagramas-de-secuencia)
- [Modelo de Datos](#️-modelo-de-datos)
- [Configuración](#️-configuración)
- [Ejecución](#️-ejecución)
- [Pruebas](#-pruebas)

---

## 🏗️ Arquitectura

Arquitectura en capas: `controller` → `service` → `dm` (data model / repositorio), con la integración externa aislada en `integration.exchange`.

```mermaid
flowchart LR
    Client(["👤 Cliente HTTP"])

    subgraph TS["🏦 Transfer Service :8081"]
        direction LR
        SFC["🛡️ SecurityFilterChain<br/>(JWT Resource Server)"]
        AC["🎯 AccountController"]
        TC["🎯 TransferController"]
        AS["⚙️ AccountService"]
        TSV["⚙️ TransferService"]
        REPO["🗂️ AccountRepository<br/>TransactionRepository"]
        EX["🌐 ExchangeClient<br/>(@HttpExchange)"]
        GEH["🚨 GlobalExceptionHandler"]
    end

    DB[("🗄️ H2<br/>account / transaction")]
    FX["💱 api.frankfurter.dev"]

    Client -->|"Bearer JWT"| SFC
    SFC --> AC --> AS --> REPO
    SFC --> TC --> TSV --> REPO --> DB
    TSV --> EX --> FX
    AS -. TransferException .-> GEH
    TSV -. TransferException .-> GEH
```

| Componente | Responsabilidad |
|---|---|
| `SecurityConfig` | Cadena de filtros stateless y `JwtDecoder` HS256 que valida firma, expiración (con tolerancia de reloj) y emisor. |
| `AccountController` / `TransferController` | Endpoints REST; validan la entrada con `@Valid` y delegan en el servicio. |
| `AccountService` | Consulta el saldo de una cuenta. |
| `TransferService` | Reglas de negocio de la transferencia, dentro de una transacción con bloqueo pesimista de las cuentas. |
| `AccountRepository` | `findByNumber` (lectura) y `findForUpdateByNumber` (`PESSIMISTIC_WRITE`). |
| `TransactionRepository` | Transferencias del día por cuenta de origen (límite diario). |
| `ExchangeClient` | Cliente declarativo de Frankfurter (`GET /v2/rates`). |
| `AccountMapper` / `TransactionMapper` | Conversión entidad ↔ DTO con MapStruct. |
| `@ValidCurrency` | Valida la moneda contra la lista configurable `transfer.currencies`. |
| `GlobalExceptionHandler` | Traduce excepciones de dominio, validación y de la API externa al formato `{status, errors, ...}`. |

---

## 🛠️ Stack Tecnológico

| Categoría | Tecnología |
|---|---|
| Lenguaje | Java 17 |
| Framework | Spring Boot 4.2.0 (Spring MVC) |
| Servidor | Jetty (Tomcat excluido) |
| Seguridad | Spring Security OAuth2 Resource Server, Nimbus JOSE (JWT HS256) |
| Persistencia | Spring Data JPA, Hibernate, H2 en memoria, Flyway |
| Cliente HTTP | `RestClient` + interfaces `@HttpExchange` (`@ImportHttpServices`) |
| Mapeo | MapStruct |
| Validación | Jakarta Bean Validation + validador propio `@ValidCurrency` |
| Utilidades | Lombok, Apache Commons Lang |
| Build | Maven (Maven Wrapper incluido) |
| Testing | JUnit 5, Mockito, AssertJ, Spring Boot Test, MockMvc, `MockRestServiceServer` |

---

## 📁 Estructura del Proyecto

```text
transfer-service/
├── src/main/java/dev/carlosramosm/mybank/transfer/
│   ├── TransferServiceApplication.java
│   ├── annotation/
│   │   ├── ValidCurrency.java                 # Restricción de moneda
│   │   └── validator/ValidCurrencyValidator.java
│   ├── config/
│   │   ├── SecurityConfig.java                # Filter chain + JwtDecoder
│   │   └── properties/TransfersProperties.java  # transfer.currencies
│   ├── controller/
│   │   ├── AccountController.java             # POST /api/v1/accounts
│   │   └── TransferController.java            # POST /api/v1/transfers
│   ├── dm/
│   │   ├── model/{Account,Transaction}.java
│   │   └── repository/{Account,Transaction}Repository.java
│   ├── dto/                                   # Contratos JSON de entrada/salida
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java
│   │   └── TransferException.java
│   ├── integration/exchange/
│   │   ├── api/ExchangeClient.java            # @HttpExchange
│   │   ├── config/ExchangeClientConfig.java   # @ImportHttpServices(group = "exchange")
│   │   └── dto/ExchangeRateResponse.java
│   ├── mapper/{Account,Transaction}Mapper.java
│   └── service/{Account,Transfer}Service.java
├── src/main/resources/
│   ├── application.yaml                       # Configuración base
│   ├── application-dev.yml                    # Consola H2 y logs SQL
│   └── db/migration/
│       ├── V1.0__Create_Tables_Transfer.sql   # Esquema
│       └── V1.1__Init_Account_Data.sql        # Escenarios precargados
├── src/test/java/dev/carlosramosm/mybank/transfer/
│   ├── TransferServiceApplicationTests.java   # Seguridad JWT
│   ├── integration/                           # MockMvc + H2
│   ├── support/                               # Base de IT y mock de Frankfurter
│   └── unit/                                  # Servicios, mappers y validador
├── src/test/resources/
│   ├── application-test.yml
│   └── sql/{clean-data,reset-test-data}.sql
├── Dockerfile
└── pom.xml
```

---

## 🌐 Endpoints

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `POST` | `/api/v1/accounts` | `Authorization: Bearer <jwt>` | Consulta el saldo de una cuenta. |
| `POST` | `/api/v1/transfers` | `Authorization: Bearer <jwt>` | Transfiere fondos entre dos cuentas. |
| `GET` | `/h2-console/**` | Público (perfil `dev`) | Consola web de H2. |

Sin token, o con un token expirado, mal firmado o de otro emisor, la respuesta es `401 Unauthorized`.

### `POST /api/v1/accounts`

**Request**

```json
{
  "account": "12345600"
}
```

| Campo | Tipo | Reglas |
|---|---|---|
| `account` | `string` | `@NotBlank` → `error.account.missing` |

**Response `200 OK`**

```json
{
  "status": "OK",
  "errors": [],
  "account_balance": 70000.00
}
```

### `POST /api/v1/transfers`

**Request**

```json
{
  "amount": 5000,
  "currency": "USD",
  "origin_account": "12345600",
  "destination_account": "12345601",
  "description": "Loan Pay"
}
```

| Campo | Tipo | Reglas |
|---|---|---|
| `amount` | `number` (`BigDecimal`) | `@NotNull`, `@Positive`, máximo 2 decimales (`@Digits(18,2)`) |
| `currency` | `string` | `@NotBlank`, debe estar en `transfer.currencies` (`@ValidCurrency`) |
| `origin_account` | `string` | `@NotBlank`. También se acepta `original_account` (alias). |
| `destination_account` | `string` | `@NotBlank`, distinta de la cuenta de origen |
| `description` | `string` | `@NotBlank` |

**Response `200 OK`**

```json
{
  "status": "OK",
  "errors": [],
  "tax_collected": 25.00,
  "CAD": 1.4259
}
```

`CAD` es el tipo de cambio USD → CAD vigente según Frankfurter (ver [supuestos](../DESIGN.md#8-supuestos-sobre-la-especificación)).

### Respuestas de error

Todas las respuestas de error comparten el mismo formato. `tax_collected` es `0.00` y `CAD` se omite.

```json
{
  "status": "ERROR",
  "errors": ["insufficient-funds"],
  "tax_collected": 0.00
}
```

| Escenario | HTTP | `errors` |
|---|---|---|
| Fondos insuficientes para `monto + comisión` | 400 | `insufficient-funds` |
| Tercera transferencia del día ya realizada | 400 | `limit_exceeded` |
| Cuenta de origen o destino inexistente | 400 | `account not found` |
| Origen y destino iguales | 400 | `origin and destination accounts must be different` |
| Campos ausentes o inválidos (Bean Validation) | 400 | Un código por campo, p. ej. `error.amount.missing`, `error.currency.invalid` |
| JSON mal formado o tipos incorrectos | 400 | `malformed request body` |
| API de tipo de cambio no disponible (5xx, timeout) | 502 | `exchange rate service unavailable` |
| Token ausente o inválido | 401 | — |

### cURL

```bash
TOKEN=$(curl -s -X POST localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin123$"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')

curl -s -X POST localhost:8081/api/v1/accounts \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"account":"12345600"}'

curl -s -X POST localhost:8081/api/v1/transfers \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"amount":5000,"currency":"USD","origin_account":"12345600","destination_account":"12345601","description":"Loan Pay"}'
```

---

## 📏 Reglas de Negocio

| Regla | Implementación |
|---|---|
| Comisión de 0.5% si el monto es **superior** a 100 USD, 0.2% en otro caso | `amount > 100`, redondeo `HALF_UP` a 2 decimales. Con exactamente 100 se cobra 0.2%. |
| Saldos nunca negativos | El saldo de origen debe cubrir `monto + comisión`; si no, `insufficient-funds`. |
| Máximo 3 transferencias diarias por cuenta de origen | Se cuentan las transacciones del día; desde la tercera, `limit_exceeded`. |
| Saldos actualizados | Origen: `saldo − monto − comisión`. Destino: `saldo + monto`. |
| Moneda configurable | `transfer.currencies` (hoy solo `USD`); agregar una moneda no requiere cambios de código. |
| Tipo de cambio CAD | `GET https://api.frankfurter.dev/v2/rates?base=USD&quotes=CAD`. |
| Concurrencia | Las dos cuentas se leen con `PESSIMISTIC_WRITE`, siempre en orden de número de cuenta para evitar interbloqueos. Dos transferencias simultáneas desde la misma cuenta se ejecutan en serie. |

Todo el flujo se ejecuta en una sola transacción: si cualquier paso falla, incluida la llamada a Frankfurter, no se modifica ningún saldo ni se registra la transferencia.

---

## 🔄 Diagramas de Secuencia

### 1. Transferencia exitosa

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant F as SecurityFilterChain
    participant TC as TransferController
    participant TS as TransferService
    participant AR as AccountRepository
    participant TR as TransactionRepository
    participant EX as ExchangeClient
    participant FX as Frankfurter

    C->>F: POST /api/v1/transfers (Bearer JWT)
    F->>F: Valida firma, exp e iss
    F->>TC: Despacha petición
    TC->>TC: @Valid TransferRequest
    TC->>TS: fondsTransfer(request)
    Note over TS: @Transactional
    TS->>TS: Origen ≠ destino, calcula comisión
    TS->>AR: findForUpdateByNumber (orden por número de cuenta)
    AR-->>TS: Cuentas bloqueadas
    TS->>TR: Transferencias de hoy de la cuenta de origen
    TR-->>TS: < 3
    TS->>TS: saldo ≥ monto + comisión
    TS->>TS: Actualiza saldos
    TS->>TR: save(transaction)
    TS->>EX: getExchangeRate(USD, CAD)
    EX->>FX: GET /v2/rates?base=USD&quotes=CAD
    FX-->>EX: [{rate: 1.4259}]
    EX-->>TS: rate
    TS-->>TC: TransferResponse
    Note over TS: Commit y liberación de bloqueos
    TC-->>C: 200 {status: OK, errors: [], tax_collected, CAD}
```

### 2. Transferencia rechazada por una regla de negocio

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant TC as TransferController
    participant TS as TransferService
    participant GEH as GlobalExceptionHandler

    C->>TC: POST /api/v1/transfers
    TC->>TS: fondsTransfer(request)
    alt Origen = destino
        TS-->>GEH: TransferException
    else Cuenta inexistente
        TS-->>GEH: TransferException("account not found")
    else 3 transferencias hoy
        TS-->>GEH: TransferException("limit_exceeded")
    else Saldo < monto + comisión
        TS-->>GEH: TransferException("insufficient-funds")
    end
    Note over TS: Rollback: no se modifica ninguna cuenta<br/>ni se consulta Frankfurter
    GEH-->>C: 400 {status: ERROR, errors: [...], tax_collected: 0.00}
```

### 3. Falla de la API de tipo de cambio

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant TS as TransferService
    participant EX as ExchangeClient
    participant GEH as GlobalExceptionHandler

    C->>TS: POST /api/v1/transfers
    TS->>TS: Valida y actualiza saldos (sin commit)
    TS->>EX: getExchangeRate(USD, CAD)
    EX-->>TS: RestClientException (5xx / timeout)
    Note over TS: Rollback de saldos y transacción
    TS-->>GEH: RestClientException
    GEH-->>C: 502 {status: ERROR, errors: ["exchange rate service unavailable"]}
```

---

## 🗄️ Modelo de Datos

El esquema lo versiona Flyway (`ddl-auto: none`).

```mermaid
erDiagram
    ACCOUNT ||--o{ TRANSACTION : "origen (account_id)"
    ACCOUNT ||--o{ TRANSACTION : "destino (beneficiary_id)"
    ACCOUNT {
        integer id PK
        integer cardholder_id
        varchar number "8 dígitos, indexado"
        numeric amount "20,2"
        timestamp created_at
        timestamp updated_at
    }
    TRANSACTION {
        integer id PK
        integer account_id FK
        integer beneficiary_id FK
        numeric amount "20,2"
        numeric tax_collected "10,2"
        text purpose
        timestamp created_at "índice (account_id, created_at)"
    }
```

### Datos precargados (`V1.1__Init_Account_Data.sql`)

Reproducen los ejemplos de [`CHALLENGE.md`](../CHALLENGE.md):

| Cuenta | Saldo | Escenario |
|---|---|---|
| `12345600` | 70000.00 | Consulta de saldo y transferencia exitosa de 5000 USD. |
| `12345601` | 500.00 | Transferencia de 1000 USD → `insufficient-funds`. |
| `12345603` | 969.94 | Ya tiene 3 transferencias del día → `limit_exceeded`. |
| `12345604` | 1030.00 | Destino de las transferencias precargadas. |

Las transferencias precargadas usan `CURRENT_DATE`, por lo que el escenario `limit_exceeded` funciona cualquier día.

---

## ⚙️ Configuración

### Perfiles

| Perfil | Archivo | Uso |
|---|---|---|
| _base_ | `application.yaml` | Datasource H2, JPA, Flyway, cliente de Frankfurter, monedas, puerto `8081`, validación JWT. Perfil por defecto: `dev`. |
| `dev` | `application-dev.yml` | Consola H2, SQL en logs y secreto JWT por defecto. |
| `test` | `src/test/resources/application-test.yml` | H2 aislada, URL ficticia de Frankfurter, secreto de pruebas, logs en `WARN`. |

### Propiedades principales

| Propiedad | Valor por defecto | Descripción |
|---|---|---|
| `transfer.currencies` | `[USD]` | Monedas admitidas. |
| `spring.http.serviceclient.exchange.base-url` | `https://api.frankfurter.dev` | URL de Frankfurter. |
| `spring.http.serviceclient.exchange.read-timeout` | `5s` | Timeout de lectura del cliente. |
| `security.issuer` | `transfers-auth-service` | Emisor esperado en el JWT. |
| `security.clock-skew` | `5s` | Tolerancia de reloj para `exp` / `nbf`. |

### Variables de entorno

| Variable | Propiedad | Default | Descripción |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `spring.profiles.active` | `dev` | Perfil activo. |
| `JWT_SECRET` | `security.secret` | Solo en `dev` | Clave HMAC compartida con el `authorization-server` (**mínimo 32 bytes**). Obligatoria fuera de `dev`. |
| `EXCHANGE_RATE_API_URL` | `spring.http.serviceclient.exchange.base-url` | `https://api.frankfurter.dev` | URL alternativa de la API de tipo de cambio. |

---

## ▶️ Ejecución

**Requisitos:** Java JDK 17 (Maven Wrapper incluido). El `authorization-server` debe estar levantado para obtener un token.

```bash
# Desde transfer-service/
./mvnw spring-boot:run
```

Con el mismo secreto que el `authorization-server`:

```bash
JWT_SECRET="mi-secreto-super-seguro-de-al-menos-32-bytes" ./mvnw spring-boot:run
```

Empaquetar y ejecutar sin el perfil `dev`:

```bash
./mvnw clean package
SPRING_PROFILES_ACTIVE=default JWT_SECRET="..." java -jar target/transfer-service-0.0.1-SNAPSHOT.jar
```

Con Docker (desde la raíz del repositorio): `docker compose up --build transfer-service`.

Consola H2 (perfil `dev`): <http://localhost:8081/h2-console>
- **JDBC URL:** `jdbc:h2:mem:transfers`
- **User:** `sa` — **Password:** _(vacío)_

---

## 🧪 Pruebas

```bash
./mvnw test
```

| Tipo | Clase | Cobertura |
|---|---|---|
| Unitaria | `TransferServiceTest` | Comisión (límite en 100), fondos con comisión, límite diario, misma cuenta, orden de bloqueo, cuentas inexistentes, redondeo y tipo de cambio. |
| Unitaria | `AccountServiceTest` | Consulta de saldo y cuenta inexistente. |
| Unitaria | `AccountMapperTest`, `TransactionMapperTest` | Mapeos MapStruct. |
| Unitaria | `ValidCurrencyValidatorTest` | Una moneda, varias monedas, moneda no configurada, valor vacío. |
| Integración | `TransferControllerITest` | Flujo HTTP completo, saldos en base, alias `original_account`, errores de validación, JSON mal formado, rollback ante fallas de Frankfurter y **transferencias concurrentes**. |
| Integración | `AccountControllerITest` | Saldo, cuenta inexistente, validación y tipo de contenido. |
| Integración | `ChallengeScenariosITest` | Ejecuta el script real `V1.1` y reproduce los ejemplos de `CHALLENGE.md`. |
| Seguridad | `TransferServiceApplicationTests` | Token válido, ausente, expirado, tolerancia de reloj, emisor y firma inválidos. |

Frankfurter se simula con `MockRestServiceServer` enlazado al grupo de clientes `exchange`, así que las pruebas no dependen de la red y verifican que la API no se consulte cuando una regla de negocio falla.

```mermaid
flowchart LR
    subgraph Unit["🧩 Unitarias (Mockito)"]
        U1[TransferServiceTest]
        U2[AccountServiceTest]
        U3[Mappers / Validador]
    end
    subgraph IT["🔗 Integración (@SpringBootTest + MockMvc)"]
        I1[TransferControllerITest]
        I2[AccountControllerITest]
        I3[ChallengeScenariosITest]
        I4[TransferServiceApplicationTests]
    end
    IT --> SF[SecurityFilterChain] --> CT[Controllers] --> SV[Services] --> H2[(H2 transfers-test)]
    SV --> MK[MockRestServiceServer]
```
