package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.exception.RecursoNoEncontradoException;
import cl.duoc.ferreteria_boletas.model.Boleta;
import cl.duoc.ferreteria_boletas.repository.BoletaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BoletaService {

    private final BoletaRepository repository;

    public BoletaService(BoletaRepository repository) {
        this.repository = repository;
    }

    public List<Boleta> listarTodas() {
        return repository.findAll();
    }

    public List<Boleta> listarPorUsuario(String correo) {
        return repository.findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(correo);
    }

    public Boleta buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Boleta no encontrada: " + id));
    }
}
