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
    private Long bloqueActivoId;
    private long bloqueInicioMs;
    private long bloqueFinMs;

    public Long getBloqueActivoId() { return bloqueActivoId; }
    public long getBloqueInicioMs() { return bloqueInicioMs; }
    public long getBloqueFinMs() { return bloqueFinMs; }

    public void activarBloque(long id, long inicio, long fin) {
        bloqueActivoId = id;
        bloqueInicioMs = inicio;
        bloqueFinMs = fin;
    }

    public void desactivarBloque() {
        bloqueActivoId = null;
        bloqueInicioMs = 0;
        bloqueFinMs = 0;
    }

    protected EstadoRadio() {}

    public long getInicioMs() {
        return inicioMs;
    }

    public void setInicioMs(long inicioMs) {
        this.inicioMs = inicioMs;
    }
}
