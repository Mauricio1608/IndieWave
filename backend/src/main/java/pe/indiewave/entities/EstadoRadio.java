package pe.indiewave.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "estado_radio")
public class EstadoRadio {
    @Id
    private Short id;

    @Column(name = "inicio_ms", nullable = false)
    private long inicioMs;

    protected EstadoRadio() {}

    public long getInicioMs() {
        return inicioMs;
    }

    public void setInicioMs(long inicioMs) {
        this.inicioMs = inicioMs;
    }
}
