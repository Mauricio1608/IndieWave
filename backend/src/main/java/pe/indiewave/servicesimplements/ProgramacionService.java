package pe.indiewave.servicesimplements;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Propagation;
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
    private final ParrillaService parrilla;

    public ProgramacionService(ICancionRepository canciones, IEstadoRadioRepository estados,
                               IAlmacenAudio almacen, Clock reloj, ParrillaService parrilla) {
        this.canciones = canciones;
        this.estados = estados;
        this.almacen = almacen;
        this.reloj = reloj;
        this.parrilla = parrilla;
    }

    @Transactional(rollbackFor = IOException.class)
    public void inicializar(boolean demos) throws IOException {
        var estado = bloquearEstado();
        if (estado.getInicioMs() == 0) {
            if (demos && canciones.count() == 0) {
                canciones.saveAll(PistasDemo.generar(almacen));
            }
            estado.setInicioMs(reloj.millis());
        }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public EmisionDTO enVivo() {
        return calcularEmision(estados.findById(RADIO).orElseThrow());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public EmisionDTO enVivoParaGuardar() {
        return calcularEmision(bloquearEstado());
    }

    private EmisionDTO calcularEmision(EstadoRadio estado) {
        var horario = parrilla.alAire(estado, reloj.instant());
        if (horario.isPresent()) {
            return horario.get();
        }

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

    public record Edicion(CancionDTO cancion, String portadaAnterior) {}

    @Transactional
    public Edicion editar(long id, String titulo, String artista, String portada) {
        bloquearEstado();
        var cancion = canciones.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Canción no encontrada."));

        String anterior = portada == null ? null : cancion.getPortada();
        cancion.editar(titulo, artista, portada);
        return new Edicion(CancionDTO.desde(cancion), anterior);
    }

    @Transactional
    public Cancion eliminar(long id) {
        var estado = bloquearEstado();
        var lista = canciones.findAllByOrderByIdAsc();
        long ciclo = lista.stream().mapToLong(Cancion::getDuracionMs).sum();
        long inicioPista = 0;

        for (var cancion : lista) {
            if (cancion.getId() == id) {
                long ahora = reloj.millis();
                long posicion = Math.floorMod(ahora - estado.getInicioMs(), ciclo);
                long finPista = inicioPista + cancion.getDuracionMs();

                if (posicion >= finPista) {
                    posicion -= cancion.getDuracionMs();
                } else if (posicion >= inicioPista) {
                    posicion = inicioPista;
                }

                canciones.delete(cancion);
                estado.setInicioMs(ahora - posicion);
                return cancion;
            }
            inicioPista += cancion.getDuracionMs();
        }

        throw new ResponseStatusException(NOT_FOUND, "Canción no encontrada.");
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
