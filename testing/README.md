# 🧪 Colección de pruebas de punta a punta

`bank-transfers.json` es una colección **Postman v2.1** que se importa y ejecuta sin cambios en **Postman** y en **Bruno**, desde la aplicación o desde el CLI de cada herramienta. Prueba los dos servicios levantados: login, consulta de saldo, los ejemplos de [CHALLENGE.md](../CHALLENGE.md), errores de validación, seguridad y la API de Frankfurter.

---

## Contenido

| Carpeta | Peticiones |
|---|---|
| `01 Auth` | Login: obtiene el JWT y lo guarda en la variable `token`. Contraseña incorrecta y usuario inexistente → `401` con el mismo error genérico. |
| `02 Challenge examples` | Saldo de `12345600` (70000), `insufficient-funds`, `limit_exceeded`, transferencia exitosa de 5000 (comisión 25 y `CAD`), saldos resultantes de origen y destino, y una transferencia de 50 USD (comisión 0.2%) con el alias `original_account`. |
| `03 Validation errors` | Campos faltantes, moneda no soportada, más de 2 decimales, monto no positivo, misma cuenta, cuenta inexistente, cuenta en blanco y JSON mal formado. |
| `04 Security` | Petición sin token y con un token inválido → `401`. |
| `05 External` | Consulta directa a Frankfurter (`USD → CAD`). |

Cada petición tiene pruebas sobre el código HTTP y el cuerpo de la respuesta. La autenticación se define a nivel de colección (`Bearer {{token}}`) y las peticiones la heredan; solo el login, Frankfurter y las pruebas de seguridad la anulan.

### Variables de colección

| Variable | Valor por defecto |
|---|---|
| `authUrl` | `http://localhost:8080` |
| `transferUrl` | `http://localhost:8081` |
| `exchangeUrl` | `https://api.frankfurter.dev` |
| `username` / `password` | `admin` / `Admin123$` |
| `token`, `originBalance`, `destinationBalance` | Se llenan durante la ejecución. |

---

## Antes de ejecutar

1. Levantar los servicios (desde la raíz): `docker compose up --build -d`, o cada uno con `./mvnw spring-boot:run`.
2. **Partir de los datos iniciales.** La carpeta `02 Challenge examples` reproduce los ejemplos sobre los saldos precargados y los modifica (la cuenta `12345601` recibe 5000). Para repetir la ejecución hay que reiniciar el `transfer-service`, que recrea su base en memoria:

   ```bash
   docker compose restart transfer-service
   ```

3. Ejecutar la colección **completa y en orden**: el login guarda el token y los saldos iniciales se usan para verificar los finales.

---

## Postman

**Aplicación:** _Import_ → seleccionar `testing/bank-transfers.json` → _Run collection_.

**CLI** ([Postman CLI](https://learning.postman.com/docs/postman-cli/postman-cli-installation/)), desde la raíz del repositorio:

```bash
postman collection run testing/bank-transfers.json
```

Sobrescribir variables, por ejemplo para otros puertos:

```bash
postman collection run testing/bank-transfers.json \
  --env-var "transferUrl=http://localhost:9081" \
  --env-var "authUrl=http://localhost:9080"
```

Newman también la ejecuta: `npx newman run testing/bank-transfers.json`.

---

## Bruno

**Aplicación:** _Import Collection_ → _Postman Collection_ → seleccionar `testing/bank-transfers.json` → elegir una carpeta de destino → _Run_ sobre la colección.

**CLI** ([Bruno CLI](https://docs.usebruno.com/bru-cli/overview)). `bru run` trabaja sobre una carpeta de colección de Bruno, así que primero se importa el JSON y luego se ejecuta la carpeta generada. Desde la raíz del repositorio:

```bash
npx @usebruno/cli import postman \
  --source testing/bank-transfers.json \
  --output testing/.bruno \
  --collection-name bank-transfers

(cd testing/.bruno/bank-transfers && npx @usebruno/cli run -r)
```

Para regenerar después de modificar la colección, borrar `testing/.bruno/` y repetir la importación. Esa carpeta es un artefacto generado y está en `.gitignore`.

Sobrescribir variables: `npx @usebruno/cli run -r --env-var transferUrl=http://localhost:9081`.

---

## Integración continua

Ambos CLI terminan con código de salida `1` si falla alguna prueba. Para reportes: `postman collection run ... --reporters junit` y `bru run -r --reporter-junit results.xml`.

---

## Compatibilidad: reglas al editar la colección

Bruno traduce los scripts de Postman (`pm.*` → `bru.*`) al importar. Para que la colección siga funcionando igual en ambas herramientas:

| Usar | Evitar |
|---|---|
| `pm.test`, `pm.expect` (Chai) | `pm.response.to.have.*`, `pm.response.to.be.*` |
| `pm.response.code`, `pm.response.json()` | `pm.sendRequest`, `pm.visualizer`, `pm.iterationData` |
| `pm.collectionVariables.get/set` | `pm.globals`, variables de entorno obligatorias |
| URL como objeto con `raw`, `host`, `path` y `query` | URL solo con `raw` (el Postman CLI la ignora) |
| Autenticación `bearer` heredada o `noauth` | Otros tipos de autenticación por petición |
| Nombres de petición con letras, números, espacios, `-`, `_` y paréntesis | `<`, `>`, `:`, `/` y otros caracteres no válidos en nombres de archivo (Bruno guarda cada petición como archivo) |

Verificado con Postman CLI 1.73 y Bruno CLI 4.4: 23 peticiones y 53 aserciones en verde en ambos.
