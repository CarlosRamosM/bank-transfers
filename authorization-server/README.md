# 🔐 Authorization Server

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-OAuth2-6DB33F?logo=springsecurity&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-HS256-000000?logo=jsonwebtokens&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Spring_Data-JPA-6DB33F?logo=spring&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-ORM-59666C?logo=hibernate&logoColor=white)
![H2](https://img.shields.io/badge/H2-In--Memory-1021FF?logo=databricks&logoColor=white)
![Jetty](https://img.shields.io/badge/Jetty-Servlet-FC390E?logo=eclipsejetty&logoColor=white)
![Lombok](https://img.shields.io/badge/Lombok-Boilerplate-BC4521?logo=lombok&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36?logo=apachemaven&logoColor=white)
![JUnit5](https://img.shields.io/badge/JUnit-5-25A162?logo=junit5&logoColor=white)
![Mockito](https://img.shields.io/badge/Mockito-Mocks-78A641)
![AssertJ](https://img.shields.io/badge/AssertJ-Fluent_Assertions-2E7D32)

Servicio de autenticación del sistema **Bank Transfers**. Valida las credenciales de los usuarios contra una base de datos H2, verifica la contraseña con **BCrypt** y emite un **JWT firmado con HS256** que los demás servicios utilizan para autorizar peticiones.

---

## 📑 Contenido

- [Arquitectura](#-arquitectura)
- [Stack Tecnológico](#-stack-tecnológico)
- [Estructura del Proyecto](#-estructura-del-proyecto)
- [Endpoints](#-endpoints)
- [Diagramas de Secuencia](#-diagramas-de-secuencia)
- [Configuración](#-configuración)
- [Ejecución](#-ejecución)
- [Pruebas](#-pruebas)

---

## 🏗️ Arquitectura

El servicio sigue una arquitectura en capas: `controller` → `service` → `dm` (data model / repositorio), con la configuración de seguridad y JWT aislada en `config`.

```mermaid
flowchart LR
    Client(["👤 Cliente HTTP"])

    subgraph AS["🔐 Authorization Server :8080"]
        direction LR
        SFC["🛡️ SecurityFilterChain<br/>(SecurityConfig)"]
        CTRL["🎯 AuthController<br/>POST /auth/login"]
        SVC["⚙️ AuthenticationService"]
        HASH["🔑 BCryptPasswordHasher"]
        JWT["🪪 JwtTokenProvider"]
        REPO["🗂️ CredentialRepository"]
    end

    DB[("🗄️ H2<br/>user_credentials")]

    Client -->|"JSON"| SFC --> CTRL --> SVC
    SVC --> REPO --> DB
    SVC --> HASH
    SVC --> JWT
    JWT -->|"NimbusJwtEncoder<br/>HS256"| SVC
```

| Componente | Responsabilidad |
|---|---|
| `SecurityConfig` | Define la cadena de filtros (stateless, CSRF deshabilitado), rutas públicas, `PasswordEncoder` BCrypt y los beans `JwtEncoder` / `JwtDecoder` HMAC. |
| `SecurityProperties` | Propiedades `security.*` (`secret`, `expiration`, `secret-key`). |
| `AuthController` | Expone `POST /auth/login` y valida el cuerpo con `@Valid`. |
| `AuthenticationService` | Orquesta el flujo: busca credencial, valida contraseña y emite el token. |
| `BCryptPasswordHasher` | Adaptador sobre `PasswordEncoder.matches`. |
| `JwtTokenProvider` | Construye los claims (`iss`, `sub`, `iat`, `exp`) y firma el JWT. |
| `CredentialRepository` | Repositorio JPA de `CredentialEntity` (`findByUsername`). |
| `AuthFailedException` | Excepción de dominio para credenciales inválidas. |
| `GlobalExceptionHandler` | Traduce `AuthFailedException` a `401` con un error genérico (`ErrorResponse`). |

---

## 🛠️ Stack Tecnológico

| Categoría | Tecnología |
|---|---|
| Lenguaje | Java 17 |
| Framework | Spring Boot 4.2.0 (Spring MVC) |
| Servidor | Jetty (Tomcat excluido) |
| Seguridad | Spring Security, OAuth2 Resource Server, Nimbus JOSE (JWT HS256), BCrypt |
| Persistencia | Spring Data JPA, Hibernate, H2 en memoria |
| Validación | Jakarta Bean Validation |
| Utilidades | Lombok |
| Build | Maven (Maven Wrapper incluido) |
| Testing | JUnit 5, Mockito, AssertJ, Spring Boot Test, MockMvc |

---

## 📁 Estructura del Proyecto

```text
authorization-server/
├── src/main/java/dev/carlosramosm/mybank/authorization/
│   ├── AuthorizationServerApplication.java
│   ├── config/
│   │   ├── JwtTokenProvider.java        # Emisión de JWT
│   │   ├── SecurityConfig.java          # Filter chain, encoder/decoder, BCrypt
│   │   └── SecurityProperties.java      # Propiedades security.*
│   ├── controller/
│   │   └── AuthController.java          # POST /auth/login
│   ├── dm/
│   │   ├── model/CredentialEntity.java  # Tabla user_credentials
│   │   └── repository/CredentialRepository.java
│   ├── dto/
│   │   ├── ErrorResponse.java
│   │   ├── LoginRequest.java
│   │   ├── LoginResponse.java
│   │   └── security/Credential.java
│   ├── exception/
│   │   ├── AuthFailedException.java
│   │   └── GlobalExceptionHandler.java     # AuthFailedException → 401
│   └── service/
│       ├── AuthenticationService.java
│       └── security/BCryptPasswordHasher.java
├── src/main/resources/
│   ├── application.yaml                 # Configuración base
│   ├── application-dev.yml              # Perfil dev (H2 console, logs, secretos)
│   └── data.sql                         # Usuario semilla
├── src/test/java/dev/carlosramosm/mybank/authorization/
│   ├── integration/AuthorizationServerApplicationTests.java
│   └── unit/service/
│       ├── AuthenticationServiceTest.java
│       └── security/BCryptPasswordHasherTest.java
├── src/test/resources/application-test.yml
└── pom.xml
```

---

## 🌐 Endpoints

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `POST` | `/auth/login` | Público | Autentica al usuario y devuelve un JWT. |
| `GET` | `/h2-console/**` | Público (perfil `dev`) | Consola web de H2. |
| `*` | Cualquier otra ruta | Requiere `Authorization: Bearer <jwt>` | Protegida por el Resource Server JWT. |

### `POST /auth/login`

**Request**

```http
POST /auth/login HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "username": "admin",
  "password": "Admin123$"
}
```

| Campo | Tipo | Reglas |
|---|---|---|
| `username` | `string` | `@NotBlank` — "User is required" |
| `password` | `string` | `@NotBlank` — "Password is required" |

**Response `200 OK`**

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

**Claims del JWT**

| Claim | Valor |
|---|---|
| `iss` | `transfers-auth-service` |
| `sub` | `username` autenticado |
| `iat` | Instante de emisión |
| `exp` | `iat + security.expiration` |

**Respuestas de error**

| Escenario | Resultado |
|---|---|
| `username` / `password` vacíos o ausentes | `400 Bad Request` |
| JSON mal formado | `400 Bad Request` |
| Método distinto de `POST` | `405 Method Not Allowed` |
| Usuario inexistente | `401 Unauthorized` |
| Contraseña incorrecta | `401 Unauthorized` |

Ambos casos devuelven la misma respuesta, para no revelar qué usuarios existen. El motivo concreto (`User not found` / `User or password are invalid`) solo se registra en el log en nivel `DEBUG`.

```json
{
  "status": "ERROR",
  "errors": ["invalid credentials"]
}
```

**cURL**

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin123$"}'
```

---

## 🔄 Diagramas de Secuencia

### 1. Arranque e inicialización de datos

```mermaid
sequenceDiagram
    autonumber
    participant App as AuthorizationServerApplication
    participant Hib as Hibernate (ddl-auto)
    participant SQL as data.sql
    participant H2 as H2 (memoria)

    App->>Hib: Inicia contexto Spring
    Hib->>H2: CREATE TABLE user_credentials
    Note over App,SQL: defer-datasource-initialization: true
    App->>SQL: Ejecuta script de inicialización
    SQL->>H2: INSERT admin / hash BCrypt
    App-->>App: Jetty escuchando en :8080
```

### 2. Login exitoso

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant F as SecurityFilterChain
    participant AC as AuthController
    participant AS as AuthenticationService
    participant R as CredentialRepository
    participant DB as H2
    participant H as BCryptPasswordHasher
    participant J as JwtTokenProvider

    C->>F: POST /auth/login {username, password}
    F->>F: permitAll("/auth/login")
    F->>AC: Despacha petición
    AC->>AC: @Valid LoginRequest
    AC->>AS: authenticate(username, password)
    AS->>R: findByUsername(username)
    R->>DB: SELECT * FROM user_credentials WHERE username = ?
    DB-->>R: CredentialEntity
    R-->>AS: Optional[CredentialEntity]
    AS->>H: matches(rawPassword, hashedPassword)
    H-->>AS: true
    AS->>J: issueToken(username)
    J->>J: Claims iss, sub, iat, exp + header HS256
    J-->>AS: JWT firmado
    AS-->>AC: LoginResponse(token, "Bearer", 3600)
    AC-->>C: 200 OK {token, tokenType, expiresIn}
```

### 3. Login fallido (usuario inexistente / contraseña inválida)

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant AC as AuthController
    participant AS as AuthenticationService
    participant R as CredentialRepository
    participant H as BCryptPasswordHasher
    participant GEH as GlobalExceptionHandler

    C->>AC: POST /auth/login
    AC->>AS: authenticate(username, password)
    AS->>R: findByUsername(username)
    alt Usuario no existe
        R-->>AS: Optional.empty()
        AS-->>GEH: AuthFailedException("User not found")
    else Usuario existe
        R-->>AS: Optional[CredentialEntity]
        AS->>H: matches(rawPassword, hashedPassword)
        H-->>AS: false
        AS-->>GEH: AuthFailedException("User or password are invalid")
    end
    GEH-->>C: 401 {status: ERROR, errors: ["invalid credentials"]}
```

### 4. Petición inválida (validación / JSON mal formado)

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant F as SecurityFilterChain
    participant MVC as DispatcherServlet
    participant AC as AuthController

    C->>F: POST /auth/login
    F->>MVC: permitAll
    alt JSON mal formado
        MVC-->>C: 400 Bad Request (HttpMessageNotReadableException)
    else username / password en blanco
        MVC->>AC: Bean Validation (@Valid)
        AC-->>C: 400 Bad Request (MethodArgumentNotValidException)
    end
    Note over AC: AuthenticationService nunca es invocado
```

### 5. Acceso a un recurso protegido con el JWT emitido

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant F as BearerTokenAuthenticationFilter
    participant D as JwtDecoder (Nimbus HS256)
    participant API as Recurso protegido

    C->>F: GET /recurso<br/>Authorization: Bearer <jwt>
    alt Sin token o token inválido/expirado
        F-->>C: 401 Unauthorized
    else Token válido
        F->>D: decode(jwt)
        D->>D: Verifica firma HMAC y exp
        D-->>F: Jwt(sub, iss, exp)
        F->>API: SecurityContext autenticado
        API-->>C: Respuesta del recurso
    end
```

---

## ⚙️ Configuración

### Perfiles

| Perfil | Archivo | Uso |
|---|---|---|
| _base_ | `application.yaml` | Datasource H2, JPA, puerto `8080`, `security.secret` (desde `JWT_SECRET`) y `security.expiration`. Perfil activo por defecto: `dev`. |
| `dev` | `application-dev.yml` | Consola H2, SQL en logs, `DEBUG` de Spring Security y valores por defecto de los secretos. |
| `test` | `src/test/resources/application-test.yml` | H2 aislada (`auth-test`), secreto de pruebas, logs en `WARN`. |

### Variables de entorno

| Variable | Propiedad | Default (dev) | Descripción |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `spring.profiles.active` | `dev` | Perfil activo. |
| `JWT_SECRET` | `security.secret` | `dev-only-change-me-...` (solo en `dev`) | Clave HMAC para firmar/verificar JWT (**mínimo 32 bytes**). Obligatoria fuera de `dev`. |
| `JWT_EXPIRATION` | `security.expiration` | `3600s` | Vigencia del token. |
| `AES_SECRET_KEY` | `security.secret-key` | `0123456789abcdef...` | Clave AES reservada. |

### Usuario de pruebas

| Usuario | Contraseña |
|---|---|
| `admin` | `Admin123$` |

---

## ▶️ Ejecución

**Requisitos:** Java JDK 17 y Maven 3.10+ (o el wrapper incluido).

```bash
# Desde authorization-server/
./mvnw spring-boot:run
```

Con un secreto propio:

```bash
JWT_SECRET="mi-secreto-super-seguro-de-al-menos-32-bytes" ./mvnw spring-boot:run
```

Empaquetar y ejecutar:

```bash
./mvnw clean package
java -jar target/authorization-server-0.0.1-SNAPSHOT.jar
```

Consola H2 (perfil `dev`): <http://localhost:8080/h2-console>
- **JDBC URL:** `jdbc:h2:mem:gateway`
- **User:** `sa` — **Password:** _(vacío)_

---

## 🧪 Pruebas

```bash
./mvnw test
```

| Tipo | Clase | Cobertura |
|---|---|---|
| Unitaria | `AuthenticationServiceTest` | Login exitoso, usuario inexistente, contraseña incorrecta. |
| Unitaria | `BCryptPasswordHasherTest` | Delegación de `matches` al `PasswordEncoder` (true / false). |
| Integración | `AuthorizationServerApplicationTests` | Contexto completo + MockMvc: login exitoso con validación de claims JWT, `401` con error genérico ante credenciales inválidas, validación `400`, JSON mal formado, `405`, acceso protegido con y sin token. |

```mermaid
flowchart LR
    subgraph Unit["🧩 Unitarias (Mockito)"]
        U1[AuthenticationServiceTest]
        U2[BCryptPasswordHasherTest]
    end
    subgraph IT["🔗 Integración (@SpringBootTest + MockMvc)"]
        I1[AuthorizationServerApplicationTests]
    end
    I1 --> SF[SecurityFilterChain] --> CT[AuthController] --> SV[AuthenticationService] --> H2[(H2 auth-test)]
```
