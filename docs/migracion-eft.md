# Migración y recuperación del esquema EFT

Usar una instancia aislada y una copia anonimizada autorizada o datos
sintéticos. La referencia de QA es MySQL 8.4.13. Antes de un despliegue,
confirmar motor, versión, juego de caracteres y colación de destino.
MySQL y MariaDB requieren verificaciones independientes.

1. Registrar los SHA y el estado de cada servicio. Respaldar las bases y
   probar que el respaldo puede restaurarse en otra instancia.
2. Reconstruir el esquema anterior con los JAR de la versión instalada.
   Guardar los conteos y los identificadores de productos, inventario, líneas
   de carrito, movimientos, boletas y detalles. Comparar los saldos y los
   identificadores comerciales. Mantener detenidas las escrituras durante
   la comparación.
3. Revisar filas con categoría faltante, inventario duplicado por producto
   o SKU, carritos duplicados por cuenta y producto y detalles sin boleta.
   Las filas ambiguas requieren decisión documentada del equipo. Conservar
   los datos originales y omitir cualquier borrado automático.
4. Arrancar los JAR nuevos contra la copia y revisar el DDL aplicado.
   Confirmar las columnas esperadas y las restricciones en
   `information_schema.columns` e `information_schema.statistics` antes
   de exponer el servicio a escrituras.
5. Repetir los conteos e identificadores. Comprobar una compra, un abono,
   un reintento con el mismo UUID y el saldo tras reiniciar. Confirmar que las
   boletas anteriores conservan su historial y que los movimientos legados
   admiten responsable nulo.
6. Si la validación falla, detener la versión nueva. Restaurar el respaldo
   en una nueva instancia aislada, verificarlo y volver a iniciar los JAR de
   la versión anterior contra esa restauración. Conservar la copia fallida
   para el diagnóstico. No revertir DDL con eliminaciones de tablas o columnas.

## Cambios que deben comprobarse

| Esquema | Comprobación |
|---|---|
| Productos | `categoria_id` preserva las asociaciones válidas. Comparar con Categorías a través de su API y revisar las filas sin referencia. |
| Inventario | Restricciones únicas de producto y SKU, operación comercial única y responsable nullable para historial. |
| Carrito | Restricción única por titular y producto, campo de versión y datos válidos en líneas existentes. |
| Boletas | Identificadores de operación, detalle con referencia a boleta, estado y nuevas columnas opcionales de entrega y pago. |
| Pedidos | UUID de operación y boleta única. Las ventas históricas conservan su boleta y no reciben un pedido inventado. |
| Cuenta corriente | Cuenta por titular, referencias únicas de movimientos, saldo reconciliable con cargos, abonos y reversiones. |

Para los elementos que ya existían en la revisión base, la prueba de
actualización debe acreditar su conservación. Una actualización desde una
versión anterior a esa base requiere reproducir su propio esquema.
