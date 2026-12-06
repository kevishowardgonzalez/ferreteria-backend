# Carrito persistente

Configura `PRODUCTOS_API_URL` e `INVENTARIO_API_URL` como direcciones base en
Carrito. En local apuntan a los puertos 8085 y 8086. El cliente REST espera
hasta dos segundos para conectar y tres para leer. Solo consulta endpoints
públicos de lectura. Carrito toma el propietario del JWT validado. Las reglas
de acceso de Spring Security se mantienen para los perfiles autenticados.

| Método | Ruta relativa a `/api/v1/carrito` | Resultado |
|---|---|---|
| GET | Prefijo base | 200 con las líneas propias. |
| POST | Prefijo base | 201 con la línea creada o incrementada. |
| PUT | `/{productoId}?cantidad=3` | 200 con la cantidad reemplazada. |
| DELETE | `/{productoId}` | 204 al quitar una línea propia. |
| DELETE | Prefijo base | 204 al vaciar el carrito propio. |

El POST recibe `{"productoId":42,"cantidad":2}`. Los campos comerciales
legados de la solicitud se ignoran. El nombre y el precio se obtienen de
Productos en cada alta o cambio de cantidad. El precio unitario se conserva
como entero. Se rechazan importes fraccionarios o fuera del rango entero.
El precio persistido es una referencia informativa que debe revalidarse
para una futura compra. Un carrito previo a esta etapa puede conservar
precios legados hasta la primera actualización válida de cada línea.

Ejemplos de rechazo con JWT válido

- POST con `{"productoId":42,"cantidad":0}` devuelve 400.
- Aumentar por encima del saldo oficial, o usar precio decimal oficial que
  no sea entero, devuelve 400.
- Un producto inexistente, oculto por su categoría o sin ficha, devuelve
  404. Productos comparte el 404 de catálogo para ausentes y ocultos.
- Un producto retirado visible para resolución histórica devuelve 409.
  Un conflicto de integridad al registrar la línea también devuelve 409.
- Una dependencia no disponible devuelve 503. Un contrato de respuesta
  incorrecto devuelve 502.
- Sin credencial válida la API responde 401. Los controles de autorización
  conservan sus 403 donde se aplican.

Agregar, quitar y vaciar el carrito deja intactos el saldo y el historial de
Inventario. La disponibilidad se debe consultar otra vez al realizar una venta.
El checkout del carrito autenticado permanece deshabilitado. El carrito local
de visitante se conserva sin transferencia automática al iniciar sesión.

## Verificar la unicidad en una base existente

Respaldar y trabajar primero en una copia aislada. Detener escrituras y
verificar el esquema con `SELECT DATABASE();`. Revisar duplicados con la
misma regla de correo que usa la API.

```sql
SELECT LOWER(usuario_correo), producto_id, COUNT(*) AS lineas
FROM carrito_items
GROUP BY LOWER(usuario_correo), producto_id
HAVING COUNT(*) > 1;

SELECT index_name, seq_in_index, column_name
FROM information_schema.statistics
WHERE table_schema = DATABASE() AND table_name = 'carrito_items'
  AND non_unique = 0
ORDER BY index_name, seq_in_index;
```

Si hay duplicados, conciliar con el responsable sin sumar ni borrar
automáticamente. Si falta el índice compuesto y el diagnóstico está limpio,
probar el DDL en la copia y repetir la comprobación de índices.

```sql
ALTER TABLE carrito_items
ADD CONSTRAINT uq_carrito_usuario_producto UNIQUE (usuario_correo, producto_id);
```

La restricción evita altas duplicadas. `@Version` detecta escrituras de
una línea con una versión anterior. La petición en conflicto devuelve 409.
La API indica consultar el carrito antes de decidir si se vuelve a enviar.

Si falta la columna `version` en una base anterior, detener todas las
escrituras y probar el siguiente cambio en una copia. El valor inicial
cero conserva todas las filas. La aplicación administra las versiones
posteriores. Verificar ambas restricciones antes de habilitar esta revisión.

```sql
ALTER TABLE carrito_items ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
SELECT COUNT(*) AS lineas_sin_version FROM carrito_items WHERE version IS NULL;
```
