# Transición de Productos a categoriaId

Productos conserva `categoria` como etiqueta legada y guarda `categoriaId` como
referencia estable. No hay relación JPA entre servicios. Configura
`CATEGORIAS_API_URL` en Productos con la URL base de Categorías. El valor local
es `http://localhost:8084`. Productos usa el GET público
`/api/v1/categorias/activas`, con dos segundos para conexión y tres para lectura.

## Contrato

- POST y PUT aceptan `categoriaId`. Si además llega `categoria`, debe coincidir
  con el nombre vigente. Una solicitud legada que solo envía `categoria` se
  resuelve cuando coincide con exactamente una categoría activa. Una asignación
  inválida devuelve 400. La caída de Categorías devuelve 503 antes de escribir.
- Un PUT que conserva el mismo ID y omite el nombre puede editar datos
  comerciales sin reasignar la categoría. La baja lógica del producto tampoco
  requiere conectar con Categorías.
- GET público filtra por categorías activas. `GET /api/productos?categoriaId=10`
  filtra por ID. Los productos de categorías inactivas u ocultas no aparecen y
  su detalle devuelve 404. Los registros legados con nombre activo e inequívoco
  conservan compatibilidad de lectura hasta completar su ID.
- ADMIN puede usar `gestion=true` en las mismas rutas GET para localizar
  productos que requieren reasignación. VENDEDOR y CLIENTE conservan la
  consulta pública. Se conservan el stock legado y los identificadores usados
  por Inventario. React consulta las existencias en Inventario.

## Procedimiento SQL

Ejecuta primero en una copia aislada. Si el esquema de Productos aún no
contiene `categoria_id` o la columna `categoria` es más corta que 80 caracteres,
incorpora esos cambios de esquema por separado y verifica sus tipos. Sustituye
los nombres de los dos esquemas por los de la copia. Este SQL presupone ambas
bases en el mismo servidor. Si están separadas, usa copias de las tablas
en una instancia aislada para revisar las asociaciones.

Con las escrituras detenidas, revisa los productos sin identificador.

```sql
SELECT p.id, p.categoria, COUNT(c.id) AS coincidencias,
  CASE
    WHEN COUNT(c.id) = 0 THEN 'inexistente'
    WHEN COUNT(c.id) > 1 THEN 'ambigua'
    WHEN MAX(c.activo) = 1 THEN 'valida'
    ELSE 'inactiva'
  END AS diagnostico
FROM ferreteria_productos.productos p
LEFT JOIN ferreteria_categorias.categorias c
  ON CAST(LOWER(TRIM(c.nombre)) AS BINARY) = CAST(LOWER(TRIM(p.categoria)) AS BINARY)
WHERE p.categoria_id IS NULL
GROUP BY p.id, p.categoria
ORDER BY p.id;
```

Completa solo coincidencias únicas y activas. Verifica el resultado antes
de confirmar la transacción. Las filas ambiguas, inactivas o inexistentes
quedan con el texto original para revisión manual.

```sql
START TRANSACTION;

UPDATE ferreteria_productos.productos p
JOIN (
  SELECT CAST(LOWER(TRIM(nombre)) AS BINARY) AS etiqueta, MIN(id) AS id
  FROM ferreteria_categorias.categorias
  GROUP BY CAST(LOWER(TRIM(nombre)) AS BINARY)
  HAVING COUNT(*) = 1 AND MAX(activo) = 1
) c ON c.etiqueta = CAST(LOWER(TRIM(p.categoria)) AS BINARY)
SET p.categoria_id = c.id
WHERE p.categoria_id IS NULL;

SELECT ROW_COUNT() AS asociaciones_completadas;
SELECT id, categoria FROM ferreteria_productos.productos
WHERE categoria_id IS NULL ORDER BY id;

-- Ejecuta COMMIT tras revisar el resultado o ROLLBACK para revertir la prueba.
```

Para el futuro despliegue confirma motor y dialecto, revisa ambos índices
de Inventario y concilia el stock legado sin sobrescribir fichas. Configura
las URL, el emisor y el JWT compartido, y verifica CORS, rutas de Nginx y
acceso de React. La autorización de despliegue se gestiona por separado.
