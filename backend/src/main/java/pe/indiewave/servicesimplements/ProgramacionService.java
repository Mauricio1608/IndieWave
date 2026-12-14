package pe.indiewave.servicesimplements;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.dtos.CancionDTO;
import pe.indiewave.dtos.EmisionDTO;
import pe.indiewave.entities.Cancion;
import pe.indiewave.entities.EstadoRadio;
import pe.indiewave.repositories.ICancionRepository;
import pe.indiewave.repositories.IEstadoRadioRepository;
import pe.indiewave.servicesinterfaces.IAlmacenAudio;

import java.io.IOException;
import java.time.Clock;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class ProgramacionService {
    private static final short RADIO = 1;

    private final ICancionRepository canciones;
    private final IEstadoRadioRepository estados;
    private final IAlmacenAudio almacen;
    private final Clock reloj;

    public ProgramacionService(ICancionRepository canciones, IEstadoRadioRepository estados,
                               IAlmacenAudio almacen, Clock reloj) {
        this.canciones = canciones;
        this.estados = estados;
        this.almacen = almacen;
        this.reloj = reloj;
    }

    @Transactional(rollbackFor = IOException.class)
    public void inicializar(boolean demos) throws IOException {
        var estado = bloquearEstado();
        if (demos && canciones.count() == 0) {
            canciones.saveAll(PistasDemo.generar(almacen));
            estado.setInicioMs(reloj.millis());
        } else if (estado.getInicioMs() == 0) {
            estado.setInicioMs(reloj.millis());
        }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public EmisionDTO enVivo() {
        var estado = estados.findById(RADIO).orElseThrow();
        var lista = canciones.findAllByOrderByIdAsc().stream().map(CancionDTO::desde).toList();
        return programacion(lista, reloj.millis() - estado.getInicioMs());
    }

    @Transactional
    public CancionDTO agregar(Cancion nueva) {
        var estado = bloquearEstado();
        long ciclo = canciones.findAllByOrderByIdAsc().stream().mapToLong(Cancion::getDuracionMs).sum();
        long ahora = reloj.millis();
        long posicion = ciclo == 0 ? 0 : Math.floorMod(ahora - estado.getInicioMs(), ciclo);
        var guardada = canciones.save(nueva);
        estado.setInicioMs(ahora - posicion);
        return CancionDTO.desde(guardada);
    }

    private EstadoRadio bloquearEstado() {
        return estados.bloquearPorId(RADIO).orElseThrow();
    }

    static EmisionDTO programacion(List<CancionDTO> lista, long tiempoMs) {
        long ciclo = lista.stream().mapToLong(CancionDTO::duracionMs).sum();
        if (ciclo <= 0) {
            throw new ResponseStatusException(NOT_FOUND, "La radio todavía no tiene canciones.");
        }

        long posicion = Math.floorMod(tiempoMs, ciclo);
        for (var cancion : lista) {
            if (posicion < cancion.duracionMs()) {
                return new EmisionDTO(cancion, posicion);
            }
            posicion -= cancion.duracionMs();
        }
        throw new IllegalStateException("Duración de lista inválida.");
    }
}
