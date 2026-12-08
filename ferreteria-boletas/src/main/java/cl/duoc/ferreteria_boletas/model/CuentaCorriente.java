package cl.duoc.ferreteria_boletas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cuentas_corrientes")
@Getter
@NoArgsConstructor
public class CuentaCorriente {
    @Id
    @Column(length = 254)
    private String correo;
    @Column(nullable = false)
    private boolean habilitada;

    public CuentaCorriente(String correo) {
        this.correo = correo;
    }

    public void habilitar(boolean valor) {
        habilitada = valor;
    }
}
