# Transferencias entre cuentas

## Descripción

Se le ha encargado la implementación de una aplicación capaz de transferir fondos entre dos cuentas de ahorro basándose en algunas reglas de negocio. Por favor, lea las siguientes instrucciones y no dude en pedir aclaraciones si las necesita.

## Nuestras expectativas

En **YP** valoramos el código funcional y elegante que sigue las mejores prácticas por encima del código complejo. La solución debe reflejarlo. Se espera que su solución tenga calidad, sea mantenible y extensible.

## Entrega

Proporcionar un documento con descripciones de las opciones de diseño de código relevantes. La aplicación debe poder ejecutarse de forma autónoma o en un contenedor Docker. Debe estar escrita en Java con Spring Framework. Siéntase libre de utilizar cualquier biblioteca de código abierto que considere apropiado.

## Especificaciones

La solución debe basarse en una arquitectura de microservicios y exponer las API RESTful necesarias para alcanzar el objetivo.

Si la origin_account no tiene fondos suficientes para ejecutar la transferencia por el valor solicitado, añada un error de fondos insuficientes (insufficient-funds).

Si se alcanzan los límites diarios, debe añadirse un error: limit_exceeded.

Al final de la operación de transferencia, la origin_account debe reflejar el nuevo saldo disponible, así como la destination_account con el valor incrementado de la transferencia.

**Aquí hay algunas APIs que necesitará. Por favor, defina cualquier otra API adicional o Servicios si lo ve necesario para completar la tarea**.

## Input/Output del Servicio de Transferencia

Su programa debe aceptar un objeto json como entrada y dar como salida un objeto serializable.

**Ejemplo:**

### Input

```json
{
  "amount": 5000,
  "currency": "USD",
  "original_account": "12345600",
  "destination_account": "12345601",
  "description": "Hey dude! I am sending you the money you loaned to me last week."
}
```

### Output

```json
{
  "status": "OK",
  "errors": [],
  "tax_collected": 50.00,
  "CAD": 66,928861615
}
```

## Input/Output de Account Service

Su programa debe aceptar un objeto json como entrada y dar como salida un objeto serializable.

### Input

```json
{
  "account": "12345600"
}
```

### Output

```json
{
  "status": "OK",
  "errors": [],
  "account_balance": 70000.00
}
```

## Reglas de negocio

- Las cuentas no pueden tener saldos negativos.
- Una cuenta de origen solo puede realizar 3 transferencias al día.
- La única moneda admitida por el momento es el dólar, pero esto podría cambiar en el futuro.
- Se cargará en la cuenta de origen un impuesto correspondiente al 0,5% en caso de que el importe de la transferencia sea superior a 100 $USD o al 0,2% en caso contrario.
- Utilice la API pública https://frankfurter.dev/ para añadir el tipo de cambio para la moneda CAD

### Ejemplos

**Input**

```json
{
   "amount": 5000,
   "currency": "USD",
   "origin_account": "12345600",
   "destination_account": "12345601",
   "description": "Loan Pay" 
}
```

**Output**

```json
{
  "status": "OK",
  "errors": [],
  "tax_collected": 50.00
  "CAD": 66,928861615
}
```

**Input**

```json
{
  "amount": 1000,
  "currency": "USD",
  "origin_account": "12345601",
  "destination_account": "12345600",
  "description": "hi"
}
```

**Output**

```json
{
  "status": "ERROR",
  "errors": ["insufficient-funds"],
  "tax_collected": 0.00
}
```

**Input**

```json
{
  "amount": 10,
  "currency": "USD",
  "origin_account": "12345603",
  "destination_account": "12345604",
  "description": "hi"
}
```

**Output**

```json
{
  "status": "ERROR",
  "errors": ["limit_exceeded"],
  "tax_collected": 0.00
}
```

## Error handling

Considere el uso de patrones comunes para propagar errores y excepciones dentro de su lógica de negocio.

## Persistence Layer

Por favor, utiliza cualquier base de datos que pueda ser embebida con Spring Boot como H2 Database. Asegúrese de que dispone de un mecanismo para precargar algunos escenarios de prueba básicos.
