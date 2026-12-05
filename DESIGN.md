# Decisiones de diseño

Este documento describe las decisiones de diseño relevantes de la solución al desafío descrito en [CHALLENGE.md](CHALLENGE.md), así como los supuestos tomados donde la especificación es ambigua.

---

## 1. Arquitectura

La solución se compone de dos microservicios independientes, cada uno con su propia base de datos H2 embebida:

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| `authorization-server` | `8080` | Autentica usuarios (BCrypt) y emite JWT firmados con HS256. |
| `transfer-service` | `8081` | Expone la API de cuentas y transferencias; valida el JWT en cada petición. |

```mermaid
flowchart LR
    C(["👤 Cliente"])
    C -->|"POST /auth/login"| AS["🔐 authorization-server :8080"]
    C -->|"Bearer JWT"| TS["🏦 transfer-service :8081"]
    AS --> UDB[("H2 usuarios")]
    TS --> TDB[("H2 cuentas / transacciones")]
    TS -->|"GET /v2/rates?base=USD&quotes=CAD"| FX["🌐 api.frankfurter.dev"]
```

- **Sin acoplamiento en tiempo de ejecución entre servicios.** El `transfer-service` valida el JWT localmente con el secreto compartido (`JWT_SECRET`) y el emisor (`iss = transfers-auth-service`). No necesita llamar al servidor de autorización, por lo que cada servicio puede desplegarse y escalarse por separado.
- **Account Service y Transfer Service en un mismo despliegue.** Ambos operan sobre el mismo agregado (la cuenta) y una transferencia debe modificar los dos saldos de forma atómica. Separarlos en procesos distintos obligaría a coordinar una transacción distribuida (saga o 2PC) sin beneficio para el alcance del desafío. Están separados a nivel de controlador y servicio (`AccountController`/`AccountService` y `TransferController`/`TransferService`), por lo que extraerlos más adelante es directo.

### Capas del `transfer-service`

```text
controller  →  service  →  dm (model + repository)
                  ↓
           integration/exchange (cliente HTTP declarativo)
```

| Paquete | Contenido |
|---|---|
| `controller` | Endpoints REST; solo validan la entrada (`@Valid`) y delegan. |
| `service` | Reglas de negocio y límites transaccionales (`@Transactional`). |
| `dm.model` / `dm.repository` | Entidades JPA y repositorios Spring Data. |
| `dto` | Contratos de entrada/salida, desacoplados de las entidades. |
| `mapper` | Conversión entidad ↔ DTO con MapStruct (generado en compilación, sin reflexión). |
| `integration.exchange` | Cliente de la API de tipo de cambio. |
| `exception` | `TransferException` y `GlobalExceptionHandler`. |
| `annotation` | Validación declarativa de moneda (`@ValidCurrency`). |

---

## 2. API

Todas las rutas requieren `Authorization: Bearer <jwt>` obtenido en `POST /auth/login`.

| Método | Ruta | Entrada | Salida |
|---|---|---|---|
| `POST` | `/auth/login` | `{"username","password"}` | `{"token","tokenType","expiresIn"}` |
| `POST` | `/api/v1/accounts` | `{"account"}` | `{"status","errors","account_balance"}` |
| `POST` | `/api/v1/transfers` | `{"amount","currency","origin_account","destination_account","description"}` | `{"status","errors","tax_collected","CAD"}` |

- La consulta de saldo usa `POST` porque el contrato del desafío define un cuerpo JSON de entrada, y así el número de cuenta no queda expuesto en URLs ni en logs de acceso.
- `original_account` se acepta como alias de `origin_account` (`@JsonAlias`), porque el primer ejemplo del desafío usa ese nombre.
- `errors` siempre se serializa, como `[]` cuando no hay errores.

---

## 3. Reglas de negocio

Implementadas en `TransferService.fondsTransfer`, dentro de una única transacción:

| Regla | Implementación |
|---|---|
| Máximo 3 transferencias diarias por cuenta de origen | Se cuentan las transacciones del día de la cuenta de origen; desde la tercera se responde `limit_exceeded`. |
| Comisión 0.5% si el monto es **superior** a 100 USD, 0.2% en caso contrario | `amount > 100`; con exactamente 100 se cobra 0.2%. |
| Saldos nunca negativos | Se valida que el saldo cubra `monto + comisión` antes de modificar las cuentas; si no, `insufficient-funds`. |
| Saldos actualizados al finalizar | Origen: `saldo - monto - comisión`. Destino: `saldo + monto`. |
| Solo USD por ahora, extensible | La lista `transfer.currencies` está en configuración y la valida `@ValidCurrency`. Agregar una moneda no requiere cambios de código. |
| Tipo de cambio CAD desde Frankfurter | Se consulta `USD → CAD` y se devuelve en el campo `CAD`. |
| Origen y destino distintos | Se rechaza antes de tocar la base. |

