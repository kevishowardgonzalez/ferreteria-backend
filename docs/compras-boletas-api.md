# Compra y boleta académica

El pago es una simulación académica. La boleta es un comprobante de venta para
el EFT y carece de autorización como DTE del SII.

## API pública

| Método y ruta | Acceso | Resultado |
|---|---|---|
| POST `/api/v1/boletas` | JWT válido, propietario derivado del sujeto del token | Confirma o recupera una compra. |
| GET `/api/v1/boletas/mis-boletas` | JWT válido | Historial propio, con importes y líneas históricas. |
| GET `/api/v1/boletas` y GET `/api/v1/boletas/{id}` | ADMIN o VENDEDOR | Ventas y detalle para gestión. |
| PUT `/api/v1/boletas/{id}/anular` | ADMIN o VENDEDOR | Devuelve el stock descontado y conserva la boleta. |

La emisión recibe exclusivamente `{"operacionId":"6a87a649-938e-4e10-b672-2b19cd447346"}`.
El cliente conserva ese UUID para todos los reintentos de la misma compra. Una compra
nueva usa otro UUID. El UUID queda ligado al correo del JWT y al primer conjunto
de líneas, versiones, nombres y precios oficiales que Boletas consigue persistir.
Modificar el carrito después de ese punto no cambia la compra original. La API
rechaza propiedades adicionales con 400 y rechaza el mismo UUID presentado por otra
cuenta con 409. La ruta anterior, que aceptaba detalles e importes, queda reemplazada.

La respuesta de compra contiene `operacionId`, `estado`, `boleta` y `mensaje`.
La boleta conserva id, correo, fecha, estado, neto, IVA, total y detalles. Para
operaciones nuevas, `usuarioNombre` contiene el correo autenticado porque el JWT
carece de nombre. Un cambio posterior de precio o nombre en el catálogo no modifica
el comprobante.

| HTTP | Estado o causa | Acción |
|---|---|---|
| 201 | Boleta recién emitida | Mostrar el comprobante. |
| 200 | Compra ya emitida | Mostrar el mismo comprobante. |
| 201 o 200 | LIMPIEZA_PENDIENTE | La venta existe. Reintentar el mismo UUID para limpiar las líneas compradas. |
| 202 | RECUPERACION_PENDIENTE | La venta puede estar en curso. Reintentar el mismo UUID. |
| 400 | JSON, UUID o campos de solicitud inválidos | Corregir el contrato. |
| 401 o 403 | Autenticación requerida o permiso insuficiente | Revisar sesión y perfil. |
| 409 | Carrito vacío, producto no vigente, importes inválidos, stock insuficiente o conflicto de identidad/operación | Si la operación quedó RECHAZADA, resolver la causa y usar un UUID nuevo. Con otra compra en curso, recuperar primero la anterior. |
| 503 | Catálogo, carrito o configuración comercial no disponible antes del descuento | Corregir la causa y reintentar el mismo UUID. |

Para anulación, 200 devuelve la boleta anulada y 202 indica que la devolución
queda por confirmar. Repetir el mismo PUT. Un conflicto de saldo (409) requiere
revisar el saldo antes de volver a intentar. Las boletas históricas sin operación
de compra se anulan sin generar existencias. La autorización de VENDEDOR a
anular se conserva según la decisión explicitada para esta etapa. Sigue
pendiente reconciliar la sección 0.2 de Forma E y la sección 6 de AGENTS.md.

## Comunicación y recuperación

```mermaid
flowchart LR
    Comprador -->|JWT| Boletas
    Boletas -->|Consulta interna con secreto de lectura| Productos
    Boletas -->|Instantánea y limpieza condicional| Carrito
    Boletas -->|Consulta, descuento y devolución por lote| Inventario
```

- Carrito expone internamente GET `/interno/v1/carrito/compras?correo=…`
  con id, versión, producto y cantidad. POST `/interno/v1/carrito/compras/limpieza`
  recibe correo y referencias `{id,version}`. Devuelve 204. Cada eliminación
  comprueba conjuntamente propietario, id y versión.
