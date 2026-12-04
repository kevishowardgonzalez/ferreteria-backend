package cl.duoc.ferreteria_productos.service;

import cl.duoc.ferreteria_productos.client.CategoriasClient;
import cl.duoc.ferreteria_productos.client.CategoriasClient.CategoriaActiva;
import cl.duoc.ferreteria_productos.dto.ProductoRequest;
import cl.duoc.ferreteria_productos.dto.ProductoResponse;
import cl.duoc.ferreteria_productos.exception.Mensaje;
import cl.duoc.ferreteria_productos.model.Producto;
import cl.duoc.ferreteria_productos.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class ProductoService {

    private final ProductoRepository repository;
    private final CategoriasClient categorias;

    public ProductoService(ProductoRepository repository, CategoriasClient categorias) {
        this.repository = repository;
        this.categorias = categorias;
    }

    public List<ProductoResponse> listar(String filtro, Long categoriaId, boolean gestion) {
        var productos = repository.findAll().stream().filter(p -> !Boolean.TRUE.equals(p.getRetirado())).toList();
        if (productos.isEmpty()) return List.of();
        var activas = categorias.listarActivas();
        String texto = filtro == null ? "" : filtro.trim().toLowerCase(Locale.ROOT);
        return productos.stream()
                .map(p -> respuesta(p, activas, gestion))
                .filter(Objects::nonNull)
                .filter(p -> categoriaId == null || categoriaId.equals(p.categoriaId()))
                .filter(p -> texto.isEmpty() || p.nombre().toLowerCase(Locale.ROOT).contains(texto)
                        || p.categoria().toLowerCase(Locale.ROOT).contains(texto))
                .toList();
    }

    public ProductoResponse consultar(Long id, boolean gestion) {
        var resultado = respuesta(buscar(id), categorias.listarActivas(), gestion);
        if (resultado == null) throw new Mensaje(HttpStatus.NOT_FOUND, "Producto no disponible en el catálogo");
        return resultado;
    }

    private Producto buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new Mensaje(HttpStatus.NOT_FOUND, "Producto no encontrado: " + id));
    }

    public ProductoResponse crear(ProductoRequest req) {
        CategoriaActiva seleccion = resolverAsignacion(req);
        Producto p = new Producto();
        p.setNombre(req.getNombre().trim());
        p.setCategoriaId(seleccion.id());
        p.setCategoria(seleccion.nombre());
        p.setPrecio(req.getPrecio());
        p.setStock(0);
        p.setRetirado(false);
        if (req.getDescripcion() != null) {
            p.setDescripcion(req.getDescripcion().trim());
        }
        return new ProductoResponse(repository.save(p), p.getCategoria());
    }

    public ProductoResponse actualizar(Long id, ProductoRequest req) {
        Producto p = buscar(id);
        if (Boolean.TRUE.equals(p.getRetirado())) {
            throw new Mensaje(HttpStatus.CONFLICT, "El producto está retirado del catálogo");
        }
        boolean conservaId = req.getCategoriaId() != null && req.getCategoriaId().equals(p.getCategoriaId())
                && req.getCategoria() == null;
        if (!conservaId) {
            CategoriaActiva seleccion = resolverAsignacion(req);
            p.setCategoriaId(seleccion.id());
            p.setCategoria(seleccion.nombre());
        }
        p.setNombre(req.getNombre().trim());
        p.setPrecio(req.getPrecio());
        if (req.getDescripcion() != null) {
            p.setDescripcion(req.getDescripcion().trim());
        }
        return new ProductoResponse(repository.save(p), p.getCategoria());
    }

    private ProductoResponse respuesta(Producto producto, List<CategoriaActiva> activas, boolean gestion) {
        CategoriaActiva categoria = coincidencia(activas, producto.getCategoriaId(), producto.getCategoria());
        if (categoria == null) {
            return gestion ? new ProductoResponse(producto, producto.getCategoria()) : null;
        }
        return new ProductoResponse(producto.getId(), producto.getNombre(), categoria.nombre(), categoria.id(),
                producto.getPrecio(), producto.getStock(), producto.getRetirado(), producto.getDescripcion());
    }

    private CategoriaActiva resolverAsignacion(ProductoRequest req) {
        String nombre = req.getCategoria() == null ? null : req.getCategoria().trim();
        if (req.getCategoriaId() == null && (nombre == null || nombre.isEmpty())) {
            throw new Mensaje(HttpStatus.BAD_REQUEST, "Selecciona una categoría");
        }
        CategoriaActiva categoria = coincidencia(categorias.listarActivas(), req.getCategoriaId(), nombre);
        if (categoria == null) {
            throw new Mensaje(HttpStatus.BAD_REQUEST, "La categoría debe existir, estar activa y ser inequívoca");
        }
        if (nombre != null && !categoria.nombre().trim().equalsIgnoreCase(nombre)) {
            throw new Mensaje(HttpStatus.BAD_REQUEST, "El identificador y el nombre de categoría no coinciden");
        }
        return categoria;
    }

    private CategoriaActiva coincidencia(List<CategoriaActiva> activas, Long id, String nombre) {
        var coincidencias = activas.stream().filter(categoria -> id != null
                ? id.equals(categoria.id())
                : nombre != null && categoria.nombre().trim().equalsIgnoreCase(nombre.trim())).limit(2).toList();
        return coincidencias.size() == 1 ? coincidencias.getFirst() : null;
    }

    public void eliminar(Long id) {
        Producto p = buscar(id);
        p.setRetirado(true);
        repository.save(p);
    }
}