El orden de las validaciones es: origen ≠ destino, existencia y bloqueo de ambas cuentas, límite diario, fondos. La API externa solo se consulta cuando todas las reglas se cumplen, y ninguna cuenta se modifica si alguna falla.

### Concurrencia

Sin control, dos transferencias simultáneas desde la misma cuenta podrían pasar ambas la validación de fondos o del límite diario con el mismo saldo leído.

- Las dos cuentas se leen con `findForUpdateByNumber`, anotado con `@Lock(PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`). El bloqueo se mantiene hasta el fin de la transacción, así que las transferencias que comparten una cuenta se ejecutan en serie y cada una ve el saldo ya actualizado.
- Las cuentas se bloquean **siempre en orden de número de cuenta**, no en orden origen/destino. Así, una transferencia A → B y otra B → A simultáneas no se bloquean mutuamente (interbloqueo).
- Se eligió bloqueo pesimista en lugar de `@Version` (optimista) porque la contención es sobre pocas filas muy disputadas y el optimista obligaría al cliente a reintentar ante conflictos.
- `LOCK_TIMEOUT=10000` en la URL de H2 sube el tiempo de espera de bloqueo (1 s por defecto) para que las peticiones concurrentes esperen en lugar de fallar.
- `TransferControllerITest.transfer_concurrentRequests_doNotOverdraw` lanza dos transferencias simultáneas que el saldo solo alcanza a cubrir una vez y verifica que exactamente una tenga éxito.

### Precisión numérica

Los montos son `BigDecimal` de extremo a extremo: DTOs de entrada y salida, entidades y cálculo de la comisión (escala 2, `HALF_UP`). `@Digits(integer = 18, fraction = 2)` rechaza montos con más de dos decimales, así que nunca se redondea lo que el cliente envía.

---

## 4. Integración con Frankfurter

- **Cliente declarativo** (`@HttpExchange`) registrado con `@ImportHttpServices(group = "exchange")`. La URL base y los timeouts vienen de `spring.http.serviceclient.exchange.*`, por lo que el código no contiene URLs ni configuración HTTP.
- La URL se puede sobrescribir con `EXCHANGE_RATE_API_URL`.
- **Fallas de la API:** cualquier `RestClientException` (5xx, 4xx, timeout, conexión) se traduce a `502 Bad Gateway` con `{"status":"ERROR","errors":["exchange rate service unavailable"]}`. Como la excepción sale del método transaccional, **la transferencia completa se revierte**.

---

## 5. Manejo de errores

- Las violaciones de reglas de negocio se lanzan como `TransferException` (excepción de dominio) desde el servicio.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) las traduce de forma centralizada al formato de respuesta del desafío. Así los controladores no contienen `try/catch` ni lógica de errores.
- Los errores de Bean Validation (`MethodArgumentNotValidException`) y los cuerpos ilegibles (`HttpMessageNotReadableException`) usan el mismo formato `{status, errors, tax_collected}`. Las validaciones devuelven todos los campos inválidos a la vez, como códigos estables (`error.<campo>.<motivo>`) que un cliente puede traducir.
- Los DTOs de entrada no marcan los campos con `@JsonProperty(required = true)`: así un campo ausente llega a Bean Validation y se informa con su código, en lugar de un error genérico de deserialización.
- `ValidCurrencyValidator` solo devuelve `true`/`false`; no lanza excepciones dentro de `isValid`.

| Error | HTTP | `errors` |
|---|---|---|
| Fondos insuficientes | 400 | `insufficient-funds` |
| Límite diario alcanzado | 400 | `limit_exceeded` |
| Cuenta inexistente | 400 | `account not found` |
| Origen y destino iguales | 400 | `origin and destination accounts must be different` |
| Moneda no soportada | 400 | `error.currency.invalid` |
| Campos ausentes o inválidos | 400 | `error.amount.missing`, `error.amount.invalid.format`, `error.origin.account.missing`, … |
| JSON mal formado | 400 | `malformed request body` |
| API de tipo de cambio no disponible | 502 | `exchange rate service unavailable` |
| Login con usuario inexistente o contraseña incorrecta | 401 | `invalid credentials` (el mismo en ambos casos, para no revelar qué usuarios existen) |
| Token ausente, expirado, mal firmado o de otro emisor | 401 | — |

---

## 6. Seguridad