- Inventario expone GET y PUT `/interno/v1/inventario/compras/{id}` y
  PUT `/interno/v1/inventario/compras/{id}/devolucion`. El PUT recibe
  `{correo,lineas:[{productoId,cantidad}]}`, cantidades positivas y productos
  sin repetir. El lote persistido determina la compatibilidad. Los estados
  son DESCONTADA, RECHAZADA y DEVUELTA. El historial administrativo identifica
  los movimientos comerciales mediante `operacionCompraId`.
- El encabezado interno `X-Compra-Servicio` autentica a Boletas. Configurar
  `COMPRAS_CARRITO_SECRET` en Boletas y Carrito, y `COMPRAS_INVENTARIO_SECRET`
  en Boletas e Inventario. Usar dos valores distintos, aleatorios, de al menos
  32 bytes. Mantenerlos fuera de Git, del navegador, de Swagger y de los logs.
  Mantener las rutas internas en la red de servicios y usar HTTPS fuera del
  entorno local. Los JWT ordinarios conservan sus permisos públicos vigentes.
- Configurar `PRODUCTOS_API_URL`, `CARRITO_API_URL` e `INVENTARIO_API_URL`
  en Boletas. Las direcciones locales predeterminadas usan 8085, 8088 y 8086.
- La compra reserva un UUID y un lugar en curso por correo. La transición de
  PREPARADA a CONFIRMADA y la emisión se guardan en una transacción de Boletas.
  Inventario bloquea fichas en orden ascendente de producto y guarda saldos,
  movimientos y operación en una transacción propia. El saldo de Productos no
  interviene en la compra. Boletas verifica que la categoría esté visible y
  lee el indicador de retiro de la ficha, incluso si el detalle responde 200.
  Cada base confirma
  por separado. Una respuesta incierta se resuelve consultando Inventario antes
  de reenviar. Si Boletas falla después del descuento, el reintento completa
  la emisión desde la instantánea existente. La recuperación depende de un
  nuevo intento con el mismo UUID. Un cliente con una operación pendiente
  debe recuperar esa operación antes de iniciar otra.
- La limpieza ocurre después de confirmar y solo borra coincidencias exactas.
  Un fallo de limpieza deja visible la boleta y se puede reintentar. La
  anulación consulta el estado antes de devolver. Inventario conserva
  DEVUELTA y admite reintentos sin duplicar la entrada.
- El precio oficial debe ser representable exactamente como entero positivo.
  El neto de una venta IVA incluido se redondea al peso más cercano con
  `(total * 100L + 59) / 119`. El IVA es la diferencia exacta entre total y
  neto. Multiplicaciones y sumas se validan antes de preparar el descuento.

## Esquema y despliegue

En QA, revisar el esquema generado por JPA en MySQL 8.4.13 y las columnas
agregadas usando `SHOW CREATE TABLE`. La migración de un entorno con datos es
aditiva:

1. Respaldar y ensayar sobre una copia. En Boletas, crear
   `operaciones_compra`, con UUID como clave primaria y
   `uq_compra_cliente_en_curso` sobre `correo_en_curso` anulable. Mantener
   las tablas y filas existentes de boletas y detalles.
2. En Inventario, crear `operaciones_inventario` con UUID como clave primaria.
   Agregar `operacion_compra_id BINARY(16) NULL` a `movimientos_inventario`.
   Los movimientos antiguos conservan el valor nulo. No reconstruir
   descuentos o devoluciones históricos.
3. Confirmar que Carrito conserva `version` y la restricción única aprobada
   en la etapa 3.1. La compra no agrega columnas a Carrito.
4. Configurar comunicación privada, variables y credenciales antes de
   habilitar la emisión. Desplegar Inventario y Carrito antes de Boletas.
   Verificar saldos, movimientos, importes y permisos antes de habilitar React.

## Integración posterior en React

En 3.3, conservar el UUID pendiente por sesión y distinguir confirmación,
recuperación y limpieza. Mantener el carrito ante rechazos y recargarlo desde la
API después de una confirmación. Reemplazar el historial local por
`/mis-boletas` y conectar los paneles autorizados con el listado, detalle y
anulación. Habilitar Checkout cuando se aprueben las pruebas del backend.
