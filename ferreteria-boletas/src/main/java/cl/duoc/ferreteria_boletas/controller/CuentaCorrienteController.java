package cl.duoc.ferreteria_boletas.controller;

import cl.duoc.ferreteria_boletas.service.CuentaCorrienteService;
import cl.duoc.ferreteria_boletas.service.CuentaCorrienteService.Resumen;
import cl.duoc.ferreteria_boletas.service.RegistroCompra;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cuentas-corrientes")
public class CuentaCorrienteController {
    private final CuentaCorrienteService cuentas;
    private final RegistroCompra registro;

    public CuentaCorrienteController(CuentaCorrienteService cuentas, RegistroCompra registro) {
        this.cuentas = cuentas;
        this.registro = registro;
    }

    @GetMapping("/me")
    public Resumen propia(Authentication auth) {
        return cuentas.resumen(auth.getName());
    }

    @GetMapping
    public Resumen consultar(@RequestParam @NotBlank @Email @Size(max=254) String correo) {
        return cuentas.resumen(correo);
    }

    @PutMapping
    public Resumen cambiar(@Valid @RequestBody Habilitacion peticion) {
        return cuentas.habilitar(peticion.correo(), peticion.habilitada());
    }

    @PostMapping("/{boletaId}/abonos")
    @ResponseStatus(HttpStatus.CREATED)
    public void abonar(@PathVariable Long boletaId, @Valid @RequestBody Abono abono, Authentication auth) {
        registro.abonar(boletaId, abono.importe(), abono.referencia(), auth.getName());
    }

    public record Habilitacion(@NotBlank @Email @Size(max=254) String correo, @NotNull Boolean habilitada) {}
    public record Abono(@NotNull @Positive Integer importe, @NotNull java.util.UUID referencia) {}
}