- **JWT HS256** emitido por el `authorization-server` con `iss`, `sub`, `iat` y `exp` (1 hora).
- El `transfer-service` actúa como **OAuth2 Resource Server**: verifica la firma, la expiración (con tolerancia de reloj de 5 s) y el emisor.
- Sesiones `STATELESS` y CSRF deshabilitado, porque la API no usa cookies.
- Contraseñas almacenadas con **BCrypt**.
- Los secretos se inyectan por variables de entorno (`JWT_SECRET`); los valores por defecto son solo para desarrollo.

---

## 7. Persistencia

- **H2 en memoria** en ambos servicios, como permite el desafío.
- **Flyway** versiona el esquema del `transfer-service` (`V1.0`) y precarga los escenarios de prueba (`V1.1`). Hibernate funciona con `ddl-auto: none`, por lo que el esquema lo controla la migración y no el ORM.
- Los montos se almacenan como `numeric(20,2)` (`BigDecimal` en entidades y DTOs).

### Escenarios precargados

| Cuenta | Saldo | Escenario del desafío |
|---|---|---|
| `12345600` | 70000.00 | Consulta de saldo; transferencia exitosa de 5000 USD. |
| `12345601` | 500.00 | Transferencia de 1000 USD → `insufficient-funds`. |
| `12345603` | 969.94 | Ya tiene 3 transferencias del día → `limit_exceeded`. |
| `12345604` | 1030.00 | Destino de las transferencias precargadas. |

Usuario de autenticación: `admin` / `Admin123$`.

---

## 8. Supuestos sobre la especificación

| Punto ambiguo | Decisión |
|---|---|
| El ejemplo 1 muestra `tax_collected: 50.00` para 5000 USD. | Se aplica la regla escrita (0.5% de 5000 = **25.00**). El valor del ejemplo corresponde al 1% y contradice la regla. |
| El ejemplo muestra `"CAD": 66,928861615` sin indicar qué representa. | `CAD` es el **tipo de cambio USD → CAD** vigente según Frankfurter. |
| Los ejemplos 1 y 2 usan las mismas cuentas en sentido inverso. | El ejemplo 2 (`insufficient-funds`) se reproduce sobre los datos iniciales. Si se ejecuta después del ejemplo 1, la cuenta `12345601` ya recibió 5000 USD y tiene fondos. |
| "Límites diarios" | Se cuentan por cuenta de origen y por día calendario de la zona horaria del servidor. |
| Respuestas de error | Incluyen `tax_collected: 0.00` y omiten `CAD`, igual que los ejemplos. |

---

## 9. Pruebas

```bash
./mvnw test   # en cada servicio
```

| Tipo | Clases (`transfer-service`) | Qué cubren |
|---|---|---|
| Unitarias (Mockito) | `TransferServiceTest`, `AccountServiceTest`, `*MapperTest`, `ValidCurrencyValidatorTest` | Reglas de negocio aisladas, límites de la comisión, mapeos, validador de moneda. |
| Integración (`@SpringBootTest` + MockMvc + H2) | `TransferControllerITest`, `AccountControllerITest` | Flujo HTTP completo, persistencia, rollback y contratos JSON. |
| Seguridad | `TransferServiceApplicationTests` | Token válido, ausente, expirado, tolerancia de reloj, emisor y firma inválidos. |
| Escenarios del desafío | `ChallengeScenariosITest` | Ejecuta el script real `V1.1` y reproduce los ejemplos de `CHALLENGE.md`. |

La API de Frankfurter se simula con `MockRestServiceServer`, enlazado al cliente del grupo `exchange`, por lo que **las pruebas no dependen de la red**. Además, los tests verifican que la API no se consulte cuando una regla de negocio falla.

---

## 10. Limitaciones conocidas y siguientes pasos

- **Persistencia:** H2 en memoria pierde los datos al reiniciar; en un entorno real se usaría una base persistente (p. ej. PostgreSQL) con las migraciones de Flyway existentes. El bloqueo pesimista funciona igual en cualquier motor que soporte `SELECT ... FOR UPDATE`.
- **Escalado horizontal:** el bloqueo vive en la base de datos, por lo que es correcto con varias instancias del servicio mientras compartan la base.
- **Idempotencia:** un reintento del cliente ejecuta otra transferencia. Se podría aceptar una cabecera `Idempotency-Key` y registrar las claves procesadas.
- **Tipo de cambio:** se consulta en cada transferencia, dentro de la transacción y con las cuentas bloqueadas. Con más tráfico convendría cachearlo (cambia una vez al día) o consultarlo fuera de la transacción.
- **Zona horaria del límite diario:** se usa la del servidor; un banco real usaría la de la cuenta o una zona fija.
- **Gestión de usuarios y secretos:** un único usuario semilla y secreto HMAC compartido. En producción se usaría firma asimétrica (RS256) publicada por JWKS, para que el `transfer-service` no tenga que conocer la clave de firma.
