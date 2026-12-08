package cl.duoc.ferreteria_foro.repository;

import cl.duoc.ferreteria_foro.model.Publicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;

import java.util.List;

public interface PublicacionRepository extends JpaRepository<Publicacion, Long> {
    @EntityGraph(attributePaths = "comentarios")
    List<Publicacion> findAllByOrderByFechaDesc();

    @Override
    @EntityGraph(attributePaths = "comentarios")
    Optional<Publicacion> findById(Long id);
}