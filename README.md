# Bank Transfers

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-JWT-6DB33F?logo=springsecurity&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Wrapper-C71A36?logo=apachemaven&logoColor=white)
![H2](https://img.shields.io/badge/H2-In--Memory-1021FF?logo=databricks&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

Solución al desafío de transferencias entre cuentas de ahorro propuesto por YP ([CHALLENGE.md](CHALLENGE.md)): dos microservicios Spring Boot 4 / Java 17 que autentican usuarios, consultan saldos y transfieren fondos aplicando las reglas de negocio del desafío.

---

## 📑 Contenido

- [Arquitectura](#️-arquitectura)
- [Cumplimiento del desafío](#-cumplimiento-del-desafío)
- [Stack Tecnológico](#️-stack-tecnológico)
- [Estructura del Proyecto](#-estructura-del-proyecto)
- [Requisitos](#️-requisitos)
- [Ejecución](#️-ejecución)
- [Probar los ejemplos del desafío](#-probar-los-ejemplos-del-desafío)
- [Pruebas automatizadas](#-pruebas-automatizadas)
- [Documentación](#-documentación)

---

## 🏗️ Arquitectura

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| [`authorization-server`](authorization-server/README.md) | `8080` | Autentica usuarios (BCrypt) y emite JWT HS256. |
| [`transfer-service`](transfer-service/README.md) | `8081` | Consulta de saldo y transferencias; valida el JWT y consulta el tipo de cambio en Frankfurter. |

```mermaid
flowchart LR
    C(["👤 Cliente HTTP"])
    C -->|"1. POST /auth/login"| AS["🔐 authorization-server<br/>:8080"]
    AS -->|"JWT"| C
    C -->|"2. Bearer JWT<br/>/api/v1/accounts<br/>/api/v1/transfers"| TS["🏦 transfer-service<br/>:8081"]
    AS --> UDB[("H2<br/>usuarios")]
    TS --> TDB[("H2<br/>cuentas / transacciones")]
    TS -->|"USD → CAD"| FX["🌐 api.frankfurter.dev"]
```

- Cada servicio tiene su propia base de datos y se despliega por separado.
- No hay llamadas entre servicios: el `transfer-service` valida el JWT localmente con el secreto compartido (`JWT_SECRET`) y el emisor esperado.
- Cuentas y transferencias viven en el mismo servicio porque una transferencia modifica dos saldos de forma atómica. El razonamiento completo está en [DESIGN.md](DESIGN.md#1-arquitectura).

---

## ✅ Cumplimiento del desafío

| Requisito | Cómo se cumple |
|---|---|
| Java + Spring, microservicios, API REST JSON | Dos servicios Spring Boot independientes. |
| `insufficient-funds` | El saldo debe cubrir `monto + comisión`; los saldos nunca quedan negativos. |
| `limit_exceeded` | Máximo 3 transferencias diarias por cuenta de origen. |
| Saldos de origen y destino actualizados | En una sola transacción, con bloqueo pesimista de ambas cuentas (seguro ante peticiones concurrentes). |
| Comisión 0.5% (> 100 USD) / 0.2% | Calculada con `BigDecimal`, 2 decimales. |
| Solo USD, extensible | Lista configurable `transfer.currencies`, sin cambios de código. |
| Tipo de cambio CAD con Frankfurter | Cliente declarativo `@HttpExchange`; si la API falla, la transferencia se revierte. |
| Contratos de entrada/salida | `{"account"}`, `errors: []` siempre presente, alias `original_account`. |
| Documento de decisiones de diseño | [DESIGN.md](DESIGN.md) |
| Ejecución autónoma o en Docker | Maven Wrapper o `docker compose`. |

Donde la especificación es ambigua o contradictoria (por ejemplo, `tax_collected: 50.00` para 5000 USD, o el significado del campo `CAD`), la decisión tomada está en [DESIGN.md § Supuestos](DESIGN.md#8-supuestos-sobre-la-especificación).

---

## 🛠️ Stack Tecnológico

| Categoría | Tecnología |
|---|---|
| Lenguaje | Java 17 |
| Framework | Spring Boot 4.2.0 (Spring MVC sobre Jetty) |
| Seguridad | Spring Security, OAuth2 Resource Server, JWT HS256 (Nimbus), BCrypt |
| Persistencia | Spring Data JPA, Hibernate, H2 en memoria, Flyway |
| Integración | `RestClient` + `@HttpExchange` |
| Mapeo / utilidades | MapStruct, Lombok |
| Testing | JUnit 5, Mockito, AssertJ, MockMvc, `MockRestServiceServer` |
| Contenedores | Docker (build multi-etapa) + Docker Compose |

---

## 📁 Estructura del Proyecto

```text
.
├── authorization-server/  # Servicio de autenticación (JWT)
├── transfer-service/      # Servicio de cuentas y transferencias
├── testing/               # Colección E2E compatible con Postman y Bruno (app y CLI)
├── CHALLENGE.md           # Enunciado del desafío
├── DESIGN.md              # Decisiones de diseño y supuestos
├── docker-compose.yml     # Orquestación de ambos servicios
└── README.md
```

---

## ⚙️ Requisitos

- **Java JDK 17** (Maven no es necesario: cada servicio incluye `mvnw`).
- **Docker** con Docker Compose _(opcional)_.
- Acceso a internet para la API de Frankfurter (no es necesario para las pruebas automatizadas).

---

## ▶️ Ejecución

### Con Docker Compose

```bash
docker compose up --build        # levantar
docker compose down              # detener
```

Los contenedores usan el perfil base (sin consola H2 ni logs SQL), con un usuario sin privilegios.

| Variable | Default | Descripción |
|---|---|---|
| `JWT_SECRET` | Valor de desarrollo | Secreto HMAC compartido por ambos servicios (mínimo 32 bytes). |
| `EXCHANGE_RATE_API_URL` | `https://api.frankfurter.dev` | URL de la API de tipo de cambio. |

```bash
JWT_SECRET="mi-secreto-super-seguro-de-al-menos-32-bytes" docker compose up --build
```

### De forma autónoma

En dos terminales, desde la raíz del repositorio:

```bash
(cd authorization-server && ./mvnw spring-boot:run)   # :8080
(cd transfer-service && ./mvnw spring-boot:run)       # :8081
```

Se ejecutan con el perfil `dev`, que define un `JWT_SECRET` por defecto igual en ambos servicios y habilita la consola H2. Para usar otro perfil, `JWT_SECRET` es obligatorio y debe ser el mismo en los dos servicios.

---

## 🧪 Probar los ejemplos del desafío

La base del `transfer-service` se carga al arrancar con cuentas que reproducen cada ejemplo de [CHALLENGE.md](CHALLENGE.md):

| Cuenta | Saldo inicial | Escenario |
|---|---|---|
| `12345600` | 70000.00 | Consulta de saldo y transferencia exitosa. |
| `12345601` | 500.00 | `insufficient-funds` al transferir 1000. |
| `12345603` | 969.94 | Ya hizo 3 transferencias hoy → `limit_exceeded`. |
| `12345604` | 1030.00 | Destino de las transferencias precargadas. |

Usuario: `admin` / `Admin123$`.

```bash
# 1. Obtener un token
TOKEN=$(curl -s -X POST localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin123$"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')
H=(-H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json')

# 2. Consulta de saldo
curl -s -X POST localhost:8081/api/v1/accounts "${H[@]}" -d '{"account":"12345600"}'

# 3. Fondos insuficientes (ejecutar antes del ejemplo exitoso)
curl -s -X POST localhost:8081/api/v1/transfers "${H[@]}" \
  -d '{"amount":1000,"currency":"USD","origin_account":"12345601","destination_account":"12345600","description":"hi"}'

# 4. Límite diario
curl -s -X POST localhost:8081/api/v1/transfers "${H[@]}" \
  -d '{"amount":10,"currency":"USD","origin_account":"12345603","destination_account":"12345604","description":"hi"}'

# 5. Transferencia exitosa
curl -s -X POST localhost:8081/api/v1/transfers "${H[@]}" \
  -d '{"amount":5000,"currency":"USD","origin_account":"12345600","destination_account":"12345601","description":"Loan Pay"}'
```

Respuestas esperadas:

```text
2. {"status":"OK","errors":[],"account_balance":70000.00}
3. {"status":"ERROR","errors":["insufficient-funds"],"tax_collected":0.00}
4. {"status":"ERROR","errors":["limit_exceeded"],"tax_collected":0.00}
5. {"status":"OK","errors":[],"tax_collected":25.00,"CAD":<tipo de cambio USD→CAD del día>}
```

> El paso 3 debe ejecutarse antes que el 5: después de recibir 5000, la cuenta `12345601` ya tiene fondos. Los datos vuelven al estado inicial al reiniciar el servicio.

El contrato completo de cada endpoint, incluidos todos los códigos de error, está en el [README del transfer-service](transfer-service/README.md#-endpoints).

---

## 🔬 Pruebas automatizadas

```bash
(cd authorization-server && ./mvnw test)
(cd transfer-service && ./mvnw test)
```

- Unitarias e integración (`@SpringBootTest` + MockMvc + H2) en ambos servicios.
- `ChallengeScenariosITest` ejecuta el script real de precarga y reproduce los ejemplos del desafío.
- Hay pruebas de seguridad JWT (token ausente, expirado, mal firmado, de otro emisor) y de transferencias concurrentes.
- Frankfurter se simula, así que las pruebas no requieren red.

Además, [`testing/`](testing/README.md) tiene una colección de punta a punta contra los servicios levantados (login, saldo, ejemplos del desafío, validaciones y seguridad). Se ejecuta con Postman o con Bruno:

```bash
postman collection run testing/bank-transfers.json
```

---

## 📐 Documentación

| Documento | Contenido |
|---|---|
| [DESIGN.md](DESIGN.md) | Decisiones de diseño: arquitectura, reglas de negocio, concurrencia, integración, errores, seguridad, persistencia, supuestos y limitaciones. |
| [authorization-server/README.md](authorization-server/README.md) | Endpoint de login, JWT, configuración y diagramas de secuencia. |
| [testing/README.md](testing/README.md) | Colección de punta a punta: contenido, ejecución en Postman y Bruno (app y CLI) y reglas de compatibilidad. |
| [transfer-service/README.md](transfer-service/README.md) | Endpoints, reglas de negocio, modelo de datos, configuración y diagramas de secuencia. |
